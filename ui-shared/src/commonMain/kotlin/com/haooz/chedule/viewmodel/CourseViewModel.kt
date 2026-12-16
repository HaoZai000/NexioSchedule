package com.haooz.chedule.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.holiday.TeachingWeekReorganizationRule
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.TeachingWeekReorganization
import com.haooz.chedule.data.platform.AgendaCalendarBridge
import com.haooz.chedule.data.platform.ScheduleEffects
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.randomUuidV4
import com.haooz.chedule.data.platform.synchronizedOn
import com.haooz.chedule.data.repo.AgendaRepository
import com.haooz.chedule.data.repo.CourseConflictHint
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.repo.ScheduleWeekContent
import com.haooz.chedule.data.util.formatSlashDate
import com.haooz.chedule.data.util.minusDays
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.ui.utils.FeatureLog
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

/**
 * 无参构造以适配 AndroidX `viewModel()` 默认工厂；提醒/小组件/手表能力走 `:core` 的 [ScheduleEffects] 出口，不再持有 Application。
 */
class CourseViewModel : ViewModel() {

    private val repository = CourseRepository()
    private var loadedScheduleId = repository.getCurrentScheduleId()
    private var loadedTeachingWeekReorganizations =
        repository.getTeachingWeekReorganizations(loadedScheduleId)

    private val _courses = MutableStateFlow<List<Course>>(emptyList())
    val courses: StateFlow<List<Course>> = _courses.asStateFlow()

    // 教学周重组规则在 IO 读好再发出去，避免根组合/课表页在主线程重复查库
    private val _teachingWeekReorganizations =
        MutableStateFlow(loadedTeachingWeekReorganizations)
    val teachingWeekReorganizations: StateFlow<List<TeachingWeekReorganizationRule>> =
        _teachingWeekReorganizations.asStateFlow()

    // 每次重新加载数据时递增，用于强制 UI 重组
    private val _dataVersion = MutableStateFlow(0)
    val dataVersion: StateFlow<Int> = _dataVersion.asStateFlow()

    /** 上次向小组件广播刷新的日期，用于同一天内内容未变时跳过广播 */
    private var lastWidgetRefreshDate: LocalDate? = null
    private val courseRefreshLock = Any()

    /** 节假日/调休等外部数据变更时 bump，让今日页 remember 失效（不重载课程列表） */
    fun bumpDataVersion() {
        _dataVersion.value++
    }

    private val _currentWeek = MutableStateFlow(1)
    val currentWeek: StateFlow<Int> = _currentWeek.asStateFlow()

    private val _isSemesterStarted = MutableStateFlow(true)
    val isSemesterStarted: StateFlow<Boolean> = _isSemesterStarted.asStateFlow()

    private val _totalWeeks = MutableStateFlow(20)
    val totalWeeks: StateFlow<Int> = _totalWeeks.asStateFlow()

    private val _classStartTime = MutableStateFlow("2025-09-01")
    val classStartTime: StateFlow<String> = _classStartTime.asStateFlow()

    // 1-7 对应周一~周日
    private val _selectedDay = MutableStateFlow(1)
    val selectedDay: StateFlow<Int> = _selectedDay.asStateFlow()

    private val _selectedStartSection = MutableStateFlow(1)
    val selectedStartSection: StateFlow<Int> = _selectedStartSection.asStateFlow()

    private val _selectedEndSection = MutableStateFlow(2)
    val selectedEndSection: StateFlow<Int> = _selectedEndSection.asStateFlow()

    private val _showAddDialog = MutableStateFlow(false)
    val showAddDialog: StateFlow<Boolean> = _showAddDialog.asStateFlow()

    /** 添加弹窗顶部是否显示「课程 / 日程」分段控件：只有时间轴视图传 true。 */
    private val _addDialogAllowAgenda = MutableStateFlow(false)
    val addDialogAllowAgenda: StateFlow<Boolean> = _addDialogAllowAgenda.asStateFlow()

    /** 添加弹窗打开时落在哪一天：空白点开就是那一天，日程的日期初值取它。 */
    private val _addDialogDate = MutableStateFlow<LocalDate?>(null)
    val addDialogDate: StateFlow<LocalDate?> = _addDialogDate.asStateFlow()

    /** 正在编辑的日程；非空时弹窗以「日程」分段打开。 */
    private val _editingAgenda = MutableStateFlow<AgendaItem?>(null)
    val editingAgenda: StateFlow<AgendaItem?> = _editingAgenda.asStateFlow()

