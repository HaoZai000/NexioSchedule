package com.haooz.chedule.edu

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.webkit.CookieManager
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.repo.CourseRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.UUID
import java.util.concurrent.TimeUnit

object HniuRefresh {
    const val FOLDER = "HNIU"
    const val ADAPTER = "HNIU_01"
    private const val URL = "https://jw.hniu.cn/jsxsd/xskb/xskb_list.do"
    private const val PERIODIC = 47310
    private const val IMMEDIATE = 47311
    private const val MAX_BODY_BYTES = 2_000_000L
    private val lock = Mutex()
    private val client = OkHttpClient.Builder()
        .followRedirects(false).followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .callTimeout(25, TimeUnit.SECONDS).build()
    private val semesterPattern = Regex("""(20\d{2})-(20\d{2})-([12])""")

    data class Config(val target: String, val term: String, val revision: String, val owner: String)
    private fun prefs(context: Context) = context.getSharedPreferences("hniu_schedule_refresh", Context.MODE_PRIVATE)
    fun status(context: Context): String = prefs(context).getString("status", "") ?: ""

    fun config(context: Context): Config? {
        // A single preference read captures target, term and revision together.
        val values = prefs(context).all
        return Config(
            values["target"] as? String ?: return null,
            values["term"] as? String ?: return null,
            values["revision"] as? String ?: return null,
            values["owner_v3"] as? String ?: return null,
        )
    }

    fun validTerm(value: String): Boolean {
        val match = semesterPattern.matchEntire(value) ?: return false
        return match.groupValues[2].toInt() == match.groupValues[1].toInt() + 1
    }

    fun enable(context: Context, target: String, term: String, student: String): String? {
        if (!student.matches(Regex("[0-9]{6,20}"))) return "请输入本人学号（6–20 位数字）。"
        if (!validTerm(term)) return "请填写正确的学期，例如 2026-2027-1。"
        val repo = CourseRepository.getInstance()
        if (target !in repo.getScheduleNames()) return "当前课表不存在。"
        val owner = HniuOwner.prefix(target, term, student)
        val courses = runCatching { repo.readCoursesForImport(target) }.getOrElse {
            return "无法可靠读取目标课表，未启用自动刷新。"
        }
        val cookie = runCatching { CookieManager.getInstance().getCookie(URL) }.getOrNull()
        if (cookie.isNullOrBlank()) return "请先在 Nexio 内进入已登录的学校教务页面。"
        if (!accepts(context, target, owner, courses)) {
            return "归属、学期或已有课程不匹配。请使用原账号和原学期，或另建空课表。"
        }
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return "无法启动后台任务。"
        val component = ComponentName(context, HniuRefreshJob::class.java)
        val periodic = JobInfo.Builder(PERIODIC, component)
            .setPeriodic(TimeUnit.HOURS.toMillis(6))
            .setPersisted(true)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .build()
        if (scheduler.schedule(periodic) != JobScheduler.RESULT_SUCCESS) return "系统未接受后台任务。"
        prefs(context).edit().remove("session_digest").putString("target", target).putString("term", term)
            .putString("revision", UUID.randomUUID().toString())
            .putString("owner_v3", owner).putString(ownerKey(target), owner)
            .putString("status", "已启用，等待首次刷新。").apply()
        if (!runCatching { enqueueNow(context) }.getOrDefault(false)) {
            prefs(context).edit().putString("status", "已启用，立即任务未安排，等待周期任务。").apply()
        }
        return null
    }

