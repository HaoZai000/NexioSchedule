package com.haooz.chedule.ui.navigation

import com.haooz.chedule.ui.navigation.CalDavImportRoute
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.haooz.chedule.calendar.rememberCalendarSyncAction
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.i18n.AboutStr
import com.haooz.chedule.R
import com.haooz.chedule.i18n.AndroidMiscStr
import com.haooz.chedule.i18n.AndroidWidgetStr
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.BackupStr
import com.haooz.chedule.i18n.SettingsStr
import com.haooz.chedule.reminder.CourseReminderHelper
import com.haooz.chedule.reminder.IslandNotificationHelper
import com.haooz.chedule.ui.activities.MainActivity
import com.haooz.chedule.ui.activities.ScheduleDataManageMode
import com.haooz.chedule.ui.activities.XiaomiWidget
import com.haooz.chedule.ui.activities.XiaomiWidgetsScreen
import com.haooz.chedule.ui.activities.decodeWallpaperSampled
import com.haooz.chedule.ui.screens.AndroidSettingsPane
import com.haooz.chedule.ui.screens.invalidateWeatherCache
import com.haooz.chedule.ui.utils.AndroidBackupFileController
import com.haooz.chedule.ui.utils.AndroidDiagnosticRecorder
import com.haooz.chedule.ui.utils.AndroidReminderController
import com.haooz.chedule.ui.utils.AndroidScheduleFileController
import com.haooz.chedule.ui.utils.AndroidUpdateController
import com.haooz.chedule.ui.utils.FeatureLog
import com.haooz.chedule.ui.utils.ShareCodeApi
import com.haooz.chedule.ui.utils.ShareCodeFetchResult
import com.haooz.chedule.ui.utils.ThirdPartyShareImporter
import com.haooz.chedule.ui.utils.applyThemeAwareSystemBars
import com.haooz.chedule.ui.utils.performScheduleShare
import com.haooz.chedule.ui.web.rememberAndroidWebHost
import com.haooz.chedule.viewmodel.SettingsViewModel
import com.haooz.chedule.wearable.WearableScheduleSync
import com.haooz.chedule.widget.PinResult
import com.haooz.chedule.widget.ThemeWidgetUnlock
import com.haooz.chedule.widget.WidgetTextSizes
import com.haooz.chedule.widget.XiaomiWidgetGlass
import com.haooz.chedule.widget.requestXiaomiWidget
import com.haooz.chedule.wearable.rememberWatchSyncController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 子页路由 → 页面的映射表，是唯一需要知道「哪个路由对应哪个 Screen」的地方。
 *
 * 宿主只负责创建 [AppRouter]、渲染 [AppNavHost]；页面壳多在 `:ui-shared`，这里只剩映射与 Android 能力装配。
 * 两模块共享包名，靠「无同名顶层符号」维持；新增页面时须确认另一侧没有同名文件。
 */
