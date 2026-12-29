package com.haooz.chedule.ui.activities

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale
import com.haooz.chedule.data.platform.PrivacyConsent
import com.haooz.chedule.data.platform.StatsReporter
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.util.ignoreFailure
import com.haooz.chedule.i18n.AndroidMiscStr
import com.haooz.chedule.i18n.ImportStr
import com.haooz.chedule.i18n.BackupStr
import com.haooz.chedule.reminder.ClassDndHelper
import com.haooz.chedule.reminder.CourseReminderHelper
import com.haooz.chedule.reminder.IslandNotificationHelper
import com.haooz.chedule.ui.activities.main.CourseScheduleApp
import com.haooz.chedule.ui.activities.main.bitmapRecycler
import com.haooz.chedule.ui.activities.today.TodayAssistantCard
import com.haooz.chedule.ui.components.SharedFileIntent
import com.haooz.chedule.ui.components.WearableExportDialog
import com.haooz.chedule.wearable.WearableScheduleSync
import com.haooz.chedule.ui.activities.setting.LocalTabletSettingsPaneRouteContent
import com.haooz.chedule.ui.navigation.AppNavHost
import com.haooz.chedule.ui.navigation.AppRoute
import com.haooz.chedule.ui.navigation.AppRouteContent
import com.haooz.chedule.ui.navigation.LocalAppRouter
import com.haooz.chedule.ui.navigation.MainLayerTransition
import com.haooz.chedule.ui.navigation.rememberAppRouter
import com.haooz.chedule.ui.web.rememberAndroidWebHost
import com.haooz.chedule.ui.navigation.rememberNavTransitionState
import com.haooz.chedule.ui.screens.AndroidSettingsPane
import com.haooz.chedule.ui.screens.FireworksOverlay
import com.haooz.chedule.ui.screens.WeatherBootstrap
import com.haooz.chedule.ui.screens.rememberWeather
import com.haooz.chedule.ui.theme.CourseScheduleTheme
import com.haooz.chedule.ui.utils.AndroidScheduleFileController
import com.haooz.chedule.ui.utils.AndroidUpdateController
import com.haooz.chedule.ui.utils.ApiCompat
import com.haooz.chedule.ui.utils.applyThemeAwareSystemBars
import com.haooz.chedule.ui.utils.performScheduleShare
import com.haooz.chedule.ui.utils.saveScheduleImageToGallery
import com.haooz.chedule.ui.utils.screenHeightDp
import com.haooz.chedule.ui.utils.screenWidthDp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    companion object {
        /** 二级页侧栏点选主 tab */
        const val EXTRA_MAIN_TAB = "extra_main_tab"

        fun setTaskExcludedFromRecents(context: Context, hidden: Boolean) {
            ignoreFailure {
                val manager = context.getSystemService(ActivityManager::class.java)
                val appTask = manager.appTasks.firstOrNull { task ->
                    task.taskInfo?.baseIntent?.component?.packageName == context.packageName
                } ?: manager.appTasks.firstOrNull()
                appTask?.setExcludeFromRecents(hidden)
            }
        }
    }

    var shareIntentUri: Uri? = null
        private set
    var shareIntentAction: String? = null
        private set

    // Compose State 跟踪 intent，变化时触发重组
    var shareIntentVersion by mutableIntStateOf(0)
        private set

    var isInFreeformWindow by mutableStateOf(false)
        private set

    var resumeCount by mutableIntStateOf(0)
        private set

    /**
     * 由 Intent 触发的待跳转路由（提醒设置深链）。
     * 记成状态交 setContent 的 LaunchedEffect 消费，避免在 Activity 层直接 startActivity 绕过单宿主。
     */
    var pendingRoute by mutableStateOf<AppRoute?>(null)
        private set

    // 主界面最近一次同步的系统栏深浅；子页退出后据此恢复
    private var lastStatusDark = false
    private var lastNavDark = false

    /** 日历权限请求的等待方；系统权限框是异步回调，用它把结果接回调用点（同 `rememberCalendarSyncAction`）。 */
    private var pendingCalendarPermission: ((Boolean) -> Unit)? = null

    // 必须在 STARTED 之前注册：属性初始化正好在 onCreate 之前，跟着宿主生命周期活，不受页面重组影响
    private val calendarPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val callback = pendingCalendarPermission
        pendingCalendarPermission = null
        callback?.invoke(grants.values.all { it })
    }

    @RequiresApi(Build.VERSION_CODES.R)
    fun syncSystemBars(statusDark: Boolean, navDark: Boolean) {
        lastStatusDark = statusDark
        lastNavDark = navDark
        val statusFlag = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
        val navFlag = WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        var appearance = 0
        if (!statusDark) appearance = appearance or statusFlag
        if (!navDark) appearance = appearance or navFlag
        window.decorView.post {
            ApiCompat.setSystemBarsAppearance(window, appearance, statusFlag or navFlag)
        }
    }

    fun clearShareIntent() {
        shareIntentUri = null
        shareIntentAction = null
    }

    private fun updateFreeformWindowState() {
        isInFreeformWindow = isInMultiWindowMode
    }

    fun applyHideFromRecents(hidden: Boolean) {
        setTaskExcludedFromRecents(this, hidden)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent?.getIntExtra(EXTRA_MAIN_TAB, -1)?.takeIf { it in 0..2 }?.let {
            com.haooz.chedule.ui.components.TabletNavSideState.pendingMainTab = it
        }
        refreshWidgetsIfLaunchedFromWidget(intent)

        // 仅"退出即隐藏后台"开启时启用，其余交回系统默认返回以保留预测性返回动画。
        backCallback = object : androidx.activity.OnBackPressedCallback(false) {
            override fun handleOnBackPressed() {
                handleBackNavigation()
            }
        }.also { onBackPressedDispatcher.addCallback(this, it) }

        applyHideFromRecents(
            AppStorage.store("app_preferences")
                .getBoolean("hide_background", false)
        )

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        applyThemeAwareSystemBars()
        extractIntentData(intent)
        updateFreeformWindowState()
        handleReminderSettingsIntent(intent)

        // 提醒与超级岛初始化与首帧无关，放到 IO 线程避免抢占主线程。
        val appContext = applicationContext
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            CourseReminderHelper.startReminderService(appContext)
            IslandNotificationHelper.init(appContext)
        }

        // 刷新隐私同意为可观察状态；上报由 setContent 内的 LaunchedEffect 按同意状态触发（首次同意发生在引导里）。
        PrivacyConsent.refresh()

        // 日程保存前要过日历权限；读写与检查在 NexioApplication 装配，这里只补「怎么问系统」
        com.haooz.chedule.data.platform.AgendaCalendarBridge.requestPermission = { callback ->
            pendingCalendarPermission = callback
            calendarPermissionLauncher.launch(
                com.haooz.chedule.calendar.AgendaCalendarSync.missingPermissions(this)
            )
        }


        setContent {
            CourseScheduleTheme {
                // 隐私同意由首启引导接管，这里只观察状态。
                val privacyAgreed by PrivacyConsent.consented.collectAsState()
                // 仅在同意隐私政策后上报设备信息，首次在引导里同意也会触发。
                LaunchedEffect(privacyAgreed) {
                    if (privacyAgreed) {
                        StatsReporter.reportActive()
                        StatsReporter.reportInstallOnce()
                    }
                }
                val router = rememberAppRouter()
                // 主界面常驻底座的首层转场进度；栈恢复成非空时从 1 起步，避免白播进入动画。
                val mainTransition = rememberNavTransitionState(
                    initialValue = if (router.hasOverlay) 1f else 0f,
                )
                // 消费 Intent 带来的待跳转路由（提醒设置深链等）
                LaunchedEffect(pendingRoute) {
                    pendingRoute?.let {
                        router.navigate(it)
                        pendingRoute = null
                    }
                }
                CompositionLocalProvider(
                    LocalAppRouter provides router,
                    com.haooz.chedule.ui.activities.campus.LocalSchoolAppLauncher provides { target ->
                        try {
                            if (android.os.Build.VERSION.SDK_INT >= 33) {
                                packageManager.getLaunchIntentSenderForPackage(target).sendIntent(
                                    this@MainActivity, 0, null, null, null,
                                )
                            } else {
                                val launch = packageManager.getLaunchIntentForPackage(target)
                                    ?: throw android.content.ActivityNotFoundException()
                                startActivity(launch)
                            }
                            true
                        } catch (_: Exception) {
                            false
                        }
                    },
                    // 平板设置右栏用自己的局部 router
                    LocalTabletSettingsPaneRouteContent provides { paneRouter, route ->
                        AppRouteContent(paneRouter, route)
                    },
                ) {
                    // 子页盖住主界面时状态栏改跟应用主题，退出后恢复主界面深浅
                    var systemBarsFirstPass by remember { mutableStateOf(true) }
                    LaunchedEffect(router.hasVisibleOverlay) {
                        if (systemBarsFirstPass) {
                            systemBarsFirstPass = false
                            return@LaunchedEffect
                        }
                        if (router.hasVisibleOverlay) applyThemeAwareSystemBars()
                        else syncSystemBars(lastStatusDark, lastNavDark)
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        // 天气提前加载，课表页顶栏也要显示。
                        WeatherBootstrap()

                        // ── 主界面常驻底座 ──
                        MainLayerTransition(mainTransition) {
                            AndroidCourseScheduleApp(privacyConsented = privacyAgreed)
                        }

                        // ── 子页叠加层 ──
                        AppNavHost(router, mainTransition = mainTransition) { _, route ->
                            AppRouteContent(router, route)
                        }

                        // ── 全局「导出手环」弹窗 ──
                        // 挂在根部而不是导出页：手环常常是在用户逛别的界面时才连上，
                        // 弹窗跟着页面走就永远弹不出来，用户只能回去再点一次导出。
                        val exportProgress by WearableScheduleSync.exportProgress.collectAsState()
                        val exportScheduleName by WearableScheduleSync.exportScheduleName.collectAsState()
                        WearableExportDialog(
                            progress = exportProgress,
                            scheduleName = exportScheduleName,
                            onCopyLog = { text ->
                                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText(BackupStr.exportToWearable(), text))
                            },
                            onConfirmSend = { WearableScheduleSync.confirmPendingPush() },
                            onCancelSend = { WearableScheduleSync.cancelPendingPush() },
                            onDismiss = { WearableScheduleSync.dismissExportUi() },
                        )
                    }
                }
            }
        }
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        isInFreeformWindow = isInMultiWindowMode
    }

    override fun onResume() {
        super.onResume()
        resumeCount++
        // 回到前台对账一次：Android 17+ 在后台可能把铃声写入静默吞掉，
        // 那时会话还留着（快照没清），回到前台补一次比等下一节课更早发现
        val app = applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            if (ClassDndHelper.isDndAppliedByApp()) ClassDndHelper.applyCurrentState(app)
        }
        // 仅"退出即隐藏后台"开启时启用自定义回调，其余交回系统默认返回以保留预测性返回动画。
        syncBackCallback()
    }

    // 仅"退出即隐藏后台"开启时启用自定义返回回调（moveTaskToBack）。
    private fun syncBackCallback() {
        val hideBackground = AppStorage.store("app_preferences")
            .getBoolean("hide_background", false)
        backCallback?.isEnabled = hideBackground
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        refreshWidgetsIfLaunchedFromWidget(intent)
        extractIntentData(intent)
        handleReminderSettingsIntent(intent)
        intent.getIntExtra(EXTRA_MAIN_TAB, -1).takeIf { it in 0..2 }?.let {
            com.haooz.chedule.ui.components.TabletNavSideState.pendingMainTab = it
        }
        shareIntentVersion++
    }

    /** 小部件任意位置点击 = 打开应用 + 刷新全部小部件 */
    private fun refreshWidgetsIfLaunchedFromWidget(intent: Intent?) {
        if (!com.haooz.chedule.widget.WidgetClickHelper.consumeLaunchFlag(intent)) return
        com.haooz.chedule.widget.WidgetUpdateCache.updateInstalledWidgets(this)
    }

    private fun handleBackNavigation() {
        // 回调仅在"退出即隐藏后台"开启时启用，这里直接隐藏后台。
        applyHideFromRecents(true)
        moveTaskToBack(true)
    }

    private var backCallback: androidx.activity.OnBackPressedCallback? = null

    private fun handleReminderSettingsIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(
                CourseReminderHelper.EXTRA_OPEN_REMINDER_SETTINGS,
                false
            ) == true
        ) {
            intent.removeExtra(CourseReminderHelper.EXTRA_OPEN_REMINDER_SETTINGS)
            // 提醒设置改走路由，记成待跳转由 LaunchedEffect 消费（onCreate 时 Compose 未起）。
            pendingRoute = AppRoute.CourseReminder
        }
    }

    @SuppressLint("NewApi")
    private fun extractIntentData(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_VIEW -> {
                shareIntentUri = intent.data
                shareIntentAction = Intent.ACTION_VIEW
            }

            Intent.ACTION_SEND -> {
                shareIntentUri = intent.getParcelableExtra(
                    Intent.EXTRA_STREAM,
                    Uri::class.java
                )
                shareIntentAction = Intent.ACTION_SEND
            }
        }
    }
}

