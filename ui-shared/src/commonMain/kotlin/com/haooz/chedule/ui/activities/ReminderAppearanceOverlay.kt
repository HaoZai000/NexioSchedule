package com.haooz.chedule.ui.activities

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.ai.AiClient
import com.haooz.chedule.data.ai.AiResult
import com.haooz.chedule.data.model.ClassroomLabel
import com.haooz.chedule.data.model.ClassroomLabelRule
import com.haooz.chedule.data.platform.HttpTimeouts
import com.haooz.chedule.data.platform.createHttpService
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.ReminderStr
import com.haooz.chedule.ui.basic.AiSparkleIcon
import com.haooz.nexioui.dropdown.OptionDropdownMenu
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.ui.components.overlayCardColor
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.ScreenCornerRadiiPx
import com.haooz.nexioui.motion.TransitionLayerSnapshot
import com.haooz.nexioui.motion.MORPH_BACKGROUND_DIM_LIGHT_CARD
import com.haooz.nexioui.motion.morphDimAlpha
import com.haooz.nexioui.motion.MorphExitFreeze
import com.haooz.nexioui.motion.morphSnapshotBackground
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatIconButton
import com.haooz.nexioui.blurbottomsheet.sheetRimHighlight
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.cardexpand.CardExpand
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.basic.ArrowRight
import com.haooz.nexioui.icon.extended.Close
import com.haooz.nexioui.motion.morphClip
import com.haooz.nexioui.motion.morphPage
import com.haooz.nexioui.motion.rememberMorphTransition
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.progressindicator.CircularProgressIndicator
import com.haooz.nexioui.progressindicator.ProgressIndicatorDefaults
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.surface.Surface
import com.haooz.nexioui.nativetextfield.NativeTextField
import com.haooz.nexioui.cardexpand.cardContentSize
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.LayerBackdrop
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlinx.coroutines.launch

const val REMINDER_STYLE_PLAIN = CourseRepository.STYLE_PLAIN
const val REMINDER_STYLE_LIVE = CourseRepository.STYLE_LIVE
const val REMINDER_STYLE_ISLAND = CourseRepository.STYLE_ISLAND

private const val KEY_LIVE_RIGHT = "live_right_mode"
private const val KEY_ISLAND_LEFT = "island_left_mode"
private const val KEY_ISLAND_RIGHT = "island_right_mode"
private const val KEY_ISLAND_AOD = "island_aod_mode"
private const val KEY_ISLAND_IN_CLASS_RIGHT = "island_in_class_right_mode"

/** AI 精简请求超时，比服务端上限略宽。 */
private val AI_TIMEOUTS = HttpTimeouts(connectSeconds = 10, readSeconds = 40, callSeconds = 40)

private val PreviewShape = ContinuousRoundedRectangle(16.dp)

private data class PreviewItem(val raw: String, val shown: String, val auto: String)

/** 面板静止圆角。 */
private const val PANEL_CORNER_DP = 34f

/** 入口行圆角，形变起点。 */
private const val ENTRY_CORNER_DP = 20f

/** 通知外观只是个小面板，形变按全屏基准提速，背景缩放/模糊时长在路由侧同步换算。 */
const val REMINDER_APPEARANCE_MORPH_SPEED = 1.12f

/** 「通知外观」浮层的宿主状态：页面写入入口与能力信息，浮层从中读取。 */
@Stable
class ReminderAppearanceHost {

    var style by mutableIntStateOf(CourseRepository().getNotificationStyle())

    var origin by mutableStateOf<Rect?>(null)

    var entrySnapshot by mutableStateOf<TransitionLayerSnapshot?>(null)

    var attached by mutableStateOf(false)
        private set

    var mounted by mutableStateOf(false)
        private set

    var panelSettled by mutableStateOf(false)
        private set

    var canStart by mutableStateOf(false)
        private set

    var expandedMenus by mutableIntStateOf(0)
        private set

    fun onMenuExpanded(expanded: Boolean) {
        expandedMenus = (expandedMenus + if (expanded) 1 else -1).coerceAtLeast(0)
    }

    var session by mutableIntStateOf(0)
        private set

    var isHyperIsland by mutableStateOf(false)
    var hasContainer by mutableStateOf(false)
    var supportsLiveActivity by mutableStateOf(false)
    var canPostPromoted by mutableStateOf(false)
    var shizukuRunning by mutableStateOf(false)
    var shizukuAuthorized by mutableStateOf(false)

    var onStyleChange: (Int) -> Unit = {}
    var onRequestShizuku: () -> Unit = {}