@Composable
fun AppRouteContent(
    router: AppRouter,
    route: AppRoute,
) {
    when (route) {
        // 设置二级页（原主 pager 第三页）
        AppRoute.Settings -> SettingsRoute(
            router = router,
            settingsPane = { args -> AndroidSettingsPane(args) },
        )

        AppRoute.ScheduleSettings -> ScheduleSettingsRoute(router)

        AppRoute.About -> AndroidAboutRoute(router)

        // 纯文档壳路由，直接调跨平台版
        AppRoute.Changelog -> ChangelogRoute(router)
        AppRoute.Weather -> WeatherRoute(router)
        AppRoute.License -> LicenseRoute(router)
        AppRoute.PrivacyPolicy -> PrivacyPolicyRoute(router)
        AppRoute.Communication -> CommunicationRoute(router)
        AppRoute.Feedback -> FeedbackRoute(router)
        AppRoute.FeedbackHistory -> FeedbackHistoryRoute(router)
        AppRoute.FeedbackRoadmap -> FeedbackRoadmapRoute(router)
        AppRoute.AiFeatures -> AiFeaturesRoute(router)

        AppRoute.McpService -> {
            val context = LocalContext.current
            McpServiceRoute(
                router = router,
                onCopyToClipboard = { text ->
                    val clipboard =
                        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText(context.getString(R.string.mcp_notification_channel), text)
                    )
                },
            )
        }
        AppRoute.AppreciateAuthor -> AppreciateAuthorRoute(router)

        // 文档壳路由，Android 注入平台能力。
        // context/activity 在组合期取好再捕获：LocalContext.current 是 @Composable getter，写进非组合 lambda 编不过。
        AppRoute.PreferenceSettings -> {
            val context = LocalContext.current
            val activity = LocalActivity.current
            PreferenceSettingsRoute(
                router = router,
                hasLocationPermission = {
                    ContextCompat.checkSelfPermission(
                        context, Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                },
                launcherIconPicker = { LauncherIconPicker() },
                onInvalidateWeatherCache = { invalidateWeatherCache() },
                onSetTaskExcludedFromRecents = { hidden ->
                    MainActivity.setTaskExcludedFromRecents(context, hidden)
                },
                // 偏好设置页改主题 → 系统栏跟着刷新（原来在 Activity 的 setContent 里）
                onThemeDarkChanged = { activity?.applyThemeAwareSystemBars() },
            )
        }

        AppRoute.UpdateSettings -> {
            val context = LocalContext.current
            UpdateSettingsRoute(
                router = router,
                updateController = remember { AndroidUpdateController(context) },
            )
        }

        AppRoute.UpdatePreferences -> UpdatePreferencesRoute(router = router)

        AppRoute.ScheduleBackup -> {
            val context = LocalContext.current
            BackupCenterRoute(
                router = router,
                backupFileController = remember { AndroidBackupFileController(context) },
                onHolidayDataChanged = { CourseReminderHelper.onHolidayDataChanged(context) },
            )
        }

        AppRoute.AiImport -> {
            val context = LocalContext.current
            AiImportRoute(
                router = router,
                onCopyToClipboard = { text ->
                    val clipboard =
                        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText(AndroidMiscStr.aiImportClipLabel(), text)
                    clipboard.setPrimaryClip(clip)
                },
            )
        }

        // ── 导入导出 / 备份与同步 ──
        // 导入 / 导出同页，顶部胶囊切换
        AppRoute.ImportExport -> AndroidBackupAndMigrationRoute(
            router,
            ScheduleDataManageMode.Import,
            switchable = true,
        )

        // ── 带额外元素的页面（顶栏按钮 / 底部悬浮按钮 / 弹窗）──
        // Android 只注入平台能力。
        AppRoute.XiaomiWidgets -> AndroidXiaomiWidgetsRoute(router)
        AppRoute.WidgetIntro -> {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            // 组件壁纸：相册选图 → 按「小部件实际像素尺寸」降采样解码 → 回填浮层
            var pendingPick by remember { mutableStateOf<((ImageBitmap?) -> Unit)?>(null) }
            var pickTargetW by remember { mutableIntStateOf(0) }
            var pickTargetH by remember { mutableIntStateOf(0) }
            var pickDecoding by remember { mutableStateOf(false) }
            val widgetWallpaperPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri == null) {
                    showToast(AndroidMiscStr.noImageSelected())
                    return@rememberLauncherForActivityResult
                }
                if (pickDecoding) {
                    showToast(AndroidMiscStr.processingWallpaperWait())
                    return@rememberLauncherForActivityResult
                }
                pickDecoding = true
                scope.launch {
                    val bitmap = withContext(Dispatchers.IO) {
                        decodeWallpaperSampled(
                            context = context,
                            uri = uri,
                            screenWPx = pickTargetW.toFloat(),
                            screenHPx = pickTargetH.toFloat(),
                        )
                    }
                    pickDecoding = false
                    if (bitmap == null) {
                        showToast(AndroidMiscStr.wallpaperDecodeFailed(), longDuration = true)
                        pendingPick?.invoke(null)
                    } else {
                        pendingPick?.invoke(bitmap.asImageBitmap())
                    }
                }
            }
            WidgetIntroRoute(
                router = router,
                onOpenXiaomiWidgets = if (WidgetTextSizes.isXiaomiPhone(LocalConfiguration.current)) {
                    { router.navigate(AppRoute.XiaomiWidgets) }
                } else null,
                onRequestWidgetRefresh = {
                    com.haooz.chedule.widget.WidgetUpdateCache.clear()
                    com.haooz.chedule.widget.WidgetUpdateCache.updateInstalledWidgets(context)
                },
                onPickWidgetWallpaper = { widthPx, heightPx, onPicked ->
                    pickTargetW = widthPx
                    pickTargetH = heightPx
                    pendingPick = onPicked
                    widgetWallpaperPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
            )
        }
        AppRoute.CourseReminder -> {
            val context = LocalContext.current
            // 开关值必须跟随 ViewModel，否则 remember 无 key 会把初次求值的结果钉死，
            // 切换开关后按钮文案不会更新；是否支持超级岛是设备静态能力，缓存一次即可
            val settingsViewModel: SettingsViewModel = viewModel()
            val islandNotification by settingsViewModel.islandNotification.collectAsState()
            val islandSupported = remember { IslandNotificationHelper.isIslandSupported(context) }
            val islandEnabled = islandNotification && islandSupported
            CourseReminderRoute(
                router = router,
                reminderController = remember { AndroidReminderController(context) },
                testActionLabel = if (islandEnabled) SettingsStr.testXiaomiSuperIsland() else SettingsStr.testLiveActivity(),
                onSendTestNotification = {
                    FeatureLog.reminderFlow(
                        "test_notification",
                        if (islandEnabled) "island" else "live"
                    )
                    if (islandEnabled) {
                        IslandNotificationHelper.sendTestIslandNotification(context)
                        FeatureLog.reminderFlow("test_island_sent")
                        showToast(AndroidMiscStr.islandTestSent())
                    } else {
                        CourseReminderHelper.sendTestLiveNotification(context)
                        FeatureLog.reminderFlow("test_live_sent")
                        showToast(AndroidMiscStr.liveActivityTestSent())
                    }
                },
            )
        }
        AppRoute.WebDavSettings -> {
            val context = LocalContext.current
            WebDavSettingsRoute(
                router = router,
                backupFileController = remember { AndroidBackupFileController(context) },
                onHolidayDataChanged = { CourseReminderHelper.onHolidayDataChanged(context) },
            )
        }
        AppRoute.HolidaySettings -> {
            val context = LocalContext.current
            // 节假日数据变更是 Android 专有的平台副作用（提醒 / 勿扰 / 小组件），由宿主注入
            HolidaySettingsRoute(
                router = router,
                onHolidayDataChanged = { CourseReminderHelper.onHolidayDataChanged(context) },
            )
        }
        // Android 只注入自由小窗判定
        AppRoute.CourseTimeSettings -> CourseTimeSettingsRoute(
            router = router,
            isInFreeformWindow = isInFreeformWindow(),
        )
        AppRoute.CourseManage -> CourseManageRoute(
            router = router,
            isInFreeformWindow = isInFreeformWindow(),
        )
        AppRoute.EducationalImport -> AndroidEducationalImportRoute(router)
        AppRoute.CalDavImport -> CalDavImportRoute(router)
        AppRoute.WebImport -> AndroidWebImportRoute(router)
        AppRoute.CampusCookieCapture -> AndroidCampusCookieCaptureRoute(router)
        // AI 教务导入：第一步输入网址（内嵌），第二步全屏网页
        AppRoute.AiEduUrlEntry -> AiEduUrlEntryRoute(router)
        // 同一个网页宿主，只是脚本由模型现场写（沙箱接住，课程走本地预览）
        AppRoute.AiEduImport -> AndroidAiEduImportRoute(router)
        AppRoute.AiEduImportHistory -> AiEduImportHistoryRoute(router)
        AppRoute.AiEduPreview -> AiEduPreviewRoute(router)
    }
}

