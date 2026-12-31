/** 偏好设置页面 - Screen */
package com.haooz.chedule.ui.activities

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.school.ScriptRepository
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.getStringOrNull
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.MascotStr
import com.haooz.chedule.i18n.PreferenceStr
import com.haooz.chedule.i18n.WeatherStr
import com.haooz.nexioui.dropdown.OptionDropdownMenu
import com.haooz.nexioui.cardexpand.CardExpand
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.ui.mascot.MascotPrefs
import com.haooz.chedule.ui.theme.KEY_MONET_COLOR
import com.haooz.chedule.ui.theme.LocalSystemDarkTheme
import com.haooz.chedule.ui.theme.isMonetColorAvailable
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.FeatureLog
import com.haooz.chedule.ui.utils.KEY_TODAY_INFO_CARDS
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.isAndroidPlatform
import com.haooz.chedule.ui.utils.rememberWeatherVisible
import com.haooz.chedule.uishared.resources.Res
import com.haooz.chedule.uishared.resources.theme_preview_light
import com.haooz.chedule.uishared.resources.theme_preview_night
import com.haooz.chedule.viewmodel.settingsViewModel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.switchpreference.SwitchPreference
import com.haooz.softglass.shape.continuousBorder
import com.haooz.softglass.shape.continuousClip
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.scrolledge.scrollEdge

