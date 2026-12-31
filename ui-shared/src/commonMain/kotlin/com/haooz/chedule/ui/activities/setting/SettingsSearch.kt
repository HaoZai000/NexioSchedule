package com.haooz.chedule.ui.activities.setting

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.ai.AiByokStore
import com.haooz.chedule.data.ai.AiProviders
import com.haooz.chedule.data.platform.currentSdkLevel
import com.haooz.chedule.i18n.AboutStr
import com.haooz.chedule.i18n.AiStr
import com.haooz.chedule.i18n.BackupStr
import com.haooz.chedule.i18n.ChromeStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.FeedbackStr
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.i18n.MascotStr
import com.haooz.chedule.i18n.McpStr
import com.haooz.chedule.i18n.MiscStr
import com.haooz.chedule.i18n.PreferenceStr
import com.haooz.chedule.i18n.ReminderStr
import com.haooz.chedule.i18n.SchedStr
import com.haooz.chedule.i18n.SettingsStr
import com.haooz.chedule.i18n.TimeCfgStr
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.navigation.AppRoute
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.isAndroidPlatform
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.searchbar.InputField
import com.haooz.nexioui.searchbar.SearchBar
import com.haooz.nexioui.icon.extended.Search
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Close
import com.haooz.nexioui.scrolledge.LocalScrollEdgeState
import com.haooz.nexioui.topbarmaterial.LocalTopBarMaterial
import com.haooz.nexioui.topbarmaterial.TopBarMaterialThreshold
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.topbarmaterial.rememberTopBarMaterialState
import com.haooz.nexioui.theme.NexioTheme

/** 搜索框整块占用的高度（上下间距 + 输入框最小高度），列表按它让位。 */
internal val SettingsSearchBarBlockHeight = 59.dp

/**
 * 设置页搜索状态。
 *
 * 状态要提升到路由层：搜索框必须画在 `DocumentPageScaffold` 的页面采样层
 * **之外**（`headerOverlay`），否则它会成为被采样子树的一部分，采样到自己。
 */
class SettingsSearchState {
    var query by mutableStateOf("")
    var expanded by mutableStateOf(false)
    /** 列表是否已滚起（由列表侧写入，搜索框据此决定是否显材质） */
    var listScrolled by mutableStateOf(false)

    companion object {
        /** 跳转后返回时搜索仍保持展开，需要随路由保存 */
        val Saver = listSaver<SettingsSearchState, Any>(
            save = { listOf(it.query, it.expanded) },
            restore = {
                SettingsSearchState().apply {
                    query = it[0] as String
                    expanded = it[1] as Boolean
                }
            },
        )
    }
}

@Composable
internal fun rememberSettingsSearchState(): SettingsSearchState =
    rememberSaveable(saver = SettingsSearchState.Saver) { SettingsSearchState() }

/** 无材质档：搜索框玻璃恒定关闭 */
private val NoGlassAlpha: () -> Float = { 0f }

/**
 * 搜索框本体：由路由挂在 `DocumentPageScaffold.headerOverlay` 上，
 * 采样页面级 [backdrop]，位置与教务导入页一致（标题下方、跟随折叠）。
 */
@Composable
internal fun SettingsSearchHeader(
    state: SettingsSearchState,
    backdrop: GlassBackdrop,
    /**
     * 栈上已压子页时为 true。此时搜索框自身的返回拦截要让位给路由栈：
     * 预测性返回处理器按 LIFO 抢占，搜索框后注册会盖过 NavStack，不松开就会把返回手势吃掉。
     */
    deferBackToStack: Boolean = false,

) {
    val glassDisabled = AppMaterialSettings.isNoneTier()
    // 优先用页面下发的那一份（与返回键同帧）；独立使用时退回自己的判据
    val pageEdge = LocalScrollEdgeState.current
    val thresholdPx = with(LocalDensity.current) { TopBarMaterialThreshold.toPx() }
    val material = LocalTopBarMaterial.current
        ?: rememberTopBarMaterialState {
            // 列表滚过阈值，或内容不足一屏被向上顶出边缘（与全站判据同一支）
            state.listScrolled || pageEdge?.isUnderEdge(thresholdPx) == true
        }
    // 无材质档：搜索框本来就没有玻璃，恒定 0
    val glassAlpha: () -> Float = if (glassDisabled) NoGlassAlpha else material.alpha
    val horizontalPadding = if (isTabletWidth()) 20.dp else 16.dp
    SettingsSearchField(
        query = state.query,
        onQueryChange = { state.query = it },
        expanded = state.expanded && !deferBackToStack,
        onExpandedChange = { state.expanded = it },
        backdrop = if (glassDisabled) null else backdrop,
        backdropAlpha = glassAlpha(),
        shadowAlpha = glassAlpha(),
        modifier = Modifier.padding(
            // SearchBar 的输入框自带 10dp 内边距，这里补足差值，让胶囊与下方卡片左右对齐
            start = (horizontalPadding - 10.dp).coerceAtLeast(0.dp),
            top = 8.dp,
            end = (horizontalPadding - 10.dp).coerceAtLeast(0.dp),
            bottom = 6.dp,
        ),
    )
}