/**
 * 课表导入 / 导出的 **Android 包装**：文件选择器 / 提醒重排 / 口令取回与抓取 /
 * 口令分享出图 / 手环推送。
 */
@Composable
private fun AndroidBackupAndMigrationRoute(
    router: AppRouter,
    mode: ScheduleDataManageMode,
    switchable: Boolean = false,
) {
    val context = LocalContext.current
    val shareScope = rememberCoroutineScope()
    BackupAndMigrationRoute(
        router = router,
        mode = mode,
        switchableModes = if (switchable) {
            listOf(ScheduleDataManageMode.Import, ScheduleDataManageMode.Export)
        } else emptyList(),
        // 导入选文件 / 导出另存为（SAF）
        scheduleFileController = remember { AndroidScheduleFileController(context) },
        // WebDAV 恢复后的提醒重排
        // 分享口令取回（OkHttp + Gson）
        onFetchShareCode = { code ->
            ShareCodeApi.fetchShare(code).map {
                ShareCodeFetchResult(
                    code = it.code,
                    scheduleName = it.scheduleName,
                    scheduleData = it.scheduleData,
                )
            }
        },
        // 第三方口令抓取（无头 WebView + OkHttp + Gson）
        onImportThirdParty = { source, code ->
            ThirdPartyShareImporter.import(context, source, code)
        },
        // 口令分享（上传 + 出图 + 系统分享）
        onShareSchedule = { name, onSharingChanged ->
            performScheduleShare(
                context = context,
                scope = shareScope,
                scheduleName = name,
                onSharingChanged = onSharingChanged,
            )
        },
        // 手环推送：打包（几万字节 JSON）与落盘都在 IO 线程；进度写进 WearableScheduleSync 的
        // 全局状态，由 App 根部的弹窗渲染 —— 导出页关掉了也照样能弹确认框。
        onExportToWearable = { name ->
            withContext(Dispatchers.IO) {
                WearableScheduleSync.exportToWearable(context, name)
            }
            Unit
        },
        // 失败弹窗里的日志复制到系统剪贴板（用户反馈时直接粘出来）
        onCopyToClipboard = { text ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(BackupStr.exportToWearable(), text))
        },
        // 手表蓝牙推送（扫描 + 分片写入）
        watchSyncController = rememberWatchSyncController(),
        // 同步到日历（缺权限时点一下就申请）
        onSyncToCalendar = rememberCalendarSyncAction(),
    )
}