/**
 * 按屏幕宽高降采样解码相册图，cover 口径（只缩不扩）与保存侧一致。
 * 原图可达 50MP+，全尺寸解码易 OOM；URI 一次读取不稳时回退缓存文件解码。
 */
internal fun decodeWallpaperSampled(
    context: Context,
    uri: Uri,
    screenWPx: Float,
    screenHPx: Float,
): android.graphics.Bitmap? {
    val targetW = screenWPx.toInt().coerceAtLeast(1)
    val targetH = screenHPx.toInt().coerceAtLeast(1)

    fun sampleSizeFromBounds(outW: Int, outH: Int): Int {
        var sample = 1
        while ((outW / 2 / sample) >= targetW && (outH / 2 / sample) >= targetH) {
            sample *= 2
        }
        return sample
    }

    fun downscaleIfNeeded(decoded: android.graphics.Bitmap?): android.graphics.Bitmap? {
        decoded ?: return null
        if (decoded.width <= 0 || decoded.height <= 0) return null
        // 按 max 倍率缩（cover）保证仍覆盖屏幕；用 min（fit）会把横图缩得比保存侧更小、显示更糊。
        val cover = maxOf(
            targetW / decoded.width.toFloat(),
            targetH / decoded.height.toFloat(),
        )
        if (cover >= 1f) return decoded
        val scaled = decoded.scale(
            (decoded.width * cover).toInt().coerceAtLeast(1),
            (decoded.height * cover).toInt().coerceAtLeast(1),
            true,
        )
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    // 1) 直接 URI 解码
    try {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            android.graphics.BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            val sampleOpts = android.graphics.BitmapFactory.Options().apply {
                inSampleSize = sampleSizeFromBounds(bounds.outWidth, bounds.outHeight)
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream, null, sampleOpts)
            }
            downscaleIfNeeded(decoded)?.let { return it }
        }
    } catch (_: Exception) { }

    // 2) ImageDecoder（HEIC/部分云图更稳，API 28+）
    if (Build.VERSION.SDK_INT >= 28) {
        try {
            val decoded = android.graphics.ImageDecoder.decodeBitmap(
                android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
            ) { decoder, _, _ ->
                decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
            }
            downscaleIfNeeded(decoded)?.let { return it }
        } catch (_: Exception) { }
    }

    // 3) 复制到缓存再解码：规避 content URI 只能读一次 / 权限瞬时失效
    val cacheFile = java.io.File(context.cacheDir, "wallpaper_pick_${System.currentTimeMillis()}.img")
    try {
        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
            cacheFile.outputStream().use { output -> input.copyTo(output) }
            true
        } == true
        if (copied && cacheFile.exists() && cacheFile.length() > 0) {
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(cacheFile.absolutePath, bounds)
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                val sampleOpts = android.graphics.BitmapFactory.Options().apply {
                    inSampleSize = sampleSizeFromBounds(bounds.outWidth, bounds.outHeight)
                }
                val decoded = android.graphics.BitmapFactory.decodeFile(cacheFile.absolutePath, sampleOpts)
                downscaleIfNeeded(decoded)?.let { return it }
            }
        }
    } catch (_: Exception) { } finally {
        // 成功/失败都删，避免 cacheDir 残留 wallpaper_pick_*.img
        ignoreFailure { cacheFile.delete() }
    }
    return null
}