    var onPrefsChanged: () -> Unit = {}

    fun open() {
        session += 1
        attached = true
        mounted = true
        panelSettled = false
        canStart = false
    }

    fun close() {
        mounted = false
    }

    /** 收起途中被源卡点击反向续开：让宿主重新处于展开态，之后仍可正常关闭。 */
    fun reopen() {
        mounted = true
    }

    fun markSettled() {
        if (!panelSettled) panelSettled = true
    }

    fun start() {
        canStart = true
    }

    fun finish() {
        mounted = false
        attached = false
        panelSettled = false
        canStart = false
    }
}

/**
 * 浮层本体：压暗层 + 从入口行形变展开的面板。
 *
 * 坐标使用窗口像素，分栏 / 分屏下不受外层偏移影响。
 */
@Composable
fun ReminderAppearanceLayer(
    host: ReminderAppearanceHost,
    glassBackdrop: LayerBackdrop? = null,
    /** 背景缩放/模糊由 morph 统一驱动，这里只做转接（模糊传像素目标值）。 */
    backgroundScale: Animatable<Float, AnimationVector1D>? = null,
    backgroundBlur: Animatable<Float, AnimationVector1D>? = null,
    backgroundDim: Animatable<Float, AnimationVector1D>? = null,
    backgroundBlurTarget: Float = 0f,
    onClosed: () -> Unit = {},
) {
    var panelSize by remember(host.session) { mutableStateOf(IntSize.Zero) }
    var containerBounds by remember { mutableStateOf(Rect.Zero) }
    // 面板在容器中居中；尺寸变化时按容器中心重算窗口矩形，保证收起定位准确。
    val panelBounds = if (containerBounds.width > 0f && panelSize != IntSize.Zero) {
        val cx = containerBounds.center.x
        val cy = containerBounds.center.y
        val hw = panelSize.width / 2f
        val hh = panelSize.height / 2f
        Rect(cx - hw, cy - hh, cx + hw, cy + hh)
    } else {
        Rect.Zero
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { containerBounds = it.boundsInWindow() },
    ) {
        // 面板宽度与列表内容对齐：手机 16dp，平板 20dp。
        val pageHorizontal = if (isTabletWidth()) 20.dp else 16.dp
        val panelWidth = maxWidth - pageHorizontal * 2
        val panelMaxHeight = (maxHeight - 96.dp).coerceAtLeast(220.dp)
        val panelModifier = Modifier
            .width(panelWidth)
            .heightIn(max = panelMaxHeight)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val measured = panelSize != IntSize.Zero && panelBounds.width > 0f
            if (!measured) {
                // 先量一帧，在动画开始前确定面板尺寸与窗口矩形。
                Box(
                    modifier = panelModifier
                        .onSizeChanged { panelSize = it },
                ) {
                    ReminderAppearancePanel(
                        host = host,
                        glassBackdrop = glassBackdrop,
                        modifier = Modifier.graphicsLayer { alpha = 0f },
                        onClose = { host.close() },
                    )
                }
            } else {
                key(host.session) {
                    MorphingPanel(
                        host = host,
                        panelModifier = panelModifier,
                        panelSize = panelSize,
                        panelBounds = panelBounds,
                        onPanelSizeChanged = { panelSize = it },
                        glassBackdrop = glassBackdrop,
                        backgroundScale = backgroundScale,
                        backgroundBlur = backgroundBlur,
                        backgroundDim = backgroundDim,
                        backgroundBlurTarget = backgroundBlurTarget,
                        onClosed = onClosed,
                    )
                }
            }
        }
    }
}