/**
 * 是否处于自由小窗 / 分屏。
 *
 * 原来由每个 Activity 自己的 `onMultiWindowModeChanged` 维护（该回调 API 35 起废弃且无等价替代）。
 * 单宿主之后子页拿不到自己的 Activity 回调，统一读**宿主** [MainActivity] 的 Compose 状态 ——
 * 它由宿主的同一个回调驱动，语义不变。
 */
@Composable
private fun isInFreeformWindow(): Boolean {
    val activity = LocalActivity.current as? MainActivity ?: return false
    return activity.isInFreeformWindow
}

/**
 * 关于页（原来内联在 AboutActivity 的 1200 行，已抽到 `:ui-shared` commonMain 的 `AboutScreen.kt`）。
 *
 * 平台专有的一半留在宿主：版本号 / 应用名 / **裁边后的应用图标**（`packageManager` +
 * AdaptiveIcon 透明边裁剪，Compose 没有跨平台等价物）/ `finishAffinity` / 诊断录制器。
 * 其余（路由跳转、子页面导航）走 `:ui-shared` 的 [com.haooz.chedule.ui.navigation.AboutRoute]。
 */
@Composable
private fun AndroidAboutRoute(router: AppRouter) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val packageInfo = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    }
    AboutRoute(
        router = router,
        appVersion = remember(AppLanguage.resolved) { packageInfo?.versionName ?: AboutStr.unknownVersion() },
        appName = remember(AppLanguage.resolved) {
            packageInfo?.applicationInfo?.labelRes?.let { context.getString(it) }
                ?: context.applicationInfo?.nonLocalizedLabel?.toString()
                ?: AboutStr.appName()
        },
        onExitApp = { activity?.finishAffinity() },
        diagnosticRecorder = remember { AndroidDiagnosticRecorder(context) },
    )
}

/**
 * 教务导入（学校 / 适配器选择，原 `EducationalImportActivity` 并入单 Activity 路由）。
 *
 * 进入路由即 `startUpdateIfNeeded()`（原 `onCreate` 时机）；自由窗口判定经
 * [isInFreeformWindow] 读宿主 MainActivity；系统栏 / configChanges 由 Manifest 覆盖。
 */
@Composable
private fun AndroidEducationalImportRoute(router: AppRouter) {
    EducationalImportRoute(
        router = router,
        isInFreeformWindow = isInFreeformWindow(),
    )
}

/** 校园功能包获取 Cookie：独立一层（右侧推入），复用 WebViewScreen。 */
@Composable
private fun AndroidCampusCookieCaptureRoute(router: AppRouter) {
    CampusCookieCaptureRoute(
        router = router,
        webHostFactory = { config, events -> rememberAndroidWebHost(config, events) },
    )
}