    private val agendaRepository = AgendaRepository()

    private val _agendaItems = MutableStateFlow<List<AgendaItem>>(emptyList())
    val agendaItems: StateFlow<List<AgendaItem>> = _agendaItems.asStateFlow()

    /** 空白格添加时的默认周次；调课日应传 followWeek（被调来源周） */
    private val _addDialogDefaultWeeks = MutableStateFlow<Set<Int>>(emptySet())
    val addDialogDefaultWeeks: StateFlow<Set<Int>> = _addDialogDefaultWeeks.asStateFlow()

    /** 添加时的默认自定义时间（时间轴空白点开）：非空即弹窗以自定义时间模式打开 */
    private val _addDialogCustomTime = MutableStateFlow<Pair<String, String>?>(null)
    val addDialogCustomTime: StateFlow<Pair<String, String>?> = _addDialogCustomTime.asStateFlow()

    private val _showJumpWeekDialog = MutableStateFlow(false)
    val showJumpWeekDialog: StateFlow<Boolean> = _showJumpWeekDialog.asStateFlow()

    private val _editingCourse = MutableStateFlow<Course?>(null)
    val editingCourse: StateFlow<Course?> = _editingCourse.asStateFlow()

    private val _isHoliday = MutableStateFlow(false)

    /** 学期内实际有课程或日程的周次；顶栏据此判断「放假中」。 */
    private val _weeksWithContent = MutableStateFlow<Set<Int>>(emptySet())
    val weeksWithContent: StateFlow<Set<Int>> = _weeksWithContent.asStateFlow()

    private val courseChangedListener: (String, String) -> Unit = { action, changeId ->
        val reorganizationChanged = action == "settings" &&
            changeId == "teaching_week_reorganizations"
        val restoreChanged = action == "restore"
        viewModelScope.launch(ioDispatcher) {
            synchronizedOn(courseRefreshLock) {
                // 切表、改名和删除回退都可能只发无 changeId 的 settings，不能仅凭事件名判定。
                val scheduleChanged = loadedScheduleId != repository.getCurrentScheduleId()
                val essentialChanged = scheduleChanged || reorganizationChanged || restoreChanged ||
                    (action == "settings" && changeId == "current_schedule")
                // 读完再统一 bump：先 bump 会让界面用旧 courses 配新 dataVersion 白重组一次
                var changed = essentialChanged && loadEssentialData()
                if (loadCourses()) changed = true
                if (changed) _dataVersion.value++
                // 课程变更后重排闹钟并驱动 widget 刷新链，否则新课程在提醒窗口内无驱动源
                rescheduleReminders()
            }
        }
    }

    /**
     * 日程变更：只换 [agendaItems] 这一条流，不动 dataVersion。
     *
     * dataVersion 会被课表页用来重算「全周次 × 全课程」两张表，日程改动与它们无关，
     * bump 一次就是白算一遍整张课表。
     */
    private val agendaChangedListener: () -> Unit = {
        viewModelScope.launch(ioDispatcher) {
            synchronizedOn(courseRefreshLock) {
                _agendaItems.value = agendaRepository.getAll()
                recomputeWeeksWithContent()
            }
        }
    }

    init {
        repository.addCourseChangedListener(courseChangedListener)
        agendaRepository.addChangedListener(agendaChangedListener)
        synchronizedOn(courseRefreshLock) { loadEssentialData() }
        viewModelScope.launch(ioDispatcher) {
            synchronizedOn(courseRefreshLock) {
                _agendaItems.value = agendaRepository.getAll()
                loadCourses()
            }
        }
    }

    private fun rescheduleReminders() {
        // 提醒服务是 Android 专有（AlarmManager），走 :core 的出口回调，
        // 由 NexioApplication 注入的 AndroidScheduleEffects 接过去。
        ScheduleEffects.rescheduleReminders()
    }