/**
 * 搜索结果的入口分组：与设置首页的入口一一对应，决定结果卡片顺序与左侧图标。
 */
internal enum class SettingsSearchGroup(val label: L10n) {
    Schedule(SettingsStr.scheduleSettings),
    Reminder(SettingsStr.courseReminder),
    AiFeatures(SettingsStr.aiFeatures),
    Widget(SettingsStr.homeScreenWidget),
    Personalization(SettingsStr.appPreferences),
    ImportExport(SettingsStr.importExport),
    Backup(SettingsStr.scheduleBackup),
    Update(SettingsStr.updateSettings),
    About(SettingsStr.aboutApp),
    Donate(SettingsStr.destAppreciate),
    Feedback(SettingsStr.destCommunication),
}

/**
 * 一条可搜索的设置项。
 *
 * @param ancestors 面包屑上级：分组名 +（可选的）页内小节名。
 * @param summary 只参与关键词匹配、不在结果行里显示；可拼上同义说法当别名。
 * @param route 命中后打开的设置页。
 */
internal data class SettingsSearchEntry(
    val group: SettingsSearchGroup,
    val title: String,
    val summary: String?,
    val ancestors: List<String>,
    val route: AppRoute,
) {
    /** 副标题：完整面包屑（含本项标题），如「蓝牙/高级设置/蓝牙设备黑名单」。 */
    val breadcrumb: String get() = (ancestors + title).joinToString("/")
}

private fun entry(
    group: SettingsSearchGroup,
    title: String,
    route: AppRoute,
    summary: String? = null,
    section: String? = null,
): SettingsSearchEntry = SettingsSearchEntry(
    group = group,
    title = title,
    summary = summary,
    ancestors = listOfNotNull(group.label(), section),
    route = route,
)

/**
 * 搜索索引的可见性前提。
 *
 * 索引是静态表，页面上的入口却随宿主与机型变：iOS / 鸿蒙不渲染更新页、小米商店没上架，
 * 这些项被索引收录后，用户搜到的是「这台机器上并不存在的设置」，跳过去只剩空页。
 * 所以建索引时按本机真实可渲染的范围裁剪，而不是把「全平台全集」直接喂给搜索。
 */
internal data class SettingsSearchScope(
    /** 宿主是否渲染「更新设置」入口（iOS / 鸿蒙不渲染）。 */
    val showUpdate: Boolean = true,
    /** 宿主是否渲染「桌面小部件」入口。 */
    val showWidget: Boolean = true,
    val showXiaomiWidgets: Boolean = false,
    /** 本机应用商店是否已上架（决定「应用商店更新」；未上架跳过去只会看到空详情页）。 */
    val appStoreListed: Boolean = false,
    /** 是否超级岛设备（决定「超级岛光晕」）。 */
    val islandSupported: Boolean = false,
    /** 当前服务商是否不是免费额度（免费额度下 BYOK 输入框整组隐藏）。 */
    val byokEnabled: Boolean = false,
    /** 当前服务商是否自定义（只有自定义服务商才让填 Base URL）。 */
    val byokCustom: Boolean = false,
)

/**
 * 设置项搜索索引。按设置首页入口顺序排列；每个入口下覆盖该页的可见设置项与开关。
 * 文案全部取 i18n，切换语言后重建即可跟随。
 *
 * 只收「本机当前真的能看见的行」：弹窗标题、折叠块内的项、平台不支持的能力都不进索引。
 */