/** 形变中的面板：缩放、位移与裁切交给 morph 库，这里只把几何参数接上。 */
@Composable
private fun MorphingPanel(
    host: ReminderAppearanceHost,
    panelModifier: Modifier,
    panelSize: IntSize,
    panelBounds: Rect,
    onPanelSizeChanged: (IntSize) -> Unit,
    glassBackdrop: LayerBackdrop?,
    backgroundScale: Animatable<Float, AnimationVector1D>?,
    backgroundBlur: Animatable<Float, AnimationVector1D>?,
    backgroundDim: Animatable<Float, AnimationVector1D>?,
    backgroundBlurTarget: Float,
    onClosed: () -> Unit,
) {
    val density = LocalDensity.current
    var started by remember { mutableStateOf(false) }

    // 容器圆角取面板圆角而非屏幕物理圆角；形变中由 morph 进度把 20dp 插值到 34dp。
    val panelCorner = remember(density) {
        ScreenCornerRadiiPx.uniform(with(density) { PANEL_CORNER_DP.dp.toPx() })
    }

    fun entryCardInPanel(): Rect {
        val row = host.origin ?: return Rect.Zero
        if (row.width <= 0f || row.height <= 0f) return Rect.Zero
        val w = row.width.coerceAtMost(panelSize.width.toFloat())
        val h = row.height.coerceAtMost(panelSize.height.toFloat())
        val cx = row.center.x - panelBounds.left
        val cy = row.center.y - panelBounds.top
        return Rect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
    }

    // 入口行矩形换算到面板左上角；行比面板宽时按面板宽夹住，避免起始缩放大于 1。
    // 展开放行那一帧定下初始几何，之后滚动中的位置变化交给 sourceBounds，避免每帧滚动重组整层。
    val card = remember(started) { entryCardInPanel() }
    val liveCardBounds = { entryCardInPanel().takeIf { !it.isEmpty } ?: card }

    val morph = rememberMorphTransition(
        cardLeft = card.left,
        cardTop = card.top,
        cardWidth = card.width,
        cardHeight = card.height,
        screenWidth = panelSize.width.toFloat(),
        screenHeight = panelSize.height.toFloat(),
        screenCornerRadius = panelCorner,
        startCornerRadiusDp = ENTRY_CORNER_DP,
        onBackStart = {},
        onBack = {
            host.finish()
            onClosed()
        },
        onReopen = { host.reopen() },
        autoStart = started,
        predictiveBackEnabled = { PredictiveBackSettings.enabled },
        speed = REMINDER_APPEARANCE_MORPH_SPEED,
        sourceIds = setOf(REMINDER_ENTRY_SOURCE_ID),
        sourceBounds = liveCardBounds,
    )

    val dimDark = isAppDarkTheme()
    // 背景模糊/缩放由 morph 统一驱动（含续开、打断），这里只做转接。
    if (backgroundScale != null && backgroundBlur != null) {
        LaunchedEffect(backgroundScale, backgroundBlur, morph.state) {
            snapshotFlow {
                Triple(morph.backgroundScale.value, morph.backgroundBlur.value, morph.state.value.bgAlpha)
            }.collect { (scale, blur, bgAlpha) ->
                backgroundScale.snapTo(scale)
                backgroundBlur.snapTo(blur * backgroundBlurTarget)
                backgroundDim?.snapTo(
                    bgAlpha.morphDimAlpha(dimDark, MORPH_BACKGROUND_DIM_LIGHT_CARD)
                )
            }
        }
    }

    // 先停在入口行大小，等面板布局就位后再放行展开；源行由 morph 按 sourceIds 在形变期间隐藏。
    LaunchedEffect(Unit) {
        host.markSettled()
    }
    LaunchedEffect(host.canStart) {
        if (!host.canStart) return@LaunchedEffect
        withFrameNanos { }
        started = true
    }
    LaunchedEffect(host.mounted) {
        if (!host.mounted) morph.close()
    }

    // 面板底色与 bottomsheet 一致：莫奈取 surfaceContainer，否则沿用硬编码。
    val panelColor = if (NexioTheme.isDynamicColor) NexioTheme.colorScheme.surfaceContainer
    else if (isAppDarkTheme()) Color(0xFF1E1E1E) else Color(0xFFF2F2F2)
    Box(
        modifier = Modifier
            .fillMaxSize()
            // 只有完全展开后才接管面板外点击；展开/收起动画期间移出命中测试，触摸落到下层实时页面
            .graphicsLayer {
                val frame = morph.state.value
                val settled = !morph.animating.value && frame.progress >= 1f && frame.scale >= 0.999f
                if (!settled) translationX = -1_000_000f
            }
            .pointerInput(Unit) { detectTapGestures { host.close() } },
    )

    Box(
        modifier = panelModifier
            .onSizeChanged { onPanelSizeChanged(it) }
            .morphPage(morph)
            // 圆角随形变进度插值，除以 scale 抵消外层缩放，保证起手帧为源卡圆角。
            .graphicsLayer {
                val s = morph.state.value
                val t = (s.progress / 0.7f).coerceIn(0f, 1f)
                val radius = (ENTRY_CORNER_DP + (PANEL_CORNER_DP - ENTRY_CORNER_DP) * t) /
                    s.scale.coerceAtLeast(0.05f)
                shape = ContinuousRoundedRectangle(radius.dp)
                clip = true
            }
            .morphSnapshotBackground(
                morph, host.entrySnapshot, panelColor, ContinuousRoundedRectangle(ENTRY_CORNER_DP.dp),
            )
            // 与 bottomsheet 同一道高光描边：圆角逐帧跟随形变，底部略提亮。
            .sheetRimHighlight(
                isDark = isAppDarkTheme(),
                cornerRadius = PANEL_CORNER_DP.dp,
                animatedRadiusPx = {
                    val s = morph.state.value
                    val t = (s.progress / 0.7f).coerceIn(0f, 1f)
                    with(density) {
                        ((ENTRY_CORNER_DP + (PANEL_CORNER_DP - ENTRY_CORNER_DP) * t) /
                            s.scale.coerceAtLeast(0.05f)).dp.toPx()
                    }
                },
                // 跟随形变淡出，避免收起最后一帧仍有描边。
                alpha = { morph.state.value.progress },
            ),
    ) {
        // 高度变化走卡片标准弹簧，外层背景/裁切每帧跟随实际高度。
        Box(modifier = Modifier.graphicsLayer { alpha = morph.state.value.contentAlpha }) {
            // 退出动画期间面板内容冻结为静态绘制层，触摸原生落到下层提醒列表
            MorphExitFreeze(morph) {
                Box(
                    modifier = Modifier
                        .cardContentSize()
                        // 面板内部点击不落到外层关闭遮罩；随内容一起在退出期移出命中测试。
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {},
                ) {
                    ReminderAppearancePanel(
                        host = host,
                        glassBackdrop = glassBackdrop,
                        onClose = { host.close() },
                    )
                }
            }
        }
    }
}