    /**
     * 只在「会影响课表渲染的数据」真的变了才返回 true。
     *
     * 不要无条件 `_dataVersion.value++`：MainScheduleScreen 的 weekendDaysByWeek / weekFilteredCourses 都以 dataVersion 为 key 预计算「全周次 × 全课程」两张表，无脑 bump 会让每次从二级页返回时在主线程整表重算，恰好落在 MainActivity 刚 resume 的那几帧上 → 返回时卡一下。
     */
    private fun loadEssentialData(): Boolean {
        val currentScheduleId = repository.getCurrentScheduleId()
        val currentRules = repository.getTeachingWeekReorganizations(currentScheduleId)
        val scheduleChanged = currentScheduleId != loadedScheduleId
        var changed = scheduleChanged || currentRules != loadedTeachingWeekReorganizations
        loadedScheduleId = currentScheduleId
        loadedTeachingWeekReorganizations = currentRules
        if (_teachingWeekReorganizations.value != currentRules) {
            _teachingWeekReorganizations.value = currentRules
        }
        // 切表后节假日分区变了：在 IO 先把快照解析好，UI 重组时不再主线程解析 JSON
        if (scheduleChanged) HolidayManager.loadAllByYear()
        val newTotalWeeks = repository.getTotalWeeks()
        val newClassStartTime = repository.getClassStartTime()
        if (_totalWeeks.value != newTotalWeeks || _classStartTime.value != newClassStartTime) {
            changed = true
        }
        _totalWeeks.value = newTotalWeeks
        _classStartTime.value = newClassStartTime

        val calculatedWeek = calculateCurrentWeekFromDate(newClassStartTime)
        if (_currentWeek.value != calculatedWeek) changed = true
        _currentWeek.value = calculatedWeek
        if (repository.getCurrentWeek() != calculatedWeek) {
            repository.setCurrentWeek(calculatedWeek)
        }

        recomputeWeeksWithContent()
        val holiday = isWeekHoliday(calculatedWeek)
        if (_isHoliday.value != holiday) changed = true
        _isHoliday.value = holiday
        return changed
    }

    private fun loadCourses(): Boolean {
        val newCourses = repository.getAllCourses()
        var changed = _courses.value != newCourses
        _courses.value = newCourses
        recomputeWeeksWithContent()
        val holiday = isWeekHoliday(_currentWeek.value)
        if (_isHoliday.value != holiday) changed = true
        _isHoliday.value = holiday
        updateWidgetsIfNeeded(contentChanged = changed)
        return changed
    }

    private fun applyCoursesAndRefreshWidgets(courses: List<Course>) {
        synchronizedOn(courseRefreshLock) {
            _courses.value = courses
            // 调课/交换可能不改变 size，必须 bump 才能让 dayRange 等按 dataVersion 记忆的 UI 重算
            _dataVersion.value++
            recomputeWeeksWithContent()
            _isHoliday.value = isWeekHoliday(_currentWeek.value)
            updateWidgets()
        }
    }

    private fun mutateCourses(mutation: () -> List<Course>) {
        synchronizedOn(courseRefreshLock) {
            applyCoursesAndRefreshWidgets(mutation())
        }
        ScheduleEffects.syncWearable("course-mutate")
        // 课程变了要重排闹钟：增删改/调课/交换都走 saveCourses(notify=false)
        viewModelScope.launch(ioDispatcher) { rescheduleReminders() }
        // 跨 ViewModel 实例广播：主页与管理页各自持有独立 CourseViewModel，
        // 不广播的话管理页改色/改时段后主页要重启 App 才刷新
        repository.notifyCoursesBulkChanged()
    }

    private fun updateWidgets() {
        viewModelScope.launch {
            ScheduleEffects.refreshWidgets()
        }
    }

    /**
     * 小组件广播：内容变了、或跨天（今日/明日预告与周次都随时间变）才发。每次 resume 都无条件广播会让 provider 在本进程主线程重建所有 RemoteViews，正好和主界面 resume 后的重组撞在一起。跨天仍会刷，不会漏掉日期滚动。
     */
    private fun updateWidgetsIfNeeded(contentChanged: Boolean) {
        val today = todayLocalDate()
        if (!contentChanged && lastWidgetRefreshDate == today) return
        lastWidgetRefreshDate = today
        updateWidgets()
    }

    private fun loadData() {
        val essentialChanged = loadEssentialData()
        val coursesChanged = loadCourses()
        // 显式加载：只有数据真的变了才驱动 UI 重算（见 loadEssentialData 注释）
        if (essentialChanged || coursesChanged) _dataVersion.value++
    }

    // 返回 Job：调用方需等待加载完成后再截取新课表快照
    fun reloadCourses(): Job {
        com.haooz.chedule.ui.utils.FeatureLog.t("课程数据", "reload")
        return viewModelScope.launch(ioDispatcher) {
            synchronizedOn(courseRefreshLock) { loadData() }
        }
    }