internal fun settingsSearchIndex(
    scope: SettingsSearchScope = SettingsSearchScope(),
): List<SettingsSearchEntry> = buildList {
    // ── 课表管理 ──
    val schedule = SettingsSearchGroup.Schedule
    add(entry(schedule, SettingsStr.scheduleSettings(), AppRoute.ScheduleSettings))
    add(entry(schedule, SettingsStr.startDate(), AppRoute.ScheduleSettings))
    add(entry(schedule, SettingsStr.currentWeek(), AppRoute.ScheduleSettings))
    add(entry(schedule, SettingsStr.totalWeeksTitle(), AppRoute.ScheduleSettings))
    add(entry(schedule, TimeCfgStr.sectionCountTitle(), AppRoute.ScheduleSettings))
    add(
        entry(
            schedule, SettingsStr.classTime(), AppRoute.CourseTimeSettings,
            summary = SettingsStr.courseTimeSummary(),
        )
    )
    add(entry(schedule, SettingsStr.holidayAndWorkswap(), AppRoute.HolidaySettings))
    add(
        entry(
            schedule, SettingsStr.smartWeekend(), AppRoute.ScheduleSettings,
            summary = SettingsStr.smartWeekendSummary(),
        )
    )
    add(entry(schedule, SettingsStr.showNonCurrentWeek(), AppRoute.ScheduleSettings))
    add(
        entry(
            schedule, SettingsStr.shiftMode(), AppRoute.ScheduleSettings,
            summary = SettingsStr.shiftModeSummary(),
        )
    )
    add(
        entry(
            schedule, SettingsStr.newSemester(), AppRoute.ScheduleSettings,
            summary = SettingsStr.newSemesterSummary(),
        )
    )

    // ── 课程提醒 ──
    val reminder = SettingsSearchGroup.Reminder
    add(
        entry(
            reminder, SettingsStr.courseReminder(), AppRoute.CourseReminder,
            summary = SettingsStr.courseReminderSummary(),
        )
    )
    add(entry(reminder, ReminderStr.enableReminders(), AppRoute.CourseReminder))
    // 行标题是「课前提醒」；Lead 分钟数的弹窗叫「预提醒设置」，当别名收进 summary
    add(
        entry(
            reminder, ReminderStr.preClassReminder(), AppRoute.CourseReminder,
            summary = ReminderStr.preClassReminderSummary() + " " + ReminderStr.preClassSettings(),
        )
    )
    add(
        entry(
            reminder, ReminderStr.nextDayReminder(), AppRoute.CourseReminder,
            summary = ReminderStr.nextDayReminderSummary() + " " + ReminderStr.reminderTime(),
        )
    )
    add(
        entry(
            reminder, ReminderStr.inClassReminder(), AppRoute.CourseReminder,
            summary = ReminderStr.inClassReminderSummary() + " " + ReminderStr.reminderTiming(),
        )
    )
    add(entry(reminder, ReminderStr.sectionAppearance(), AppRoute.CourseReminder))
    add(
        entry(
            reminder, ReminderStr.autoDnd(), AppRoute.CourseReminder,
            summary = ReminderStr.autoDndSummary(),
        )
    )
    // 「免打扰模式」嵌在「自动免打扰」的展开块里（开关打开才渲染），静态索引判不了状态，宁可不收
    add(entry(reminder, ReminderStr.thumbAbbreviation(), AppRoute.CourseReminder))
    add(entry(reminder, ReminderStr.abbreviationMethod(), AppRoute.CourseReminder))
    add(
        entry(
            reminder, ReminderStr.viewAbbreviationPreview(), AppRoute.CourseReminder,
            summary = ReminderStr.viewAbbreviationPreviewSummary(),
        )
    )
    // 权限卡只在 supportsPermissionChecklist 的宿主渲染（目前仅 Android）；其它平台整张卡不出现
    if (isAndroidPlatform) {
        add(entry(reminder, ReminderStr.exactAlarmPermission(), AppRoute.CourseReminder))
        add(entry(reminder, ReminderStr.batteryOptimization(), AppRoute.CourseReminder))
        add(entry(reminder, ReminderStr.dndPermission(), AppRoute.CourseReminder))
        add(entry(reminder, ReminderStr.autostartPermission(), AppRoute.CourseReminder))
        // 实况通知的系统设置入口 SDK 36 起才有
        if (currentSdkLevel() >= 36) {
            add(entry(reminder, ReminderStr.liveNotificationPermission(), AppRoute.CourseReminder))
        }
    }

    // ── AI 功能 ──
    val ai = SettingsSearchGroup.AiFeatures
    add(entry(ai, SettingsStr.aiFeatures(), AppRoute.AiFeatures))
    add(entry(ai, AiStr.freeQuota(), AppRoute.AiFeatures))
    add(entry(ai, AiStr.providerLabel(), AppRoute.AiFeatures, section = AiStr.byokSection()))
    if (scope.byokCustom) {
        add(entry(ai, AiStr.byokBaseUrl(), AppRoute.AiFeatures, section = AiStr.byokSection()))
    }
    if (scope.byokEnabled) {
        add(entry(ai, AiStr.byokModel(), AppRoute.AiFeatures, section = AiStr.byokSection()))
        add(entry(ai, AiStr.byokApiKey(), AppRoute.AiFeatures, section = AiStr.byokSection()))
        add(entry(ai, AiStr.testConnection(), AppRoute.AiFeatures, section = AiStr.byokSection()))
    }
    add(
        entry(
            ai, AiStr.entryShrink(), AppRoute.CourseReminder,
            summary = AiStr.entryShrinkSummary(), section = AiStr.features(),
        )
    )
    add(
        entry(
            ai, AiStr.entryEduImport(), AppRoute.AiEduUrlEntry,
            summary = AiStr.entryEduImportSummary(), section = AiStr.features(),
        )
    )
    add(
        entry(
            ai, AiStr.entryTextImport(), AppRoute.AiImport,
            summary = AiStr.entryTextImportSummary(), section = AiStr.features(),
        )
    )
    add(
        entry(
            ai, McpStr.entry(), AppRoute.McpService,
            summary = McpStr.entrySummary(),
        )
    )

    // ── 桌面小部件 ──
    if (scope.showWidget) {
        val widget = SettingsSearchGroup.Widget
        add(entry(widget, SettingsStr.homeScreenWidget(), AppRoute.WidgetIntro))
        if (scope.showXiaomiWidgets) {
            add(entry(widget, AboutStr.xiaomiWidgets(), AppRoute.XiaomiWidgets))
            add(entry(widget, MiscStr.materialBest(), AppRoute.XiaomiWidgets, section = AboutStr.xiaomiWidgets()))
        }
        add(entry(widget, SchedStr.customize(), AppRoute.WidgetIntro))
    }

    // ── 应用个性化 ──
    val personalization = SettingsSearchGroup.Personalization
    add(entry(personalization, SettingsStr.appPreferences(), AppRoute.PreferenceSettings))
    if (isAndroidPlatform) {
        add(entry(personalization, PreferenceStr.launcherIcon(), AppRoute.PreferenceSettings))
    }
    add(entry(personalization, PreferenceStr.lightMode(), AppRoute.PreferenceSettings))
    add(entry(personalization, PreferenceStr.darkMode(), AppRoute.PreferenceSettings))
    add(entry(personalization, PreferenceStr.autoDarkMode(), AppRoute.PreferenceSettings))
    add(
        entry(
            personalization, PreferenceStr.monetColor(), AppRoute.PreferenceSettings,
            summary = PreferenceStr.monetColorSummary(),
        )
    )
    add(entry(personalization, PreferenceStr.appMaterialEffect(), AppRoute.PreferenceSettings))
    add(entry(personalization, PreferenceStr.progressiveBlurStyle(), AppRoute.PreferenceSettings))
    if (scope.islandSupported) {
        add(
            entry(
                personalization, PreferenceStr.superIslandGlow(), AppRoute.PreferenceSettings,
                summary = PreferenceStr.superIslandGlowSummary(),
            )
        )
    }
    val appSettingsSection = PreferenceStr.appSettings()
    add(
        entry(
            personalization, PreferenceStr.mainUiStyle(), AppRoute.PreferenceSettings,
            summary = PreferenceStr.mainUiStyleSummary(), section = appSettingsSection,
        )
    )
    add(
        entry(
            personalization, PreferenceStr.defaultHomepage(), AppRoute.PreferenceSettings,
            summary = PreferenceStr.defaultHomepageSummary(), section = appSettingsSection,
        )
    )
    // 预测性返回要 API 34+ 才派发手势进度
    if (PredictiveBackSettings.followSupported) {
        add(
            entry(
                personalization, PreferenceStr.predictiveBack(), AppRoute.PreferenceSettings,
                summary = PreferenceStr.predictiveBackSummary(), section = appSettingsSection,
            )
        )
    }
    add(
        entry(
            personalization, PreferenceStr.hapticFeedback(), AppRoute.PreferenceSettings,
            summary = PreferenceStr.hapticFeedbackSummary(), section = appSettingsSection,
        )
    )
    // 隐藏后台靠 setTaskExcludedFromRecents，只有 Android 渲染
    if (isAndroidPlatform) {
        add(
            entry(
                personalization, PreferenceStr.hideFromRecents(), AppRoute.PreferenceSettings,
                summary = PreferenceStr.hideFromRecentsSummary(), section = appSettingsSection,
            )
        )
    }
    add(
        entry(
            personalization, MascotStr.enabled(), AppRoute.PreferenceSettings,
            summary = MascotStr.enabledSummary(), section = appSettingsSection,
        )
    )
    add(
        entry(
            personalization, PreferenceStr.showWeather(), AppRoute.PreferenceSettings,
            summary = PreferenceStr.showWeatherSummary(), section = appSettingsSection,
        )
    )
    val dataSourceSection = PreferenceStr.dataSources()
    add(
        entry(
            personalization, PreferenceStr.eduRepoSource(), AppRoute.PreferenceSettings,
            summary = PreferenceStr.eduRepoSourceSummary(), section = dataSourceSection,
        )
    )
    add(
        entry(
            personalization, PreferenceStr.weatherDataSource(), AppRoute.PreferenceSettings,
            section = dataSourceSection,
        )
    )
    add(
        entry(
            personalization, PreferenceStr.holidayDataSource(), AppRoute.PreferenceSettings,
            summary = PreferenceStr.holidayDataSourceSummary(), section = dataSourceSection,
        )
    )

    // ── 导入导出 ──
    val importExport = SettingsSearchGroup.ImportExport
    val importMethodsSection = BackupStr.importMethods()
    val shareCodeSection = BackupStr.shareCodeSection()
    val fileSection = BackupStr.fileSection()
    val exportSection = BackupStr.exportSchedule()
    val exportFormatSection = BackupStr.exportFormat()
    add(entry(importExport, SettingsStr.importExport(), AppRoute.ImportExport))
    add(
        entry(
            importExport, BackupStr.aiTextImport(), AppRoute.ImportExport,
            summary = BackupStr.aiTextImportSummary(), section = importMethodsSection,
        )
    )
    add(
        entry(
            importExport, BackupStr.educationalImport(), AppRoute.ImportExport,
            summary = BackupStr.educationalImportSummary(), section = importMethodsSection,
        )
    )
    add(
        entry(
            importExport, BackupStr.shareCodeImport(), AppRoute.ImportExport,
            summary = BackupStr.shareCodeImportSummary(), section = shareCodeSection,
        )
    )
    add(
        entry(
            importExport, BackupStr.wakeUpCodeImport(), AppRoute.ImportExport,
            summary = BackupStr.wakeUpCodeImportSummary(), section = shareCodeSection,
        )
    )
    add(
        entry(
            importExport, BackupStr.starLinkCodeImport(), AppRoute.ImportExport,
            summary = BackupStr.starLinkCodeImportSummary(), section = shareCodeSection,
        )
    )
    add(
        entry(
            importExport, BackupStr.jsonFileImport(), AppRoute.ImportExport,
            summary = BackupStr.jsonFileImportSummary(), section = fileSection,
        )
    )
    add(
        entry(
            importExport, BackupStr.icsFileImport(), AppRoute.ImportExport,
            summary = BackupStr.icsFileImportSummary(), section = fileSection,
        )
    )
    add(
        entry(
            importExport, BackupStr.jsonExport(), AppRoute.ImportExport,
            summary = BackupStr.jsonExportSummary(), section = exportFormatSection,
        )
    )
    add(
        entry(
            importExport, BackupStr.icsExport(), AppRoute.ImportExport,
            summary = BackupStr.icsExportSummary(), section = exportFormatSection,
        )
    )
    add(
        entry(
            importExport, BackupStr.shareCodeExport(), AppRoute.ImportExport,
            summary = BackupStr.shareCodeExportSummary(), section = exportSection,
        )
    )
    // 同步到日历 / 手环 / 手表三条通道由宿主的平台能力决定，只有 Android 宿主全给
    if (isAndroidPlatform) {
        add(
            entry(
                importExport, BackupStr.syncToCalendar(), AppRoute.ImportExport,
                summary = BackupStr.syncToCalendarSummary(), section = exportSection,
            )
        )
        add(
            entry(
                importExport, BackupStr.exportToWearable(), AppRoute.ImportExport,
                summary = BackupStr.exportToWearableSummary(), section = exportSection,
            )
        )
        add(
            entry(
                importExport, BackupStr.exportToWatch(), AppRoute.ImportExport,
                summary = BackupStr.exportToWatchSummary(), section = exportSection,
            )
        )
    }

    // ── 备份与同步 ──
    val backup = SettingsSearchGroup.Backup
    val backupSection = BackupStr.backupSection()
    add(entry(backup, SettingsStr.scheduleBackup(), AppRoute.ScheduleBackup))
    add(
        entry(
            backup, BackupStr.targetSection(), AppRoute.ScheduleBackup,
            section = backupSection,
        )
    )
    // 这两行常显（不适用时只是变灰），不是折叠块，按「本页有什么」收进来
    add(
        entry(
            backup, BackupStr.backupModeLabel(), AppRoute.ScheduleBackup,
            section = backupSection,
        )
    )
    add(
        entry(
            backup, BackupStr.selectSchedule(), AppRoute.ScheduleBackup,
            section = backupSection,
        )
    )
    add(
        entry(
            backup, BackupStr.webDavBackup(), AppRoute.WebDavSettings,
            summary = BackupStr.webDavBackupSummary(), section = backupSection,
        )
    )
    add(
        entry(
            backup, BackupStr.backupFolder(), AppRoute.ScheduleBackup,
            section = BackupStr.otherOperations(),
        )
    )
    add(
        entry(
            backup, BackupStr.restoreFromFile(), AppRoute.ScheduleBackup,
            section = BackupStr.otherOperations(),
        )
    )

    // ── 更新 ──
    // iOS / 鸿蒙宿主不渲染更新入口（走 App Store / 应用商店自更新），整组不进索引
    if (scope.showUpdate) {
        val update = SettingsSearchGroup.Update
        add(entry(update, SettingsStr.updateSettings(), AppRoute.UpdateSettings))
        add(entry(update, AboutStr.checkForUpdates(), AppRoute.UpdateSettings))
        // 「应用商店更新」只在已上架的机型显示：没上架的商店详情页是空的，跳过去等于白跳
        if (scope.appStoreListed) {
            add(entry(update, AboutStr.updateViaStore(), AppRoute.UpdateSettings))
        }
        add(
            entry(
                update, ChromeStr.updatePreferencesTitle(), AppRoute.UpdatePreferences,
            )
        )
        add(
            entry(
                update, AboutStr.updateChannel(), AppRoute.UpdatePreferences,
                section = ChromeStr.updatePreferencesTitle(),
            )
        )
        add(
            entry(
                update, AboutStr.downloadSource(), AppRoute.UpdatePreferences,
                summary = AboutStr.downloadSourceSummary(), section = ChromeStr.updatePreferencesTitle(),
            )
        )
        add(
            entry(
                update, AboutStr.autoCheckUpdates(), AppRoute.UpdatePreferences,
                summary = AboutStr.autoCheckUpdatesSummary(), section = ChromeStr.updatePreferencesTitle(),
            )
        )
        add(
            entry(
                update, AboutStr.updateReminder(), AppRoute.UpdatePreferences,
                summary = AboutStr.updateReminderSummary(), section = ChromeStr.updatePreferencesTitle(),
            )
        )
    }

    // ── 关于应用 ──
    val about = SettingsSearchGroup.About
    add(entry(about, SettingsStr.aboutApp(), AppRoute.About))
    add(entry(about, CommonStr.appLanguage(), AppRoute.About))
    add(entry(about, AboutStr.projectRepo(), AppRoute.About))
    add(entry(about, AboutStr.changelog(), AppRoute.Changelog))
    add(entry(about, AboutStr.license(), AppRoute.License))
    add(entry(about, AboutStr.privacyPolicy(), AppRoute.PrivacyPolicy))
    add(entry(about, AboutStr.specialThanks(), AppRoute.About))

    // ── 捐赠支持 ──
    add(entry(SettingsSearchGroup.Donate, SettingsStr.destAppreciate(), AppRoute.AppreciateAuthor))

    // ── 问题反馈 ──
    val feedback = SettingsSearchGroup.Feedback
    add(entry(feedback, SettingsStr.destCommunication(), AppRoute.Communication))
    add(
        entry(
            feedback, AboutStr.joinGroup(), AppRoute.Communication,
            summary = AboutStr.joinGroupSummary(), section = AboutStr.contactUs(),
        )
    )
    add(
        entry(
            feedback, AboutStr.joinChannel(), AppRoute.Communication,
            summary = AboutStr.joinChannelSummary(), section = AboutStr.contactUs(),
        )
    )
    add(
        entry(
            feedback, AboutStr.feedbackForm(), AppRoute.Feedback,
            summary = AboutStr.feedbackFormSummary(), section = AboutStr.feedbackSuggestions(),
        )
    )
    add(
        entry(
            feedback, AboutStr.feedbackOnGitHub(), AppRoute.Communication,
            section = AboutStr.feedbackSuggestions(),
        )
    )
    add(
        entry(
            feedback, AboutStr.featureProgressTitle(), AppRoute.FeedbackRoadmap,
            section = AboutStr.featureProgress(),
        )
    )
    add(entry(feedback, FeedbackStr.historyTitle(), AppRoute.FeedbackHistory))
}