@Composable
fun PreferenceSettingsScreen(
    scrollBehavior: SharedScrollBehavior? = null,
    liquidGlassBackdrop: com.haooz.softglass.backdrop.GlassBackdrop? = null,
    /** 是否已授予定位权限（Android 宿主注入权限检查；桌面/iOS 恒 false） */
    hasLocationPermission: () -> Boolean = { false },
    /** 清空天气缓存（Android 宿主注入；桌面/iOS 空实现） */
    onInvalidateWeatherCache: () -> Unit = {},
    /** 隐藏最近任务卡片（Android 专有能力；宿主注入） */
    onSetTaskExcludedFromRecents: (Boolean) -> Unit = {},
    /** 是否展示「预测性返回动画」（仅 Android 有该能力） */
    showPredictiveBackAnimation: Boolean = true,
    /** 是否展示「隐藏后台」（仅 Android 有该能力） */
    showHideFromRecents: Boolean = true,
    /** 是否展示「莫奈取色」（仅 Android 支持动态取色） */
    showMonetColor: Boolean = true,
    launcherIconPicker: (@Composable () -> Unit)? = null,
) {

    val eduPrefs = remember { AppStorage.store("edu_import_prefs") }
    var repoUrl by remember {
        mutableStateOf(ScriptRepository.getRepoUrl())
    }

    var holidaySource by remember { mutableStateOf(HolidayManager.holidaySource()) }

    val weatherPrefs = remember { AppStorage.store("weather_prefs") }
    // 旧值 "caiyun"/"itboy" 不再有对应实现，Source.from 会回落到融合源
    var weatherSource by remember { mutableStateOf(weatherPrefs.getString("weather_source", "fusion")) }
    // 天气定位摘要：有定位权限显示当前定位，否则回退显示上次定位
    val lastLocationName = weatherPrefs.getStringOrNull("last_location_name")
    val weatherHasPermission = hasLocationPermission()
    val weatherLocationSummary = when {
        weatherHasPermission ->
            if (lastLocationName != null) PreferenceStr.currentLocationS(lastLocationName)
            else PreferenceStr.currentLocationNone()
        lastLocationName != null -> PreferenceStr.lastLocationS(lastLocationName)
        else -> PreferenceStr.weatherNeedsLocation()
    }

    val themePrefs = remember { AppStorage.store("app_theme_prefs") }
    var themeMode by remember { mutableStateOf(themePrefs.getString("theme_mode", "system")) }
    var monetEnabled by remember { mutableStateOf(themePrefs.getBoolean(KEY_MONET_COLOR, false)) }
    // 自动（跟随系统）模式下，用系统当前主题决定高亮哪个色框
    val systemDark = LocalSystemDarkTheme.current ?: isSystemInDarkTheme()
    val effectiveDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    // SettingsViewModel 已去掉 Application（提醒时刻算法抠进 :core 后不再需要 Context），统一走 viewModel() 进 ViewModelStore
    val settingsViewModel = settingsViewModel()
    val defaultHomepage by settingsViewModel.defaultHomepage.collectAsState()
    val mainUiStyle by settingsViewModel.mainUiStyle.collectAsState()
    val islandNotification by settingsViewModel.islandNotification.collectAsState()
    val reminderPrefs = remember { AppStorage.store("course_reminder_prefs") }
    // 默认值必须与 IslandNotificationHelper.DEFAULT_ISLAND_EXPAND_GLOW 保持一致
    var islandExpandGlowEnabled by remember {
        mutableStateOf(reminderPrefs.getBoolean("island_expand_glow_enabled", false))
    }
    val appPrefs = remember { AppStorage.store("app_preferences") }
    var hideBackground by remember {
        mutableStateOf(appPrefs.getBoolean("hide_background", false))
    }
    var hapticFeedbackEnabled by remember {
        mutableStateOf(
            appPrefs.getBoolean(com.haooz.chedule.ui.theme.KEY_HAPTIC_FEEDBACK, true)
        )
    }
    var appMaterialLevel by remember {
        mutableStateOf(
            appPrefs.getString(
                AppMaterialSettings.KEY_APP_MATERIAL,
                AppMaterialSettings.BEST
            )
        )
    }
    // 「渐进模糊样式」：true = 默认样式（AGSL 真渐进），false = COUI 样式。
    // 与材质档同存 app_preferences，切换时同步全局状态。
    var progressiveBlurDefaultStyle by remember {
        mutableStateOf(
            appPrefs.getBoolean(AppMaterialSettings.KEY_TRUE_PROGRESSIVE_BLUR, true)
        )
    }
    val softTierAvailable = AppMaterialSettings.isGlassCapable()
    val materialLocked = !AppMaterialSettings.isMaterialSelectable()
    val effectiveMaterialLevel = when {
        materialLocked -> AppMaterialSettings.NONE
        // 存档档位本机不支持时显示降级后的实际档位（例如存档柔光的 API 31/32 机器）
        AppMaterialSettings.isLevelCapable(appMaterialLevel) -> appMaterialLevel
        else -> AppMaterialSettings.level
    }
    // 启动时同步到全局，后续材质效果直接读 AppMaterialSettings.level；
    // 渐进模糊开关也在这里兜一次（未调 load() 的入口靠它对齐）。
    LaunchedEffect(Unit) {
        AppMaterialSettings.apply(effectiveMaterialLevel)
        AppMaterialSettings.applyProgressiveBlurStyle(progressiveBlurDefaultStyle)
    }

    val isTablet = isTabletWidth()
    val tabletHorizontalPadding = if (isTablet) 20.dp else 16.dp

    Scaffold(
        topBar = {}
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEdge(listState, scrollBehavior)
                    .scrollEndHaptic(
                        hapticFeedbackType = HapticFeedbackType.TextHandleMove
                    )
                    .collapsibleTopInset(scrollBehavior)
                    .then(
                        scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier
                    ),
                contentPadding = PaddingValues(
                    start = tabletHorizontalPadding,
                    end = tabletHorizontalPadding,
                    top = paddingValues.calculateTopPadding() + CollapsibleTopAppBarDefaults.CollapsedHeight +
                        pageTopExtra(isTablet, hasSmallTitle = false),
                    bottom = 60.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ThemeSelectionBox(
                            label = PreferenceStr.lightMode(),
                            drawableRes = Res.drawable.theme_preview_light,
                            selected = !effectiveDark,
                            onClick = onClick@ {
                                // 自动模式下点了与当前系统一致的框，保持自动
                                if (themeMode == "system" && !systemDark) return@onClick
                                themeMode = "light"
                                themePrefs.edit { putString("theme_mode", "light") }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeSelectionBox(
                            label = PreferenceStr.darkMode(),
                            drawableRes = Res.drawable.theme_preview_night,
                            selected = effectiveDark,
                            onClick = onClick@ {
                                // 自动模式下点了与当前系统一致的框，保持自动
                                if (themeMode == "system" && systemDark) return@onClick
                                themeMode = "dark"
                                themePrefs.edit { putString("theme_mode", "dark") }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SwitchPreference(
                                title = PreferenceStr.autoDarkMode(),
                                checked = themeMode == "system",
                                onCheckedChange = { on ->
                                    if (on) {
                                        themeMode = "system"
                                        themePrefs.edit { putString("theme_mode", "system") }
                                    } else {
                                        themeMode = "light"
                                        themePrefs.edit { putString("theme_mode", "light") }
                                    }
                                }
                            )
                            if (showMonetColor) {
                                SwitchPreference(
                                    title = PreferenceStr.monetColor(),
                                    summary = if (isMonetColorAvailable()) {
                                        PreferenceStr.monetColorSummary()
                                    } else {
                                        PreferenceStr.monetColorUnavailable()
                                    },
                                    checked = monetEnabled && isMonetColorAvailable(),
                                    enabled = isMonetColorAvailable(),
                                    onCheckedChange = {
                                        monetEnabled = it
                                        themePrefs.edit { putBoolean(KEY_MONET_COLOR, it) }
                                    }
                                )
                            }
                        }
                    }
                }
                if (launcherIconPicker != null) {
                    item(key = "launcher_icon") { launcherIconPicker() }
                }
                // 材质卡片：档位行在平台锁定时隐藏，渐进模糊样式与岛光开关按各自条件显示
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 平台锁定档位时不给切换入口（鸿蒙：玻璃能力固定）
                            if (AppMaterialSettings.lockedLevel == null) {
                                fun selectAppMaterial(value: String) {
                                    FeatureLog.preference("app_material=$value")
                                    appMaterialLevel = value
                                    AppMaterialSettings.apply(value)
                                    appPrefs.edit {
                                        putString(AppMaterialSettings.KEY_APP_MATERIAL, value)
                                    }
                                }
                                val appMaterialEntry = DropdownEntry(
                                    items = if (materialLocked) {
                                        // 锁定态只留无材质一项，其余档位点不到
                                        listOf(
                                            DropdownItem(
                                                text = AppMaterialSettings.labelOf(AppMaterialSettings.NONE),
                                                selected = true,
                                                onClick = { selectAppMaterial(AppMaterialSettings.NONE) },
                                            )
                                        )
                                    } else {
                                        // 玻璃两档保留二级（缺 AGSL 着色时不出现）；其余两档直接平铺
                                        listOfNotNull(
                                            if (softTierAvailable) DropdownItem(
                                                text = PreferenceStr.glassTexture(),
                                                summary = listOf(
                                                    AppMaterialSettings.BEST,
                                                    AppMaterialSettings.LIQUID,
                                                ).firstOrNull { it == effectiveMaterialLevel }
                                                    ?.let { AppMaterialSettings.labelOf(it) },
                                                children = listOf(
                                                    AppMaterialSettings.BEST,
                                                    AppMaterialSettings.LIQUID,
                                                ).map { value ->
                                                    DropdownItem(
                                                        text = AppMaterialSettings.labelOf(value),
                                                        selected = effectiveMaterialLevel == value,
                                                        onClick = { selectAppMaterial(value) },
                                                    )
                                                },
                                            ) else null,
                                            DropdownItem(
                                                text = AppMaterialSettings.labelOf(
                                                    AppMaterialSettings.BALANCED
                                                ),
                                                selected = effectiveMaterialLevel ==
                                                    AppMaterialSettings.BALANCED,
                                                onClick = {
                                                    selectAppMaterial(AppMaterialSettings.BALANCED)
                                                },
                                            ),
                                            DropdownItem(
                                                text = AppMaterialSettings.labelOf(
                                                    AppMaterialSettings.NONE
                                                ),
                                                selected = effectiveMaterialLevel ==
                                                    AppMaterialSettings.NONE,
                                                onClick = {
                                                    selectAppMaterial(AppMaterialSettings.NONE)
                                                },
                                            ),
                                        )
                                    }
                                )
                                OptionDropdownMenu(
                                    title = PreferenceStr.appMaterialEffect(),
                                    // summary 为空时自动显示当前选中档位；锁定 / 仅磨砂可用时给出原因
                                    summary = when {
                                        materialLocked -> PreferenceStr.materialLockedSummary()
                                        !softTierAvailable -> PreferenceStr.materialFrostedOnlySummary()
                                        else -> null
                                    },
                                    entry = appMaterialEntry,
                                    collapseOnSelection = true,
                                    liquidGlassBackdrop = liquidGlassBackdrop,
                                )
                            }
                            // 与「应用材质效果」同一张卡片：默认样式 / COUI 样式，无材质档（含能力锁定）时禁用
                            // 两种样式只差一个布尔值，日志 / 全局状态 / 落盘一次写清
                            fun selectProgressiveBlurStyle(defaultStyle: Boolean) {
                                FeatureLog.preference(
                                    "progressive_blur_style=" + if (defaultStyle) "default" else "coui"
                                )
                                progressiveBlurDefaultStyle = defaultStyle
                                AppMaterialSettings.applyProgressiveBlurStyle(defaultStyle)
                                appPrefs.edit {
                                    putBoolean(
                                        AppMaterialSettings.KEY_TRUE_PROGRESSIVE_BLUR,
                                        defaultStyle,
                                    )
                                }
                            }
                            val progressiveBlurEntry = DropdownEntry(
                                items = listOf(
                                    DropdownItem(
                                        text = PreferenceStr.progressiveBlurStyleDefault(),
                                        selected = progressiveBlurDefaultStyle,
                                        onClick = { selectProgressiveBlurStyle(true) },
                                    ),
                                    DropdownItem(
                                        text = PreferenceStr.progressiveBlurStyleCoui(),
                                        selected = !progressiveBlurDefaultStyle,
                                        onClick = { selectProgressiveBlurStyle(false) },
                                    ),
                                )
                            )
                            OptionDropdownMenu(
                                title = PreferenceStr.progressiveBlurStyle(),
                                summary = if (effectiveMaterialLevel == AppMaterialSettings.NONE) {
                                    PreferenceStr.progressiveBlurStyleDisabled()
                                } else { null },
                                enabled = effectiveMaterialLevel != AppMaterialSettings.NONE,
                                entry = progressiveBlurEntry,
                                collapseOnSelection = true,
                                liquidGlassBackdrop = liquidGlassBackdrop,
                            )
                            CardExpand(visible = islandNotification) {
                                SwitchPreference(
                                    title = PreferenceStr.superIslandGlow(),
                                    summary = PreferenceStr.superIslandGlowSummary(),
                                    checked = islandExpandGlowEnabled,
                                    onCheckedChange = {
                                        islandExpandGlowEnabled = it
                                        reminderPrefs.edit { putBoolean("island_expand_glow_enabled", it) }
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    SmallTitle(
                        text = PreferenceStr.appSettings(),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val mainUiStyleEntry = DropdownEntry(
                                items = listOf(
                                    DropdownItem(
                                        text = PreferenceStr.mainUiStyleDefault(),
                                        selected = mainUiStyle == "默认",
                                        onClick = {
                                            FeatureLog.preference("main_ui_style=默认")
                                            settingsViewModel.setMainUiStyle("默认")
                                        }
                                    ),
                                    DropdownItem(
                                        text = PreferenceStr.mainUiStyleImmersive(),
                                        selected = mainUiStyle == "沉浸",
                                        onClick = {
                                            FeatureLog.preference("main_ui_style=沉浸")
                                            settingsViewModel.setMainUiStyle("沉浸")
                                        }
                                    ),
                                )
                            )

                            OptionDropdownMenu(
                                title = PreferenceStr.mainUiStyle(),
                                summary = PreferenceStr.mainUiStyleSummary(),
                                entry = mainUiStyleEntry,
                                collapseOnSelection = true,
                                liquidGlassBackdrop = liquidGlassBackdrop,
                            )
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val homepageEntry = DropdownEntry(
                                items = listOf(
                                    DropdownItem(
                                        text = CommonStr.today(),
                                        selected = defaultHomepage == "今日",
                                        onClick = {
                                            FeatureLog.preference("default_homepage=今日")
                                            settingsViewModel.setDefaultHomepage("今日")
                                        }
                                    ),
                                    DropdownItem(
                                        text = PreferenceStr.schedule(),
                                        selected = defaultHomepage == "课程表",
                                        onClick = {
                                            FeatureLog.preference("default_homepage=课程表")
                                            settingsViewModel.setDefaultHomepage("课程表")
                                        }
                                    ),
                                )
                            )

                            OptionDropdownMenu(
                                title = PreferenceStr.defaultHomepage(),
                                summary = PreferenceStr.defaultHomepageSummary(),
                                entry = homepageEntry,
                                collapseOnSelection = true,
                                liquidGlassBackdrop = liquidGlassBackdrop,
                            )
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            var predictiveBackEnabled by remember {
                                mutableStateOf(
                                    appPrefs.getBoolean(
                                        PredictiveBackSettings.KEY_PREDICTIVE_BACK_ANIMATION,
                                        true
                                    )
                                )
                            }
                            if (showPredictiveBackAnimation && PredictiveBackSettings.followSupported) {
                                SwitchPreference(
                                    title = PreferenceStr.predictiveBack(),
                                    summary = PreferenceStr.predictiveBackSummary(),
                                    checked = predictiveBackEnabled,
                                    onCheckedChange = {
                                        predictiveBackEnabled = it
                                        PredictiveBackSettings.enabled = it
                                        appPrefs.edit {
                                            putBoolean(
                                                PredictiveBackSettings.KEY_PREDICTIVE_BACK_ANIMATION,
                                                it
                                            )
                                        }
                                    }
                                )
                            }
                            SwitchPreference(
                                title = PreferenceStr.hapticFeedback(),
                                summary = PreferenceStr.hapticFeedbackSummary(),
                                checked = hapticFeedbackEnabled,
                                onCheckedChange = {
                                    hapticFeedbackEnabled = it
                                    appPrefs.edit {
                                        putBoolean(
                                            com.haooz.chedule.ui.theme.KEY_HAPTIC_FEEDBACK,
                                            it
                                        )
                                    }
                                }
                            )
                            if (showHideFromRecents && isAndroidPlatform) {
                                SwitchPreference(
                                    title = PreferenceStr.hideFromRecents(),
                                    summary = PreferenceStr.hideFromRecentsSummary(),
                                    checked = hideBackground,
                                    onCheckedChange = {
                                        hideBackground = it
                                        appPrefs.edit { putBoolean("hide_background", it) }
                                        onSetTaskExcludedFromRecents(it)
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SwitchPreference(
                                title = MascotStr.enabled(),
                                summary = MascotStr.enabledSummary(),
                                checked = MascotPrefs.enabled,
                                onCheckedChange = MascotPrefs::enable,
                            )
                            val weatherVisible = rememberWeatherVisible()
                            SwitchPreference(
                                title = PreferenceStr.showWeather(),
                                summary = PreferenceStr.showWeatherSummary(),
                                checked = weatherVisible,
                                onCheckedChange = {
                                    appPrefs.edit { putBoolean(KEY_TODAY_INFO_CARDS, it) }
                                }
                            )
                        }
                    }
                }

                item {
                    SmallTitle(
                        text = PreferenceStr.dataSources(),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val repoEntry = DropdownEntry(
                                items = listOf(
                                    DropdownItem(
                                        text = "Gitee",
                                        selected = repoUrl == ScriptRepository.GITEE_REPO_URL,
                                        onClick = {
                                            repoUrl = ScriptRepository.GITEE_REPO_URL
                                            eduPrefs.edit { putString("repo_url", repoUrl) }
                                        }
                                    ),
                                    DropdownItem(
                                        text = "GitHub",
                                        selected = repoUrl == ScriptRepository.GITHUB_REPO_URL,
                                        onClick = {
                                            repoUrl = ScriptRepository.GITHUB_REPO_URL
                                            eduPrefs.edit { putString("repo_url", repoUrl) }
                                        }
                                    ),
                                )
                            )

                            OptionDropdownMenu(
                                title = PreferenceStr.eduRepoSource(),
                                summary = PreferenceStr.eduRepoSourceSummary(),
                                entry = repoEntry,
                                collapseOnSelection = true,
                                liquidGlassBackdrop = liquidGlassBackdrop,
                            )

                            val weatherSourceEntry = DropdownEntry(
                                items = listOf(
                                    "fusion" to WeatherStr.sourceFusion(),
                                    "xiaomi" to WeatherStr.sourceXiaomi(),
                                    "weathercn" to WeatherStr.sourceWeatherCn(),
                                    "openmeteo" to WeatherStr.sourceOpenMeteo(),
                                ).map { [key, label] ->
                                    DropdownItem(
                                        text = label,
                                        selected = weatherSource == key,
                                        onClick = {
                                            weatherSource = key
                                            weatherPrefs.edit { putString("weather_source", key) }
                                            onInvalidateWeatherCache()
                                        }
                                    )
                                }
                            )

                            OptionDropdownMenu(
                                title = PreferenceStr.weatherDataSource(),
                                summary = weatherLocationSummary,
                                entry = weatherSourceEntry,
                                collapseOnSelection = true,
                                liquidGlassBackdrop = liquidGlassBackdrop,
                            )

                            val holidaySourceEntry = DropdownEntry(
                                items = listOf(
                                    DropdownItem(
                                        text = PreferenceStr.stateCouncil(),
                                        selected = holidaySource == HolidayManager.SOURCE_HOLIDAY_CALENDAR,
                                        onClick = {
                                            holidaySource = HolidayManager.SOURCE_HOLIDAY_CALENDAR
                                            HolidayManager.setHolidaySource(holidaySource)
                                        }
                                    ),
                                    DropdownItem(
                                        text = "APIHubs",
                                        selected = holidaySource == HolidayManager.SOURCE_APIHUBS,
                                        onClick = {
                                            holidaySource = HolidayManager.SOURCE_APIHUBS
                                            HolidayManager.setHolidaySource(holidaySource)
                                        }
                                    ),
                                )
                            )

                            OptionDropdownMenu(
                                title = PreferenceStr.holidayDataSource(),
                                summary = PreferenceStr.holidayDataSourceSummary(),
                                entry = holidaySourceEntry,
                                collapseOnSelection = true,
                                liquidGlassBackdrop = liquidGlassBackdrop,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 深浅色选择框：内嵌图片，点击手动切换 */
@Composable
private fun ThemeSelectionBox(
    label: String,
    drawableRes: DrawableResource,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 选中态：沿图片外圈空出 6dp，绘制一圈蓝色描边（G2 超椭圆圆角）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .continuousBorder(
                    width = 3.dp,
                    color = if (selected) NexioTheme.colorScheme.primary else Color.Transparent,
                    cornerRadius = 26.dp
                )
                .padding(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .continuousClip(20.dp)
            ) {
                Image(
                    painter = painterResource(drawableRes),
                    contentDescription = label,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            color = if (selected) NexioTheme.colorScheme.primary
            else NexioTheme.colorScheme.onSurfaceSecondary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}