/** 面板内容：通知样式、对应槽位与通知精简。 */
@Composable
private fun ReminderAppearancePanel(
    host: ReminderAppearanceHost,
    glassBackdrop: GlassBackdrop?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = host.style
    val isHyperIsland = host.isHyperIsland
    val hasContainer = host.hasContainer
    val supportsLiveActivity = host.supportsLiveActivity
    val canPostPromoted = host.canPostPromoted
    val shizukuRunning = host.shizukuRunning
    val shizukuAuthorized = host.shizukuAuthorized
    val onStyleChange = host.onStyleChange
    val onRequestShizuku = host.onRequestShizuku
    val onPrefsChanged = host.onPrefsChanged
    val onMenuExpanded = host::onMenuExpanded

    // 无材质档不挂玻璃：采一个从未录过的层只会得到透明。
    val glass = glassBackdrop?.takeIf { !AppMaterialSettings.isNoneTier() }
    // 卡片配色跟所有 bottom sheet 统一。
    val cardColors = CardDefaults.defaultColors(
        color = overlayCardColor(),
        contentColor = NexioTheme.colorScheme.onSurface,
    )

    val prefs = remember { AppStorage.store("course_reminder_prefs") }
    var liveRightMode by remember { mutableIntStateOf(prefs.getInt(KEY_LIVE_RIGHT, 0)) }
    var islandLeftMode by remember { mutableIntStateOf(prefs.getInt(KEY_ISLAND_LEFT, 0)) }
    var islandRightMode by remember { mutableIntStateOf(prefs.getInt(KEY_ISLAND_RIGHT, 1)) }
    var islandAodMode by remember { mutableIntStateOf(prefs.getInt(KEY_ISLAND_AOD, 0)) }
    var islandInClassRightMode by remember {
        mutableIntStateOf(prefs.getInt(KEY_ISLAND_IN_CLASS_RIGHT, 0))
    }
    var labelScope by remember {
        mutableIntStateOf(
            prefs.getInt(ClassroomLabel.KEY_SCOPE, ClassroomLabel.SCOPE_OFF)
                .takeIf { it in ClassroomLabel.SCOPE_OFF..ClassroomLabel.SCOPE_BOTH }
                ?: ClassroomLabel.SCOPE_OFF
        )
    }
    var labelMethod by remember {
        mutableIntStateOf(
            prefs.getInt(ClassroomLabel.KEY_METHOD, ClassroomLabel.METHOD_REGEX)
                .takeIf { it == ClassroomLabel.METHOD_REGEX || it == ClassroomLabel.METHOD_AI }
                ?: ClassroomLabel.METHOD_REGEX
        )
    }
    var labelAbbreviations by remember {
        mutableStateOf(prefs.getString(ClassroomLabel.KEY_ABBREVIATIONS, ""))
    }
    var labelOverrides by remember {
        mutableStateOf(prefs.getString(ClassroomLabel.KEY_OVERRIDES, ""))
    }
    var showPreviewDialog by remember { mutableStateOf(false) }
    var previewEditRaw by remember { mutableStateOf<String?>(null) }
    var previewEditAuto by remember { mutableStateOf("") }
    var previewEditText by remember { mutableStateOf("") }
    var aiShrinking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val previewClassrooms = remember {
        val repository = CourseRepository()
        repository.getCoursesForSchedule(repository.getCurrentScheduleId())
            .map { it.classroom.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }
    val previewCourses = remember {
        val repository = CourseRepository()
        repository.getCoursesForSchedule(repository.getCurrentScheduleId())
            .map { it.name.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun writeStringPref(key: String, value: String) {
        prefs.edit { putString(key, value) }
        onPrefsChanged()
    }

    // 改回自动结果或清空都视为取消这一条手动改写。
    fun commitPreviewEdit() {
        val raw = previewEditRaw ?: return
        previewEditRaw = null
        val typed = previewEditText.trim()
        val value = typed.takeIf { it.isNotEmpty() && it != previewEditAuto }
        val text = ClassroomLabel.putOverride(labelOverrides, raw, value)
        if (text == labelOverrides) return
        labelOverrides = text
        writeStringPref(ClassroomLabel.KEY_OVERRIDES, text)
    }

    fun shrinkWithAi() {
        if (aiShrinking) return
        aiShrinking = true
        scope.launch {
            val outcome = runCatching {
                AiClient(createHttpService(AI_TIMEOUTS)).shrinkLabels(
                    classrooms = previewClassrooms.take(60),
                    courses = previewCourses.take(60),
                )
            }.getOrElse { AiResult.Error(it.message ?: ReminderStr.unknownError()) }
            aiShrinking = false
            if (outcome is AiResult.Error) {
                showToast(ReminderStr.aiShrinkFailedS(outcome.message))
                return@launch
            }
            val ok = outcome as AiResult.Ok
            val lines = ok.value
            if (lines.isEmpty()) {
                showToast(ReminderStr.alreadyShort())
                return@launch
            }
            val text = lines.joinToString("\n") { (from, to) -> "$from=$to" }
            labelAbbreviations = text
            writeStringPref(ClassroomLabel.KEY_ABBREVIATIONS, text)
            showToast(
                if (ok.remaining != null) {
                    ReminderStr.aiShrinkDoneRemaining(lines.size, ok.remaining)
                } else {
                    ReminderStr.aiShrinkDone(lines.size)
                }
            )
        }
    }

    // 不能命名为 putInt，否则本地函数会遮蔽 Editor.putInt。
    fun writePref(key: String, value: Int) {
        prefs.edit { putInt(key, value) }
        onPrefsChanged()
    }

    // 无岛平台仅提供普通 / 实况两档。
    val styleOptions = if (hasContainer) {
        listOf(REMINDER_STYLE_PLAIN, REMINDER_STYLE_LIVE, REMINDER_STYLE_ISLAND)
    } else {
        listOf(REMINDER_STYLE_PLAIN, REMINDER_STYLE_LIVE)
    }
    // 已存档位在当前平台不可用时落回实况并写回。
    val effectiveStyle = if (style in styleOptions) style else REMINDER_STYLE_LIVE

    LaunchedEffect(effectiveStyle, style) {
        if (effectiveStyle != style) onStyleChange(effectiveStyle)
    }

    val styleEntry = DropdownEntry(
        items = styleOptions.map { value ->
            DropdownItem(
                text = when (value) {
                    REMINDER_STYLE_PLAIN -> ReminderStr.stylePlain()
                    REMINDER_STYLE_ISLAND -> if (isHyperIsland) {
                        ReminderStr.xiaomiSuperIsland()
                    } else {
                        ReminderStr.dynamicIsland()
                    }
                    else -> ReminderStr.styleLive()
                },
                selected = effectiveStyle == value,
                onClick = { onStyleChange(value) },
            )
        }
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = ReminderStr.sectionAppearance(),
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                color = NexioTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = NexioIcons.Close,
                    contentDescription = CommonStr.close(),
                    tint = NexioTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                colors = cardColors,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OptionDropdownMenu(
                        title = ReminderStr.styleTitle(),
                        entry = styleEntry,
                        collapseOnSelection = true,
                        renderInRootScaffold = false,
                        liquidGlassBackdrop = glass,
                        onExpandedChange = onMenuExpanded,
                    )
                    if (effectiveStyle == REMINDER_STYLE_ISLAND) {
                        if (!shizukuRunning) {
                            ReminderHintRow(text = ReminderStr.installShizuku())
                        } else if (!shizukuAuthorized) {
                            ReminderHintRow(
                                text = ReminderStr.shizukuStatus() + " · " + ReminderStr.notAuthorized(),
                                action = ReminderStr.authorizeShizuku(),
                                onAction = onRequestShizuku,
                            )
                        }
                    }
                }
            }

            if (effectiveStyle != REMINDER_STYLE_PLAIN) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                    colors = cardColors,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (effectiveStyle == REMINDER_STYLE_ISLAND) {
                            SlotRow(
                                backdrop = glass,
                                onMenuExpanded = onMenuExpanded,
                                title = if (isHyperIsland) {
                                    ReminderStr.superIslandLeft()
                                } else {
                                    ReminderStr.dynamicIslandLeft()
                                },
                                selected = islandLeftMode,
                                onSelect = {
                                    islandLeftMode = it
                                    writePref(KEY_ISLAND_LEFT, it)
                                },
                            )
                            SlotRow(
                                backdrop = glass,
                                onMenuExpanded = onMenuExpanded,
                                title = if (isHyperIsland) {
                                    ReminderStr.superIslandRight()
                                } else {
                                    ReminderStr.dynamicIslandRight()
                                },
                                selected = islandRightMode,
                                onSelect = {
                                    islandRightMode = it
                                    writePref(KEY_ISLAND_RIGHT, it)
                                },
                            )
                            if (isHyperIsland) {
                                SlotRow(
                                    backdrop = glass,
                                    onMenuExpanded = onMenuExpanded,
                                    title = ReminderStr.islandAod(),
                                    summary = ReminderStr.islandAodSummary(),
                                    selected = islandAodMode,
                                    onSelect = {
                                        islandAodMode = it
                                        writePref(KEY_ISLAND_AOD, it)
                                    },
                                )
                            } else {
                                SlotRow(
                                    backdrop = glass,
                                    onMenuExpanded = onMenuExpanded,
                                    title = ReminderStr.inClassDynamicIslandRight(),
                                    selected = islandInClassRightMode,
                                    onSelect = {
                                        islandInClassRightMode = it
                                        writePref(KEY_ISLAND_IN_CLASS_RIGHT, it)
                                    },
                                )
                            }
                        } else if (effectiveStyle == REMINDER_STYLE_LIVE) {
                            SlotRow(
                                backdrop = glass,
                                onMenuExpanded = onMenuExpanded,
                                title = ReminderStr.liveRightSide(),
                                selected = liveRightMode,
                                onSelect = {
                                    liveRightMode = it
                                    writePref(KEY_LIVE_RIGHT, it)
                                },
                            )
                        }
                    }
                }
            }

            if (effectiveStyle == REMINDER_STYLE_LIVE && supportsLiveActivity && !canPostPromoted) {
                HintRow(text = ReminderStr.promotedMissing())
            }

            Spacer(modifier = Modifier.height(12.dp))
            SmallTitle(text = ReminderStr.thumbAbbreviation())
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                colors = cardColors,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OptionDropdownMenu(
                        title = ReminderStr.abbreviationScope(),
                        entry = DropdownEntry(
                            items = listOf(
                                ClassroomLabel.SCOPE_OFF to ReminderStr.scopeOriginal(),
                                ClassroomLabel.SCOPE_CLASSROOM to ReminderStr.scopeClassroom(),
                                ClassroomLabel.SCOPE_COURSE to ReminderStr.scopeCourse(),
                                ClassroomLabel.SCOPE_BOTH to ReminderStr.scopeBoth(),
                            ).map { (value, label) ->
                                DropdownItem(
                                    text = label,
                                    selected = labelScope == value,
                                    onClick = {
                                        labelScope = value
                                        writePref(ClassroomLabel.KEY_SCOPE, value)
                                    },
                                )
                            }
                        ),
                        collapseOnSelection = true,
                        renderInRootScaffold = false,
                        liquidGlassBackdrop = glass,
                        onExpandedChange = onMenuExpanded,
                    )
                    CardExpand(visible = labelScope != ClassroomLabel.SCOPE_OFF) {
                        OptionDropdownMenu(
                            title = ReminderStr.abbreviationMethod(),
                            entry = DropdownEntry(
                                items = listOf(
                                    DropdownItem(
                                        text = ReminderStr.methodRegex(),
                                        summary = ReminderStr.methodRegexSummary(),
                                        selected = labelMethod == ClassroomLabel.METHOD_REGEX,
                                        onClick = {
                                            labelMethod = ClassroomLabel.METHOD_REGEX
                                            writePref(ClassroomLabel.KEY_METHOD, ClassroomLabel.METHOD_REGEX)
                                        },
                                    ),
                                    DropdownItem(
                                        text = ReminderStr.methodAi(),
                                        summary = ReminderStr.methodAiSummary(),
                                        selected = labelMethod == ClassroomLabel.METHOD_AI,
                                        onClick = {
                                            labelMethod = ClassroomLabel.METHOD_AI
                                            writePref(ClassroomLabel.KEY_METHOD, ClassroomLabel.METHOD_AI)
                                        },
                                    ),
                                )
                            ),
                            collapseOnSelection = true,
                            renderInRootScaffold = false,
                            liquidGlassBackdrop = glass,
                            onExpandedChange = onMenuExpanded,
                        )
                        ArrowPreference(
                            title = ReminderStr.viewAbbreviationPreview(),
                            summary = ReminderStr.viewAbbreviationPreviewSummary(),
                            endActions = {
                                if (labelMethod == ClassroomLabel.METHOD_AI) {
                                    FlatIconButton(
                                        onClick = ::shrinkWithAi,
                                        enabled = !aiShrinking,
                                        backgroundColor = if (isAppDarkTheme()) {
                                            Color.White.copy(0.1f)
                                        } else {
                                            Color.Black.copy(0.06f)
                                        },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        if (aiShrinking) {
                                            CircularProgressIndicator(
                                                size = 20.dp,
                                                strokeWidth = 2.dp,
                                                colors = ProgressIndicatorDefaults.progressIndicatorColors(
                                                    foregroundColor = NexioTheme.colorScheme.primary,
                                                    backgroundColor = Color.Transparent,
                                                ),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = AiSparkleIcon,
                                                contentDescription = ReminderStr.oneTapAbbreviate(),
                                                modifier = Modifier.size(24.dp).offset(x = 1.dp),
                                                tint = NexioTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            },
                            onClick = { showPreviewDialog = true },
                        )
                    }
                }
            }
        }
    }

    AbbreviationPreviewDialog(
        show = showPreviewDialog,
        enabled = labelScope != ClassroomLabel.SCOPE_OFF,
        method = labelMethod,
        abbreviations = labelAbbreviations,
        scope = labelScope,
        overrides = labelOverrides,
        previewCourses = previewCourses,
        previewClassrooms = previewClassrooms,
        editRaw = previewEditRaw,
        editAuto = previewEditAuto,
        editText = previewEditText,
        onEditTextChange = { previewEditText = it },
        onStartEdit = { raw, shown, auto ->
            if (previewEditRaw != raw) commitPreviewEdit()
            previewEditRaw = raw
            previewEditAuto = auto
            previewEditText = shown
        },
        onCommit = ::commitPreviewEdit,
        onRestoreAll = {
            previewEditRaw = null
            labelOverrides = ""
            writeStringPref(ClassroomLabel.KEY_OVERRIDES, "")
            showToast(ReminderStr.allRestoredAuto())
        },
        backdrop = glass,
        onDismiss = { showPreviewDialog = false },
    )
}