    // 云同步导入后刷新周次等基本数据
    fun refreshEssentialData() {
        synchronizedOn(courseRefreshLock) {
            if (loadEssentialData()) _dataVersion.value++
            rescheduleReminders()
        }
    }

    /** Refresh rule-dependent screen caches after an in-place tablet settings edit. */
    fun refreshTeachingWeekReorganizations() {
        synchronizedOn(courseRefreshLock) {
            if (loadEssentialData()) _dataVersion.value++
        }
    }

    // Rebase the semester start so the selected teaching week remains stable under merge rules.
    fun setCurrentWeek(week: Int) {
        synchronizedOn(courseRefreshLock) {
            FeatureLog.t("课表", "set_week", "week=$week")
            val oldWeek = _currentWeek.value
            val newStartDate = if (week != oldWeek) {
                val semesterStartDate = LocalDate.parse(_classStartTime.value.replace("/", "-"))
                TeachingWeekReorganization.semesterStartDateForTeachingWeekOnDate(
                    semesterStartDate = semesterStartDate,
                    date = todayLocalDate(),
                    teachingWeek = week.toLong(),
                    rules = repository.getTeachingWeekReorganizations(),
                    // 须用具名 return@synchronizedOn：该锁非 inline，非局部 return 不被允许，而 lambda 即函数体，具名返回行为一致。
                ) ?: return@synchronizedOn
            } else null
            _currentWeek.value = week
            repository.setCurrentWeek(week)
            _isHoliday.value = isWeekHoliday(week)

            if (newStartDate != null) {
                val newStartDateStr = newStartDate.formatSlashDate()
                _classStartTime.value = newStartDateStr
                repository.setClassStartTime(newStartDateStr)
                updateWidgets()
            }
            rescheduleReminders()
        }
    }

    fun setClassStartTime(time: String) {
        // 教务导入常给 yyyy-MM-dd；先规范化，避免被 getClassStartTime 重置成今天
        val normalized = CourseRepository.normalizeClassStartDate(time) ?: return
        synchronizedOn(courseRefreshLock) {
            _classStartTime.value = normalized
            repository.setClassStartTime(normalized)

            val newWeek = calculateCurrentWeekFromDate(normalized)
            _currentWeek.value = newWeek
            repository.setCurrentWeek(newWeek)
            recomputeWeeksWithContent()
            _isHoliday.value = isWeekHoliday(newWeek)
            rescheduleReminders()
        }
    }

    fun setTotalWeeks(weeks: Int) {
        if (weeks !in 1..CourseRepository.MAX_TOTAL_WEEKS) return
        synchronizedOn(courseRefreshLock) {
            _totalWeeks.value = weeks
            repository.setTotalWeeks(weeks)
            recomputeWeeksWithContent()
            _isHoliday.value = isWeekHoliday(_currentWeek.value)
        }
    }

    // 周次 = (今天 - 开学周一) / 7 + 1；开学周一为开始上课日期所在周的周一
    private fun calculateCurrentWeekFromDate(startDate: String): Int {
        return try {
            val today = todayLocalDate()
            val start = LocalDate.parse(startDate.replace("/", "-"))
            val startMonday = start.minusDays((start.dayOfWeek.isoDayNumber - 1).toLong())
            _isSemesterStarted.value = today >= startMonday
            val week = TeachingWeekReorganization.mapDate(
                semesterStartDate = start,
                date = today,
                rules = repository.getTeachingWeekReorganizations(),
            ).week.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
            // 刻意不 clamp：允许 0/负数（未开学）或 >totalWeeks（已结束）
            week
        } catch (_: Exception) {
            _isSemesterStarted.value = true
            1
        }
    }

    /** 重算「有课程或日程」的周次；课程和日程任一变化都要刷新。 */
    private fun recomputeWeeksWithContent() {
        val semesterStartDate = runCatching {
            LocalDate.parse(_classStartTime.value.replace("/", "-"))
        }.getOrNull()
        val next = if (semesterStartDate == null) {
            emptySet()
        } else {
            ScheduleWeekContent.weeksWithContent(
                totalWeeks = _totalWeeks.value,
                courses = _courses.value,
                agendaItems = _agendaItems.value,
                semesterStartDate = semesterStartDate,
                rules = _teachingWeekReorganizations.value,
            )
        }
        if (_weeksWithContent.value != next) _weeksWithContent.value = next
    }

    // 假期 = 超出总周数，或学期内这一周没有任何课程/日程。
    fun isWeekHoliday(week: Int): Boolean =
        ScheduleWeekContent.isHoliday(week, _totalWeeks.value, _weeksWithContent.value)

