package com.haooz.chedule

import android.app.Application
import android.content.pm.ApplicationInfo
import android.webkit.WebView
import android.widget.Toast
import androidx.compose.ui.graphics.asAndroidBitmap
import com.haooz.chedule.calendar.AgendaCalendarSync
import com.haooz.chedule.data.AndroidWallpaperBackend
import com.haooz.chedule.data.NativePixels
import com.haooz.chedule.data.ScheduleAppearance
import com.haooz.chedule.data.WallpaperStore
import com.haooz.chedule.data.appearance.AppearanceStore
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.mcp.CloudMcpBridge
import com.haooz.chedule.data.mcp.McpServiceBridge
import com.haooz.chedule.data.mcp.McpServicePrefs
import com.haooz.chedule.data.platform.AgendaCalendarBridge
import com.haooz.chedule.data.platform.AppFiles
import com.haooz.chedule.data.platform.AppInfo
import com.haooz.chedule.data.platform.FileAppFile
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.ScheduleEffects
import com.haooz.chedule.data.platform.initDeviceIdentity
import com.haooz.chedule.data.platform.initToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.storage.AndroidSqlStorage
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.CourseStorage
import com.haooz.chedule.data.util.ignoreFailure
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.LanguageStore
import com.haooz.chedule.mcp.AndroidCloudMcpController
import com.haooz.chedule.mcp.McpForegroundService
import com.haooz.chedule.platform.AndroidScheduleEffects
import com.haooz.chedule.reminder.CourseReminderHelper
import com.haooz.chedule.shizuku.ShizukuManager
import com.haooz.chedule.ui.glass.HwuiShaderWarmup
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.CrashLogHelper
import com.haooz.chedule.ui.utils.FeatureLog
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.UpdateChecker
import com.haooz.chedule.wearable.WearableScheduleSync
import com.haooz.chedule.widget.WidgetMonetColors
import com.haooz.softglass.glass.SoftGlassBackdropAccelerator
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 应用入口：存储初始化与平台能力接线。
 * 运行时数据统一存放在 `nexio.db`（键值表与课程行表同库同事务），不保留第二套存储。
 */
class NexioApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // 必须早于任何窗口 / RenderThread 创建，确保清理发生在 HWUI 读取磁盘缓存之前。
        clearHwuiShaderCacheOnAppUpdate()
        // 稳定设备标识要先于统计 / AI / 反馈调用接线（依赖 ContentResolver）。
        initDeviceIdentity(this)
        initStorage()
        // 后台冷启动（闹钟、开机广播）不经过 Activity，需要在此提前接上。
        ShizukuManager.init(this)

        initPlatformServices()
        initSoftGlass()
        initWallpaper()

        ScheduleEffects.init(AndroidScheduleEffects(this))
        initUiSettings()
        initLogging()
        WidgetMonetColors.installRefresh(this)

        warmUpStorage()
        cleanupTransientFiles()
        initWearableSync()
        armReminderAndWidgetChain()
        initMcp()
        installAgendaCalendarBridge()
        enableWebViewRemoteDebugging()
    }

    private fun initStorage() {
        AndroidSqlStorage.init(this)
        AppStorage.init { name -> AndroidSqlStorage.store(name) }
        CourseStorage.install { AndroidSqlStorage.courseRows() }
    }

    private fun initPlatformServices() {
        // 小部件 / 通知在首帧前取词依赖它。
        AppLanguage.init(LanguageStore.load())

        // :core 只认识 showToast 接口；applicationContext 避免 Toast 持有 Activity。
        initToast { message, long ->
            Toast.makeText(
                this,
                message,
                if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT,
            ).show()
        }

        // :core 无法读取 PackageManager，启动时注入版本号，否则上报的 app_version 会变成 "unknown"。
        AppInfo.init(
            runCatching {
                packageManager.getPackageInfo(packageName, 0).versionName
            }.getOrNull() ?: "unknown",
        )

        // :core 通过接口读文件；readAsset 供内置学校索引的首启引导使用，读取失败由 SchoolRepository 记录并跳过。
        AppFiles.init(
            root = FileAppFile(filesDir),
            readAsset = { name -> assets.open(name).use { it.readBytes() } },
        )

        // 尽早初始化，主界面首帧需要读取壁纸与卡片参数。
        ScheduleAppearance.init(this)
    }

    private fun initSoftGlass() {
        // 壁纸金字塔本地加速；缺少 so 或调用失败时，库内部自动回退到 Kotlin 实现。
        SoftGlassBackdropAccelerator.pyramidBuilder =
            { pixels, width, height, levelCount, blurRadius ->
                NativePixels.buildBackdropPyramid(pixels, width, height, levelCount, blurRadius)
            }
        SoftGlassBackdropAccelerator.verify = BuildConfig.DEBUG

        // 壁纸测光直接采样位图内存，省去整图 toPixelMap 拷贝。
        WallpaperStore.lightnessSampler = { image ->
            NativePixels.measureLightness(image.asAndroidBitmap())
        }
        if (!NativePixels.available) {
            // release 包缺少 so 属于构建事故，明确报错，避免静默回退导致性能下降。
            NexioLog.e("NativePixels", "libnexio_native 未加载，柔光玻璃金字塔回退 Kotlin（性能下降）")
        }
    }

    private fun initWallpaper() {
        // WallpaperStore 通过「接口 + 启动注入」委托 AndroidWallpaperBackend。
        val wallpaperBackend = AndroidWallpaperBackend()
        WallpaperStore.backend = wallpaperBackend

        val wallpaperPreload = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "nexio-wallpaper-preload")
        }.submit(Callable {
            AppearanceStore.currentStyle()
            runCatching { wallpaperBackend.loadNow() }.getOrNull()
        })
        WallpaperStore.synchronousLoader = {
            runCatching { wallpaperPreload.get(3, TimeUnit.SECONDS) }.getOrNull()
        }
    }

    private fun initUiSettings() {
        PredictiveBackSettings.enabled = AppStorage.store("app_preferences")
            .getBoolean(PredictiveBackSettings.KEY_PREDICTIVE_BACK_ANIMATION, true)
        AppMaterialSettings.load()
    }

    private fun initLogging() {
        CrashLogHelper.install(this)

        // FeatureLog 已抽到 :core，轨迹记录在此接回 CrashLogHelper；必须在 install 之后。
        FeatureLog.init(
            trace = { feature, event, detail ->
                CrashLogHelper.trace(feature, event, detail)
            },
            recording = { feature, event, detail ->
                CrashLogHelper.traceRecording(feature, event, detail)
            },
            isRecording = { CrashLogHelper.isRecording },
        )
    }

    private fun initMcp() {
        // 云端 MCP 为可选扩展：配置仅本机加密保存，未启用时不发起网络请求。
        CloudMcpBridge.controller = AndroidCloudMcpController(this)

        // 本地 MCP 服务只监听 127.0.0.1，供手机上的 AI 助手读取课表。
        McpServiceBridge.supported = true
        McpServiceBridge.start = { McpForegroundService.start(this) }
        McpServiceBridge.stop = { McpForegroundService.stop(this) }
        if (McpServicePrefs.isEnabled()) {
            McpForegroundService.start(this)
        }
    }

    /** 覆盖安装后的首次启动清理 HWUI 着色器 / 管线缓存，并在磁盘无有效缓存时标记首启预热。 */
    private fun clearHwuiShaderCacheOnAppUpdate() {
        ignoreFailure {
            val info = packageManager.getPackageInfo(packageName, 0)
            val token = "${info.versionName}#${info.versionCode}#${info.lastUpdateTime}"
            val deviceContext = createDeviceProtectedStorageContext()
            val prefs = deviceContext.getSharedPreferences(HWUI_CACHE_PREFS, MODE_PRIVATE)
            val cacheDirs = listOf(deviceContext.cacheDir, cacheDir).distinct()
            if (prefs.getString(KEY_HWUI_CACHE_TOKEN, null) != token) {
                cacheDirs.forEach { dir ->
                    HWUI_SHADER_CACHE_FILES.forEach { name ->
                        runCatching { File(dir, name).delete() }
                    }
                }
                prefs.edit().putString(KEY_HWUI_CACHE_TOKEN, token).apply()
            }
            HwuiShaderWarmup.pending = !hasHwuiCache(cacheDirs)
        }
    }

    /** 磁盘上存在达到最小有效体积的 HWUI 缓存时才认为本次冷启动无需预热。 */
    private fun hasHwuiCache(cacheDirs: List<File>): Boolean =
        cacheDirs.any { dir ->
            HWUI_SHADER_CACHE_FILES.any { name ->
                val file = File(dir, name)
                file.isFile && file.length() >= MIN_HWUI_CACHE_BYTES
            }
        }

    /**
     * 日程与系统日历的桥接。
     *
     * 权限检查可在此完成；权限请求留在 MainActivity（需要 Activity 级 ActivityResultLauncher）。
     */
    private fun installAgendaCalendarBridge() {
        val app = this
        AgendaCalendarBridge.supported = true
        AgendaCalendarBridge.hasPermission = { AgendaCalendarSync.hasPermission(app) }
        AgendaCalendarBridge.upsertEvent = { item -> AgendaCalendarSync.upsert(app, item) }
        AgendaCalendarBridge.deleteEvent = { id -> AgendaCalendarSync.delete(app, id) }
        AgendaCalendarBridge.clearAllEvents = { AgendaCalendarSync.clearAll(app) }
    }

    /** 仅 debuggable 包开启 WebView 远程调试（chrome://inspect）。 */
    private fun enableWebViewRemoteDebugging() {
        ignoreFailure {
            val debuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            if (debuggable) {
                WebView.setWebContentsDebuggingEnabled(true)
            }
        }
    }

    /** 手表课表推送：启动时注册，课程变更后触发同步。 */
    private fun initWearableSync() {
        ignoreFailure {
            WearableScheduleSync.init(this)
            CourseRepository.getInstance().addCourseChangedListener { _, _ ->
                WearableScheduleSync.onScheduleChanged("course-change")
            }
        }
    }

    /**
     * 后台兜底排上提醒闹钟与小组件刷新链。
     *
     * 该链原本只在 MainActivity 或系统广播中注册；桌面组件、后台接收器等非 Activity 入口拉起进程时
     * 不会重建。这里在 IO 线程幂等重排，保证未打开 App 时小组件也能按时刷新。
     */
    private fun armReminderAndWidgetChain() {
        CoroutineScope(Dispatchers.IO).launch {
            ignoreFailure { CourseReminderHelper.startReminderService(applicationContext) }
        }
    }

    /** 启动预热：提前把热路径命名空间与首屏数据装入缓存，全部在 IO 线程执行。 */
    private fun warmUpStorage() {
        CoroutineScope(Dispatchers.IO).launch {
            HOT_NAMESPACES.forEach { name -> ignoreFailure { AppStorage.store(name) } }

            val repository = CourseRepository.getInstance()

            // 课程读取预热，避免首屏组合时再走一遍首次加载。
            runCatching {
                repository.getScheduleNames().forEach { schedule ->
                    ignoreFailure { repository.getCoursesForSchedule(schedule) }
                }
            }.onFailure { NexioLog.w(TAG, "课程预热失败（首屏会再读一次）", it) }

            // 课表设置预热：周次 / 开学日 / 作息 / 重组规则。
            runCatching {
                repository.getTeachingWeekReorganizations()
                repository.getTotalWeeks()
                repository.getCurrentWeek()
                repository.getClassStartTime()
                repository.getCurrentSectionTimes()
            }.onFailure { NexioLog.w(TAG, "课表设置预热失败（首屏会再读一次）", it) }

            // 节假日按年反序列化开销较大，预热后可直接命中快照缓存。
            runCatching {
                HolidayManager.loadAllByYear()
            }.onFailure { NexioLog.w(TAG, "节假日预热失败（首屏会再读一次）", it) }
        }
    }

    /** 清理过期的分享卡片与检查更新 APK，避免 cache / files 无界膨胀。 */
    private fun cleanupTransientFiles() {
        CoroutineScope(Dispatchers.IO).launch {
            ignoreFailure {
                val now = System.currentTimeMillis()
                File(cacheDir, "share").listFiles()?.forEach { file ->
                    val expired = now - file.lastModified() > DAY_MS
                    if (file.isFile && file.name.startsWith("share_") && expired) {
                        file.delete()
                    }
                }
                // 更新 APK 按 latest_tag 保留完整包，不按 mtime 只留最新。
                UpdateChecker.cleanupTransientApks(this@NexioApplication)
            }
        }
    }

    private companion object {
        const val TAG = "NexioApplication"
        const val DAY_MS = 24L * 60 * 60 * 1000
        const val HWUI_CACHE_PREFS = "hwui_shader_cache_reset"
        const val KEY_HWUI_CACHE_TOKEN = "cleared_for_version"

        /** HWUI 写入 cacheDir 的着色器 / 管线缓存文件名。 */
        val HWUI_SHADER_CACHE_FILES = arrayOf(
            "com.android.skia.shaders_cache",
            "com.android.skia.pipelines_cache",
        )

        /** 小于此体积视为空缓存 / 残缺缓存；观测到的有效主界面缓存约 440 KB。 */
        const val MIN_HWUI_CACHE_BYTES = 64L * 1024

        /**
         * 启动路径会命中的存储命名空间。
         *
         * 提前放入 [AppStorage] 缓存，避免 Receiver / 小部件首次访问时在各线程重复加锁加载。
         */
        val HOT_NAMESPACES = arrayOf(
            "appearance_settings",     // 壁纸变换 + 卡片参数
            "course_schedule_prefs",   // 课程 / 设置
            "app_preferences",         // 主界面开关
            "course_reminder_prefs",   // 提醒开关
            "app_theme_prefs",         // 主题模式
            "countdown_state",         // 实况倒计时
            "island_countdown_state",  // 超级岛状态
            "island_countdown_state_test",
            "reminder_sent_history",   // 提醒去重
            "reminder_alarm_registry", // 闹钟 requestCode 登记
            "day_change_state",
            "crash_log_prefs",         // 崩溃日志录制状态
        )
    }
}