/**
 * 按本机可见性组装索引：宿主入口开关、商店上架与否、超级岛能力，再叠上 AI 服务商的当前档位。
 *
 * 只在搜索展开时随查询重建（原来就是这么算的），几次偏好读取的代价可以忽略；
 * 好处是用户刚在 AI 页切过服务商，回到设置里搜 `Base URL` 立刻就是对的。
 */
internal fun settingsSearchIndexFor(
    showUpdate: Boolean,
    showWidget: Boolean,
    showXiaomiWidgets: Boolean,
    appStoreListed: Boolean,
    islandSupported: Boolean,
): List<SettingsSearchEntry> {
    val byok = AiByokStore.load()
    return settingsSearchIndex(
        SettingsSearchScope(
            showUpdate = showUpdate,
            showWidget = showWidget,
            showXiaomiWidgets = showXiaomiWidgets,
            appStoreListed = appStoreListed,
            islandSupported = islandSupported,
            byokEnabled = !AiProviders.isFree(byok.provider),
            byokCustom = AiProviders.isCustom(byok.provider),
        )
    )
}

/**
 * 按关键词过滤并分组：标题命中排在 summary 命中之前，分组保持设置首页顺序。
 *
 * [index] 必须由调用方按本机可见性算好（见 [settingsSearchIndexFor]）：默认空索引会把
 * 「这台机器上没有的设置」重新放回结果里，正是这个功能最初被反馈的问题。
 */