    fun addCourse(course: Course) {
        mutateCourses { repository.addCourse(course) }
    }

    fun updateCourse(course: Course) {
        mutateCourses { repository.updateCourse(course) }
    }

    fun updateCoursesByName(oldName: String, updated: Course) {
        mutateCourses { repository.updateCoursesByName(oldName, updated) }
    }

    fun deleteCourse(courseId: String) {
        mutateCourses { repository.deleteCourse(courseId) }
    }

    fun deleteCourseForWeek(courseId: String, week: Int) {
        mutateCourses { repository.deleteCourseForWeek(courseId, week) }
    }

    fun moveCourseForWeek(
        sourceCourseId: String,
        week: Int,
        targetDayOfWeek: Int,
        targetStartSection: Int,
        targetEndSection: Int,
        /** 目标位周次；调休列的目标周（followWeek）与源周不同时为跨周移动，默认同周 */
        targetWeek: Int = week,
    ) {
        mutateCourses {
            repository.moveCourseForWeek(
                sourceCourseId, week, targetDayOfWeek, targetStartSection, targetEndSection,
                targetWeek,
            )
        }
    }

    /**
     * 时间轴里拖动自定义时间课：只换该周的星期与起止时刻（"HH:mm"），时长由调用方按拖动前算好。
     * [targetWeek] 与 [week] 不同表示跨周（拖到调休列或翻周后松手）。
     */
    fun moveCustomTimeCourseForWeek(
        sourceCourseId: String,
        week: Int,
        targetDayOfWeek: Int,
        targetStartTime: String,
        targetEndTime: String,
        targetWeek: Int = week,
    ) {
        mutateCourses {
            repository.moveCustomTimeCourseForWeek(
                sourceCourseId, week, targetDayOfWeek, targetStartTime, targetEndTime, targetWeek
            )
        }
    }

    fun swapCoursesForWeek(
        sourceCourseId: String,
        targetCourseId: String,
        week: Int,
        targetWeek: Int = week
    ) {
        mutateCourses { repository.swapCoursesForWeek(sourceCourseId, targetCourseId, week, targetWeek) }
    }

    fun replaceCourses(courses: List<Course>) {
        synchronizedOn(courseRefreshLock) {
            val currentScheduleId = repository.getCurrentScheduleId()
            val coursesWithSchedule = courses.map { course ->
                if (course.scheduleId.isEmpty()) {
                    course.copy(scheduleId = currentScheduleId)
                } else {
                    course
                }
            }
            repository.saveCourses(coursesWithSchedule)
            _courses.value = coursesWithSchedule
            _dataVersion.value++
            updateWidgets()
        }
    }

    fun appendCourses(courses: List<Course>) {
        synchronizedOn(courseRefreshLock) {
            val currentScheduleId = repository.getCurrentScheduleId()
            // 补 scheduleId，id 冲突时重新生成
            val existingIds = _courses.value.map { it.id }.toSet()
            val coursesWithSchedule = courses.map { course ->
                val withSchedule = if (course.scheduleId.isEmpty()) {
                    course.copy(scheduleId = currentScheduleId)
                } else {
                    course
                }
                if (withSchedule.id.isEmpty() || withSchedule.id in existingIds) {
                    withSchedule.copy(id = randomUuidV4())
                } else {
                    withSchedule
                }
            }
            val merged = _courses.value + coursesWithSchedule
            repository.saveCourses(merged)
            _courses.value = merged
            _dataVersion.value++
            updateWidgets()
        }
    }

    fun showAddDialog(
        dayOfWeek: Int? = null,
        startSection: Int? = null,
        endSection: Int? = null,
        defaultWeeks: Set<Int> = emptySet(),
        customStartTime: String? = null,
        customEndTime: String? = null,
        /**
         * 顶部显示「课程 / 日程」分段控件。只有时间轴视图传 true：
         * 网格里点到的是「某一格课」，那一刻不谈日程。
         */
        allowAgenda: Boolean = false,
        /** 打开时落在这天（时间轴点空白的那天），日程日期初值取它；空则跟随 selectedDay。 */
        date: LocalDate? = null,
    ) {
        _editingCourse.value = null
        _editingAgenda.value = null
        _selectedDay.value = dayOfWeek ?: date?.dayOfWeek?.isoDayNumber ?: 0
        if (startSection != null) {
            _selectedStartSection.value = startSection
            _selectedEndSection.value = endSection ?: startSection
        }
        _addDialogDefaultWeeks.value = defaultWeeks
        _addDialogCustomTime.value =
            if (customStartTime != null && customEndTime != null) {
                customStartTime to customEndTime
            } else {
                null
            }
        _addDialogAllowAgenda.value = allowAgenda
        _addDialogDate.value = date
        _showAddDialog.value = true
    }