/** 网页导入：教务导入的第二步，独立一层（返回先回学校选择页）。 */
@Composable
private fun AndroidWebImportRoute(router: AppRouter) {
    WebImportRoute(
        router = router,
        webHostFactory = { config, events -> rememberAndroidWebHost(config, events) },
    )
}

/** AI 教务导入：与网页导入同一个宿主实现，区别只在脚本来源。 */
@Composable
private fun AndroidAiEduImportRoute(router: AppRouter) {
    AiEduImportRoute(
        router = router,
        webHostFactory = { config, events -> rememberAndroidWebHost(config, events) },
    )
}

@Composable
private fun AndroidXiaomiWidgetsRoute(router: AppRouter) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var glassUnlocked by remember { mutableStateOf(ThemeWidgetUnlock.isUnlocked(context)) }
    var glassEnabled by remember { mutableStateOf(XiaomiWidgetGlass.enabled(context)) }
    var waitingForPermission by rememberSaveable { mutableStateOf<XiaomiWidget?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // 权限编辑器即使授权也可能返回 RESULT_CANCELED，只重新检查一次。
        val style = waitingForPermission ?: return@rememberLauncherForActivityResult
        waitingForPermission = null
        scope.launch {
            if (requestXiaomiWidget(context, style) != PinResult.Requested) {
                showToast(AndroidWidgetStr.addManually(), longDuration = true)
            }
        }
    }

    suspend fun add(style: XiaomiWidget) {
        when (requestXiaomiWidget(context, style)) {
            PinResult.Requested -> Unit
            PinResult.Unavailable -> showToast(AndroidWidgetStr.addManually(), longDuration = true)
            PinResult.PermissionRequired -> {
                waitingForPermission = style
                showToast(AndroidWidgetStr.allowShortcut(), longDuration = true)
                val editor = Intent("miui.intent.action.APP_PERM_EDITOR")
                    .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                    .putExtra("extra_pkgname", context.packageName)
                val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                for (intent in listOf(editor, details)) {
                    try {
                        permission.launch(intent)
                        return
                    } catch (_: ActivityNotFoundException) {
                        continue
                    } catch (_: SecurityException) {
                        continue
                    }
                }
                waitingForPermission = null
                showToast(AndroidWidgetStr.addManually(), longDuration = true)
            }
        }
    }

    XiaomiWidgetsScreen(
        onBack = { router.popBack() },
        glassUnlocked = glassUnlocked,
        glassEnabled = glassEnabled,
        onGlassEnabledChange = { enabled ->
            XiaomiWidgetGlass.setEnabled(context, enabled)
            glassEnabled = XiaomiWidgetGlass.enabled(context)
        },
        onRequestCode = { resend ->
            ThemeWidgetUnlock.request(context)
            if (resend) showToast(AndroidWidgetStr.checkWidget())
        },
        onCancelCode = { ThemeWidgetUnlock.cancel(context) },
        onUnlock = { code ->
            when (ThemeWidgetUnlock.verify(context, code)) {
                ThemeWidgetUnlock.Result.Unlocked -> {
                    glassUnlocked = true
                    glassEnabled = true
                    showToast(AndroidWidgetStr.glassUnlocked())
                    null
                }
                ThemeWidgetUnlock.Result.Invalid -> AndroidWidgetStr.codeInvalid()
                ThemeWidgetUnlock.Result.NotDisplayed -> AndroidWidgetStr.codeNotDisplayed()
                ThemeWidgetUnlock.Result.Expired -> AndroidWidgetStr.codeExpired()
                ThemeWidgetUnlock.Result.SaveFailed -> AndroidWidgetStr.unlockSaveFailed()
            }
        },
        preview = { style ->
            painterResource(when (style) {
                XiaomiWidget.Wide -> R.drawable.widget_course_preview
                XiaomiWidget.TodayTomorrow -> R.drawable.widget_today_tomorrow_preview
                XiaomiWidget.Compact -> R.drawable.widget_course_reminder_small_preview
                XiaomiWidget.Single -> R.drawable.widget_today_preview
            })
        },
        onAdd = { style -> scope.launch { add(style) } },
    )
}