internal fun searchSettings(
    query: String,
    index: List<SettingsSearchEntry>,
): List<Pair<SettingsSearchGroup, List<SettingsSearchEntry>>> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    return index
        .filter {
            it.title.contains(q, ignoreCase = true) ||
                it.summary?.contains(q, ignoreCase = true) == true
        }
        // 稳定排序：标题命中在前，组内仍保持索引顺序
        .sortedBy { if (it.title.contains(q, ignoreCase = true)) 0 else 1 }
        .groupBy { it.group }
        .toList()
}

/** 设置页搜索框：与教务导入页同一套 SearchBar + InputField 外观。 */
@Composable
internal fun SettingsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: GlassBackdrop? = null,
    backdropAlpha: Float = 0f,
    shadowAlpha: Float = 0f,
) {
    val isLightTheme = !isAppDarkTheme()
    SearchBar(
        modifier = modifier,
        inputField = {
            InputField(
                query = query,
                onQueryChange = onQueryChange,
                onSearch = { onExpandedChange(false) },
                expanded = expanded,
                onExpandedChange = onExpandedChange,
                label = SettingsStr.searchSettings(),
                backdrop = backdrop,
                backdropAlpha = backdropAlpha,
                shadowAlpha = shadowAlpha,
                isLightTheme = { isLightTheme },
            )
        },
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        actionIcon = NexioIcons.Normal.Close,
        onActionClick = {
            onQueryChange("")
            onExpandedChange(false)
        },
        backdrop = backdrop,
        backdropAlpha = backdropAlpha,
    )
}