    fun showEditDialog(course: Course) {
        _editingCourse.value = course
        _editingAgenda.value = null
        _addDialogDefaultWeeks.value = emptySet()
        _addDialogCustomTime.value = null
        _addDialogAllowAgenda.value = false
        _addDialogDate.value = null
        _showAddDialog.value = true
    }

    /** 点日程卡片：同一个弹窗，以「日程」分段打开并带出原值。 */
    fun showEditAgendaDialog(item: AgendaItem) {
        _editingCourse.value = null
        _editingAgenda.value = item
        _addDialogDefaultWeeks.value = emptySet()
        _addDialogCustomTime.value = null
        _addDialogAllowAgenda.value = true
        _addDialogDate.value = runCatching { LocalDate.parse(item.date) }.getOrNull()
        _showAddDialog.value = true
    }

    fun hideDialog() {
        _showAddDialog.value = false
        _editingCourse.value = null
        _editingAgenda.value = null
        _addDialogDefaultWeeks.value = emptySet()
        _addDialogCustomTime.value = null
        _addDialogDate.value = null
    }

    /**
     * 保存日程，并**覆盖写入**系统日历里对应的事件。
     *
     * 每次编辑都先删后插（按 `CUSTOM_APP_URI` 认领），不做增量对比：
     * 日历事件的字段散落在 Events / Reminders 两张表，逐字段对账的成本远高于重写一条。
     */
    fun upsertAgenda(item: AgendaItem) {
        agendaRepository.upsert(item)
        val bridge = AgendaCalendarBridge
        if (!bridge.supported) return
        viewModelScope.launch(ioDispatcher) { bridge.upsertEvent(item) }
    }

    fun deleteAgenda(id: String) {
        agendaRepository.delete(id)
        val bridge = AgendaCalendarBridge
        if (!bridge.supported) return
        viewModelScope.launch(ioDispatcher) { bridge.deleteEvent(id) }
    }

    /**
     * 功能包同步的整份替换：按 id 前缀删除旧记录并写入新记录，同时对齐系统日历。
     * 本地日程仓库落盘后 [agendaItems] 会由变更监听自动刷新。
     */
    fun replaceAgendaPrefix(prefix: String, items: List<AgendaItem>) {
        val oldIds = agendaRepository.getAll().filter { it.id.startsWith(prefix) }.map { it.id }.toSet()
        agendaRepository.replacePrefix(prefix, items)
        val bridge = AgendaCalendarBridge
        if (!bridge.supported) return
        viewModelScope.launch(ioDispatcher) {
            val allowed = runCatching { bridge.hasPermission() }.getOrDefault(false)
            if (!allowed) return@launch
            val newIds = items.map { it.id }.toSet()
            (oldIds - newIds).forEach { bridge.deleteEvent(it) }
            items.forEach { bridge.upsertEvent(it) }
        }
    }

    fun showJumpWeekDialog() {
        _showJumpWeekDialog.value = true
    }

    fun hideJumpWeekDialog() {
        _showJumpWeekDialog.value = false
    }

    /** @param weeks 用户当前选中的周次：只报这几周里的重叠，空集直接不提示 */
    fun getConflictHints(
        dayOfWeek: Int,
        startSection: Int,
        endSection: Int,
        weeks: Set<Int>,
        excludeIds: Set<String> = emptySet(),
        startTime: String? = null,
        endTime: String? = null
    ): List<CourseConflictHint> = repository.getConflictHints(
        dayOfWeek, startSection, endSection, weeks, excludeIds, startTime, endTime
    )

    fun getCoursesAtSlot(
        week: Int,
        dayOfWeek: Int,
        startSection: Int,
        endSection: Int,
        startTime: String? = null,
        endTime: String? = null,
    ): List<Course> {
        return repository.getCoursesAtSlot(
            week, dayOfWeek, startSection, endSection, startTime, endTime
        )
    }

    override fun onCleared() {
        super.onCleared()
        repository.removeCourseChangedListener(courseChangedListener)
        agendaRepository.removeChangedListener(agendaChangedListener)
    }
}