@Composable
private fun SlotRow(
    title: String,
    selected: Int,
    backdrop: GlassBackdrop?,
    onMenuExpanded: (Boolean) -> Unit,
    onSelect: (Int) -> Unit,
    summary: String? = null,
) {
    OptionDropdownMenu(
        title = title,
        summary = summary,
        entry = DropdownEntry(
            items = listOf(
                ReminderStr.courseName(),
                ReminderStr.classLocation(),
                ReminderStr.countdown(),
            ).mapIndexed { value, label ->
                DropdownItem(
                    text = label,
                    selected = selected == value,
                    onClick = { onSelect(value) },
                )
            }
        ),
        collapseOnSelection = true,
        renderInRootScaffold = false,
        liquidGlassBackdrop = backdrop,
        onExpandedChange = onMenuExpanded,
    )
}

@Composable
private fun HintRow(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = NexioTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.weight(1f),
        )
        if (action != null) {
            FlatTextButton(
                text = action,
                onClick = onAction,
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}

/** 精简预览：把当前规则套到课表里所有课程名与地点上，右侧可手动改写。 */
@Composable
private fun AbbreviationPreviewDialog(
    show: Boolean,
    enabled: Boolean,
    method: Int,
    abbreviations: String,
    scope: Int,
    overrides: String,
    previewCourses: List<String>,
    previewClassrooms: List<String>,
    editRaw: String?,
    editAuto: String,
    editText: String,
    onEditTextChange: (String) -> Unit,
    onStartEdit: (raw: String, shown: String, auto: String) -> Unit,
    onCommit: () -> Unit,
    onRestoreAll: () -> Unit,
    backdrop: GlassBackdrop?,
    onDismiss: () -> Unit,
) {
    OverlayDialog(
        title = ReminderStr.abbreviationPreview(),
        summary = ReminderStr.previewEditHint(),
        show = show,
        liquidGlassBackdrop = backdrop,
        onDismissRequest = {
            onCommit()
            onDismiss()
        },
    ) {
        val rule = ClassroomLabelRule(
            enabled = enabled,
            method = method,
            abbreviations = abbreviations,
            scope = scope,
            overrides = overrides,
        )
        val autoRule = rule.copy(overrides = "")
        val items = previewCourses.map {
            PreviewItem(it, ClassroomLabel.applyCourse(it, rule), ClassroomLabel.applyCourse(it, autoRule))
        } + previewClassrooms.map {
            PreviewItem(it, ClassroomLabel.apply(it, rule), ClassroomLabel.apply(it, autoRule))
        }
        val changedCount = items.count { it.raw != it.shown }
        val overriddenCount = items.count { rule.overrideMap.containsKey(it.raw) }
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (method == ClassroomLabel.METHOD_AI) {
                            ReminderStr.methodAi()
                        } else {
                            ReminderStr.methodRegex()
                        },
                        style = NexioTheme.textStyles.body1,
                        fontWeight = FontWeight.Medium,
                        color = NexioTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = ReminderStr.currentMethod(),
                        style = NexioTheme.textStyles.body2,
                        color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Text(
                    text = if (items.isEmpty()) ReminderStr.scheduleEmpty() else "$changedCount / ${items.size}",
                    fontSize = 19.sp,
                    color = NexioTheme.colorScheme.primary,
                    textAlign = TextAlign.End,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = ReminderStr.willBeRewritten(),
                    fontSize = 15.sp,
                    color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 280.dp),
                shape = PreviewShape,
                color = if (isAppDarkTheme()) {
                    Color.White.copy(alpha = 0.1f)
                } else {
                    Color.Black.copy(alpha = 0.06f)
                },
                shadowElevation = 0.dp,
            ) {
                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = ReminderStr.scheduleNoCourseOrClassroom(),
                            style = NexioTheme.textStyles.body2,
                            color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(items) { index, item ->
                            PreviewRow(
                                raw = item.raw,
                                shown = item.shown,
                                editing = editRaw == item.raw,
                                editText = editText,
                                onEditTextChange = onEditTextChange,
                                onStartEdit = { onStartEdit(item.raw, item.shown, item.auto) },
                                modifier = Modifier.padding(
                                    top = if (index == 0) 6.dp else 0.dp,
                                    bottom = if (index == items.lastIndex) 6.dp else 0.dp,
                                ),
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (overriddenCount > 0) {
                    FlatTextButton(
                        text = ReminderStr.restoreAutoN(overriddenCount),
                        onClick = onRestoreAll,
                        modifier = Modifier.weight(1f),
                    )
                }
                FlatTextButton(
                    text = CommonStr.done(),
                    onClick = {
                        onCommit()
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PreviewRow(
    raw: String,
    shown: String,
    editing: Boolean,
    editText: String,
    onEditTextChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val changed = shown != raw
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = raw,
            style = NexioTheme.textStyles.body2,
            color = NexioTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = NexioIcons.Basic.ArrowRight,
            contentDescription = null,
            tint = if (changed) {
                NexioTheme.colorScheme.primary
            } else {
                NexioTheme.colorScheme.onSurfaceVariantSummary
            },
            modifier = Modifier.size(14.dp),
        )
        if (editing) {
            NativeTextField(
                value = editText,
                onValueChange = onEditTextChange,
                modifier = Modifier.weight(1f),
                hint = "",
                textStyle = NexioTheme.textStyles.body2.copy(
                    color = NexioTheme.colorScheme.primary,
                ),
                singleLine = true,
                textAlign = TextAlign.End,
                requestFocus = true,
            )
        } else {
            Text(
                text = shown,
                style = NexioTheme.textStyles.body2,
                color = if (changed) {
                    NexioTheme.colorScheme.primary
                } else {
                    NexioTheme.colorScheme.onSurface
                },
                modifier = Modifier
                    .weight(1f)
                    .clip(ContinuousRoundedRectangle(6.dp))
                    .clickable { onStartEdit() }
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                textAlign = TextAlign.End,
            )
        }
    }
}