/**
 * 搜索结果：按设置首页入口分组，每组一张卡片；组内首行带入口图标，副标题为完整面包屑。
 */
@Composable
internal fun SettingsSearchResults(
    groups: List<Pair<SettingsSearchGroup, List<SettingsSearchEntry>>>,
    query: String,
    topPadding: Dp,
    horizontalPadding: Dp,
    scrollBehavior: SharedScrollBehavior?,
    onEntryClick: (SettingsSearchEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .collapsibleTopInset(scrollBehavior),
        contentPadding = PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            top = topPadding,
            bottom = 60.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (query.isNotBlank() && groups.isEmpty()) {
            item(key = "search_empty") {
                LazyPageEmptyState(NexioIcons.Search, SettingsStr.searchNoResults(), CommonStr.searchHint())
            }
        }
        groups.forEach { (group, entries) ->
            item(key = "search_${group.name}") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        entries.forEachIndexed { i, entry ->
                            SettingsSearchResultRow(
                                entry = entry,
                                query = query,
                                showIcon = i == 0,
                                onClick = { onEntryClick(entry) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSearchResultRow(
    entry: SettingsSearchEntry,
    query: String,
    showIcon: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon) {
            SettingsSearchGroupIcon(group = entry.group)
            Spacer(Modifier.width(16.dp))
        } else {
            // 组内后续行与首行标题左对齐：图标 28dp + 间距 16dp
            Spacer(Modifier.width(44.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = highlightedTitle(entry.title, query),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = NexioTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = entry.breadcrumb,
                fontSize = 13.sp,
                color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 入口分组图标，复用设置首页的那套彩色底板。 */
@Composable
private fun SettingsSearchGroupIcon(group: SettingsSearchGroup) {
    when (group) {
        SettingsSearchGroup.Schedule -> ScheduleSettingsIcon()
        SettingsSearchGroup.Reminder -> CourseReminderIcon()
        SettingsSearchGroup.AiFeatures -> AiFeaturesIcon()
        SettingsSearchGroup.Widget -> HomeScreenWidgetIcon()
        SettingsSearchGroup.Personalization -> PersonalizationIcon()
        SettingsSearchGroup.ImportExport -> ImportExportIcon()
        SettingsSearchGroup.Backup -> BackupSyncIcon()
        SettingsSearchGroup.Update -> UpdateSettingsIcon()
        SettingsSearchGroup.About -> AboutAppIcon()
        SettingsSearchGroup.Donate -> DonateIcon()
        SettingsSearchGroup.Feedback -> CommunicationIcon()
    }
}

/** 标题中命中的关键词用主色高亮（忽略大小写，多处命中都标）。 */
@Composable
private fun highlightedTitle(title: String, query: String): AnnotatedString {
    val q = query.trim()
    val accent = NexioTheme.colorScheme.primary
    return remember(title, q, accent) {
        if (q.isEmpty()) {
            AnnotatedString(title)
        } else {
            buildAnnotatedString {
                var start = 0
                while (true) {
                    val index = title.indexOf(q, startIndex = start, ignoreCase = true)
                    if (index < 0) {
                        append(title.substring(start))
                        break
                    }
                    append(title.substring(start, index))
                    withStyle(SpanStyle(color = accent)) {
                        append(title.substring(index, index + q.length))
                    }
                    start = index + q.length
                }
            }
        }
    }
}