// ── Android 装配层 ──────────────────────────────────────────────────────────
// 系统栏、选壁纸、分享、文件读取、提醒重排、今日卡、更新、位图回收在此注入；共享层只认回调。

/**
 * 共享层快照回收回调落到 Android Bitmap.recycle()；isRecycled 检查在此做，共享层只决定该不该回收。
 */
private val SharedBitmapRecycler: (ImageBitmap) -> Unit = { image ->
    ignoreFailure {
        val bmp = image.asAndroidBitmap()
        if (!bmp.isRecycled) bmp.recycle()
    }
}

@RequiresApi(Build.VERSION_CODES.R)
@Composable
fun AndroidCourseScheduleApp(privacyConsented: Boolean) {
    val context = LocalContext.current
    val activity = LocalActivity.current as? MainActivity
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenW = with(density) { screenWidthDp().dp.toPx() }
    val screenH = with(density) { screenHeightDp().dp.toPx() }

    // 共享层快照回收 → Android Bitmap.recycle（iOS/桌面不注入，交给 GC）
    SideEffect { bitmapRecycler = SharedBitmapRecycler }

    // ── 相册选壁纸：系统选图器 + 三级降采样解码，结果回填共享层状态 ──
    var wallpaperDecodeJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var pendingWallpaperPicked by remember { mutableStateOf<((ImageBitmap?) -> Unit)?>(null) }
    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) {
            showToast(AndroidMiscStr.noImageSelected())
            return@rememberLauncherForActivityResult
        }
        if (wallpaperDecodeJob?.isActive == true) {
            showToast(AndroidMiscStr.processingWallpaperWait())
            return@rememberLauncherForActivityResult
        }
        showToast(AndroidMiscStr.processingWallpaper())
        wallpaperDecodeJob = coroutineScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                decodeWallpaperSampled(context, uri, screenW, screenH)
            }
            if (bitmap == null) {
                showToast(AndroidMiscStr.wallpaperDecodeFailed(), longDuration = true)
                return@launch
            }
            pendingWallpaperPicked?.invoke(bitmap.asImageBitmap())
        }
    }

    CourseScheduleApp(
        privacyConsented = privacyConsented,
        resumeCount = activity?.resumeCount ?: 0,
        isInFreeformWindow = activity?.isInFreeformWindow ?: false,
        onSystemBarsChanged = { statusDark, navDark ->
            activity?.syncSystemBars(statusDark, navDark)
        },
        onHolidayDataChanged = { CourseReminderHelper.onHolidayDataChanged(context) },
        webHostFactory = { config, events -> rememberAndroidWebHost(config, events) },
        scheduleFileController = remember { AndroidScheduleFileController(context) },
        onPickWallpaperImage = { onPicked ->
            pendingWallpaperPicked = onPicked
            wallpaperPickerLauncher.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        },
        onShareSchedule = { name, changed ->
            performScheduleShare(
                context = context,
                scope = coroutineScope,
                scheduleName = name,
                onSharingChanged = changed,
            )
        },
        onSaveScheduleImage = { image ->
            val source = image.asAndroidBitmap()
            // GraphicsLayer 出图可能是 HARDWARE 配置，PNG 压缩前转成 ARGB_8888
            val bitmap = if (source.config == android.graphics.Bitmap.Config.HARDWARE) {
                source.copy(android.graphics.Bitmap.Config.ARGB_8888, false)
            } else {
                source
            }
            if (saveScheduleImageToGallery(context, bitmap)) {
                showToast(AndroidMiscStr.scheduleImageSaved())
            } else {
                showToast(AndroidMiscStr.saveImageFailed())
            }
            // 只在额外拷贝了就回收；source 归共享层
            if (bitmap !== source && !bitmap.isRecycled) bitmap.recycle()
        },
        onReadSharedFileText = { uriString ->
            try {
                activity?.contentResolver
                    ?.openInputStream(Uri.parse(uriString))
                    ?.bufferedReader()?.use { it.readText() }
            } catch (e: Exception) {
                showToast(ImportStr.importFailedReason(e.message))
                null
            }
        },
        sharedFileIntent = activity?.let { act ->
            act.shareIntentUri?.let { uri ->
                SharedFileIntent(uri.toString(), act.shareIntentVersion)
            }
        },
        onShareIntentConsumed = { activity?.clearShareIntent() },
        settingsPane = { args ->
            AndroidSettingsPane(args)
        },
        todayAssistantCard = { d ->
            // 天气/定位由宿主算好传给共享卡片，缓存与详情页共用。
            val (weather, hasLocationPermission, requestLocation) = rememberWeather()
            val router = LocalAppRouter.current
            TodayAssistantCard(
                weather = weather,
                hasLocationPermission = hasLocationPermission,
                onRequestLocation = requestLocation,
                courses = d.courses,
                sectionTimes = d.sectionTimes,
                showClassroom = d.showClassroom,
                showTeacher = d.showTeacher,
                surfaceOpacity = d.surfaceOpacity,
                glassBackdrop = d.glassBackdrop,
                glassStyle = d.glassStyle,
                // 下课烟花仍留在 Android（依赖 LocalContext / System.nanoTime）
                fireworksOverlay = { trigger, modifier ->
                    FireworksOverlay(trigger = trigger, modifier = modifier)
                },
                onOpenWeather = { router.navigate(AppRoute.Weather) },
            )
        },
        updateController = remember { AndroidUpdateController(context) },
    )
}