    fun enqueueNow(context: Context): Boolean {
        if (config(context) == null) return false
        val job = JobInfo.Builder(IMMEDIATE, ComponentName(context, HniuRefreshJob::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build()
        return context.getSystemService(JobScheduler::class.java)?.schedule(job) == JobScheduler.RESULT_SUCCESS
    }

    private fun ownerKey(target: String) = "bound." + HniuOwner.tag("table:$target")

    private fun accepts(context: Context, target: String, expected: String, courses: List<Course>) =
        HniuRefreshPlan.accepts(prefs(context).getString(ownerKey(target), null),
            expected, courses.map { it.id }) &&
            prefs(context).getString("anchor.$expected", null).let { anchor ->
                anchor == null || courses.any { it.id == anchor }
            }

    fun unbindEmpty(context: Context, target: String): Boolean {
        if (config(context)?.target == target) return false
        if (CourseRepository.getInstance().readCoursesForImport(target).isNotEmpty()) return false
        val key = ownerKey(target)
        val owner = prefs(context).getString(key, null) ?: return false
        prefs(context).edit().remove(key).remove("anchor.$owner").apply()
        return true
    }

    fun disable(context: Context) {
        prefs(context).edit().remove("target").remove("term").remove("revision")
            .remove("session_digest").remove("owner_v3").remove("status").apply()
        context.getSystemService(JobScheduler::class.java)?.apply {
            cancel(PERIODIC)
            cancel(IMMEDIATE)
        }
    }

    suspend fun refresh(context: Context) = lock.withLock {
        val cfg = config(context) ?: return@withLock
        if (!validTerm(cfg.term)) return@withLock
        try {
            val cookie = CookieManager.getInstance().getCookie(URL)
            if (cookie.isNullOrBlank()) throw LoginRequired()
            val snapshot = withContext(Dispatchers.IO) {
                val form = FormBody.Builder().add("cj0701id", "").add("zc", "").add("demo", "")
                    .add("xnxq01id", cfg.term).build()
                val request = Request.Builder().url(URL).header("Cookie", cookie).post(form).build()
                client.newCall(request).execute().use { response ->
                    if (response.code in 300..399 || response.code in listOf(401, 403))
                        throw LoginRequired()
                    check(response.isSuccessful) { "Timetable HTTP failure" }
                    val body = checkNotNull(response.body)
                    val source = body.source()
                    check(!source.request(MAX_BODY_BYTES + 1)) { "Timetable exceeds size limit" }
                    val html = body.string()
                    if (!html.contains("timetable", ignoreCase = true) &&
                        (html.contains("authserver", ignoreCase = true) || html.contains("type=\"password\"")))
                        throw LoginRequired()
                    HniuTimetableParser.verified(html, cfg.term)
                }
            }
            if (config(context) != cfg) return@withLock
            if (CookieManager.getInstance().getCookie(URL) != cookie ||
                HniuOwner.prefix(cfg.target, cfg.term, snapshot.student()) != cfg.owner) throw LoginRequired()
            val entries = snapshot.entries()
            val repo = CourseRepository.getInstance()
            if (cfg.target !in repo.getScheduleNames()) {
                setStatus(context, cfg, "目标课表已改名或删除，请重新选择。")
                return@withLock
            }
            val prior = repo.readCoursesForImport(cfg.target)
            val prefix = cfg.owner + ":"
            if (prefs(context).getString(ownerKey(cfg.target), null) != cfg.owner ||
                !accepts(context, cfg.target, cfg.owner, prior) ||
                prior.any { it.id.startsWith(prefix) && it.isCustomTime }) {
                setStatus(context, cfg, "归属或课程设置不一致，未写入。请核对原课表。")
                return@withLock
            }
            val managed = prior.filter { it.id.startsWith(prefix) }
            val matches = HniuRefreshPlan.reconcile(managed.map(::asEntry), entries).orElse(null)
            if (matches == null) {
                setStatus(context, cfg, "检测到课程减少或调课归属不确定，保留旧表。请另建课表核对教务数据。")
                return@withLock
            }
            val additions = mutableListOf<Course>()
            matches.forEach { match ->
                val entry = match.incoming()
                if (match.previousIndex() < 0) {
                    if (prior.any { !it.id.startsWith(prefix) && it.name == entry.name() }) {
                        setStatus(context, cfg, "新增课程与手动课程同名，未写入。")
                        return@withLock
                    }
                    additions += Course(
                        id = HniuRefreshPlan.newId(prefix), name = entry.name(), classroom = entry.classroom(),
                        teacher = entry.teacher(), dayOfWeek = entry.day(), startSection = entry.start(),
                        endSection = entry.end(), startWeek = entry.weeks().first(),
                        endWeek = entry.weeks().last(), weekType = 0, colorRes = Course.courseColors.first(),
                        selectedWeeks = entry.weeks(), scheduleId = cfg.target,
                    )
                }
            }
            if (additions.isEmpty()) {
                setStatus(context, cfg, "已检查，课表没有变化。")
            } else {
                // A background refresh never changes the timetable's time-slot settings.
                // Reserve the first ID before writing. A failed first import requires explicit
                // empty-table release, so a deleted/recreated table cannot silently inherit it.
                if (prior.isEmpty()) {
                    check(prefs(context).edit().putString("anchor.${cfg.owner}", additions.first().id).commit())
                }
                repo.appendCoursesForImport(cfg.target, prior, additions)
                setStatus(context, cfg, "已新增 ${additions.size} 条教务课程。")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: LoginRequired) {
            setStatus(context, cfg, "请登录绑定的原教务账号并核对学号。旧课表未更改。")
        } catch (_: Exception) {
            setStatus(context, cfg, "未能确认刷新成功。请检查网络、页面身份和学期标记，并核对本地课表。")
        }
    }

    private fun setStatus(context: Context, cfg: Config, message: String) {
        if (config(context) == cfg) prefs(context).edit().putString("status", message).apply()
    }

    private fun asEntry(course: Course) = HniuTimetableParser.Entry(
        course.name, course.teacher, course.classroom, course.dayOfWeek,
        course.startSection, course.endSection,
        course.selectedWeeks.ifEmpty {
            (course.startWeek..course.endWeek).filter {
                course.weekType != Course.WEEK_TYPE_ODD && course.weekType != Course.WEEK_TYPE_EVEN ||
                    (course.weekType == Course.WEEK_TYPE_ODD && it % 2 == 1) ||
                    (course.weekType == Course.WEEK_TYPE_EVEN && it % 2 == 0)
            }
        }.distinct().sorted(),
    )

    private class LoginRequired : Exception()
}

class HniuRefreshJob : JobService() {
    private val running = mutableMapOf<Int, Job>()
    override fun onStartJob(params: JobParameters): Boolean {
        running.remove(params.jobId)?.cancel()
        running[params.jobId] = CoroutineScope(Dispatchers.Main).launch {
            HniuRefresh.refresh(applicationContext)
            running.remove(params.jobId)
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        running.remove(params.jobId)?.cancel()
        return false
    }

    override fun onDestroy() {
        running.values.forEach { it.cancel() }
        running.clear()
        super.onDestroy()
    }
}
