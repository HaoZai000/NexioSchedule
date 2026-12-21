/** 切换课程表页面 */
package com.haooz.chedule.ui.activities

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.storage.ScheduleFolder
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.SwitchStr
import com.haooz.chedule.i18n.orDefaultName
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.cardexpand.CardExpand
import com.haooz.chedule.ui.components.cardRevealLayer
import com.haooz.chedule.ui.components.rememberCardRevealState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.components.overlayCardColors
import com.haooz.nexioui.interaction.InteractiveHighlight
import com.haooz.nexioui.interaction.ProvideGlassPressLight
import com.haooz.softglass.GlassEnvironment
import com.haooz.chedule.ui.glass.ScheduleSoftGlassStyle
import com.haooz.chedule.ui.navigation.NAV_BG_DIM
import com.haooz.chedule.ui.navigation.NAV_ENTER_DURATION
import com.haooz.chedule.ui.navigation.NAV_ENTER_EASING
import com.haooz.chedule.ui.navigation.NAV_EXIT_DURATION
import com.haooz.chedule.ui.navigation.NAV_EXIT_EASING
import com.haooz.chedule.ui.navigation.NAV_PARALLAX
import com.haooz.chedule.ui.screens.SemesterSchedulePreviewScreen
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.LocalNativeDocumentChrome
import com.haooz.chedule.ui.utils.NativeDocumentAction
import com.haooz.chedule.ui.utils.NativeDocumentActionEffect
import com.haooz.chedule.ui.utils.NativeDocumentLeadingActionEffect
import com.haooz.chedule.ui.utils.NativeDocumentOverlayEffect
import com.haooz.chedule.ui.utils.NativeDocumentSecondaryActionEffect
import com.haooz.chedule.ui.utils.PredictiveBackAnimation
import com.haooz.nexioui.motion.TransitionLayerSnapshot
import com.haooz.chedule.ui.utils.bottomFloatingPadding
import com.haooz.chedule.ui.utils.clipDuringTransition
import com.haooz.chedule.ui.utils.hostVerticalBarEdge
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.nexioui.window.toShape
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.glass.BarFill
import com.haooz.softglass.glass.BrightLargeTone
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.glass.applySoftGlass
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.shape.ContinuousCapsule
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.checkbox.Checkbox
import androidx.compose.material3.Icon
import com.haooz.nexioui.textfield.TextField
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.basic.Check
import com.haooz.nexioui.icon.extended.Add
import com.haooz.nexioui.icon.extended.AddFolder
import com.haooz.nexioui.icon.extended.ChevronBackward
import com.haooz.nexioui.icon.extended.ChevronForward
import com.haooz.nexioui.icon.extended.Close
import com.haooz.nexioui.icon.extended.Delete
import com.haooz.nexioui.icon.extended.Edit
import com.haooz.nexioui.icon.extended.Folder
import com.haooz.nexioui.icon.extended.FolderFill
import com.haooz.nexioui.icon.extended.Forward
import com.haooz.nexioui.icon.extended.MoveFile
import com.haooz.nexioui.icon.extended.Show
import com.haooz.nexioui.topappbar.CollapsibleTopAppBar
import com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurTopBar
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.topappbar.rememberSharedScrollBehavior
import com.haooz.nexioui.topappbar.topBarContentTopPadding
import com.haooz.nexioui.topbarmaterial.rememberTopBarMaterialState
import com.haooz.nexioui.overlaydialog.overlayDialogBackdrop
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.checkboxpreference.CheckboxLocation
import com.haooz.nexioui.checkboxpreference.CheckboxPreference
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.navigationback.NavigationBackHandlerFor
import com.haooz.nexioui.card.PressFeedbackType
import com.haooz.nexioui.dropdown.GlassDragPressScale
import com.haooz.nexioui.pressfeedback.DefaultSinkScale
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.softglass.melt.glassTransform
import com.haooz.nexioui.scrolledge.scrollEdge
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.semantics.onClick as onSemanticsClick
import com.haooz.softglass.backdrop.backdrops.layerBackdrop as liquidGlassLayerBackdrop
import com.haooz.nexioui.motion.resumeTween
import com.haooz.nexioui.motion.resumeTweenBack

/** 切换课表页底部胶囊的柔光 shader 缓存键：尺寸与其他玻璃件不同，不能共用 uniform。 */
private const val LIVE_SWITCH_BAR_GLASS_KEY = "NexioSoftGlassLiveSwitchBar"

/** 学期课表预览的入参快照：退出动画期间页面数据仍按打开时渲染 */
private data class SemesterPreviewTarget(
    val name: String,
    val courses: List<Course>,
    val sections: Triple<Int, Int, Int>,
)

@Suppress("MutableCollectionMutableState")
@Composable
fun SwitchScheduleScreen(
    onBack: (TransitionLayerSnapshot?, androidx.compose.ui.geometry.Rect?) -> Unit = { _, _ -> },
    onBackStart: () -> Unit = {},
    onScheduleChanged: () -> Unit = {},
    onScreenReady: (cardBounds: androidx.compose.ui.geometry.Rect) -> Unit = {},
    onContentOffset: (x: Float, y: Float) -> Unit = { _, _ -> },
    pageScale: Float = 1f,
    initialScheduleNames: List<String>? = null,
    initialCurrentScheduleId: String? = null,
    initialScheduleSummaries: Map<String, String>? = null,
    /** 平板左栏内嵌：无卡片形变、无返回关闭，标题由外层分栏绘制 */
    embedded: Boolean = false,
    /** 分享执行：由 Android 宿主注入（ScheduleExport.performScheduleShare 是 Android 专有） */
    onShareSchedule: (scheduleName: String, onSharingChanged: (Boolean) -> Unit) -> Unit = { _, _ -> },
    /** 分享前置检查（课表是否为空）：宿主注入（buildShareScheduleMap 依赖 Gson=R2，留在宿主） */
    isScheduleShareable: (scheduleName: String) -> Boolean = { true },
    /** 保存学期课表图片：宿主注入；`null` 时预览界面不显示下载按钮（非 Android 宿主） */
    onSaveScheduleImage: ((ImageBitmap) -> Unit)? = null,
    /** 内嵌时由外部指定内容顶距，替代按整屏状态栏+折叠标题推算 */
    contentTopPadding: androidx.compose.ui.unit.Dp? = null,
    /** 列表纵向滚动量回调，供内嵌顶栏遮罩使用 */
    onScrollYChanged: (Int) -> Unit = {},
    /** 内嵌标题栏「添加 / 新建文件夹」弹窗开关，由外层标题栏按钮驱动 */
    externalShowAddDialog: androidx.compose.runtime.MutableState<Boolean>? = null,
    externalShowAddFolderDialog: androidx.compose.runtime.MutableState<Boolean>? = null,
    /** 内嵌编辑模式状态：外层标题栏可据此显示 Close 并退出编辑 */
    externalIsEditMode: androidx.compose.runtime.MutableState<Boolean>? = null,
) {
    val nativeChrome = if (embedded) null else LocalNativeDocumentChrome.current
    val nativeNavigation = nativeChrome != null
    val nativeBarInset = (nativeChrome?.barInset ?: 0.0).dp
    val density = androidx.compose.ui.platform.LocalDensity.current
    val repository = remember { CourseRepository() }
    val scrollBehavior = rememberSharedScrollBehavior()
    val hapticFeedback = androidx.compose.ui.platform.LocalHapticFeedback.current
    val screenGraphicsLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    // 录制层是否已过期（图层内容可能已变）。只在内容指纹变化后补录一帧，静止时不打扰绘制。
    val layerStale = remember { booleanArrayOf(true) }
    // 上提到这里：录制要读 isScrollInProgress，draw 修饰符也要读，都在 Box 之前。
    val listState = rememberLazyListState()
    var listSettled by remember { mutableStateOf(false) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            listSettled = false
        } else {
            // 与主界面录制同一个防抖口径；写 state 保证一定来一帧 draw 去补录
            delay(200.milliseconds)
            listSettled = true
        }
    }
    // 强制录制请求：必须是 state —— 页面静止不重画时，只有写 state 才能保证一定来一帧 draw。
    var recordRequest by remember { mutableIntStateOf(0) }
    val lastRecordedRequest = remember { intArrayOf(-1) }
    var prewarmRequest by remember { mutableIntStateOf(0) }
    val lastPrewarmRequest = remember { intArrayOf(-1) }
    var contentRootX by remember { mutableFloatStateOf(0f) }
    var contentRootY by remember { mutableFloatStateOf(0f) }
    suspend fun captureCardLayer(bounds: androidx.compose.ui.geometry.Rect?): TransitionLayerSnapshot? {
        if (bounds == null || bounds.width <= 0f || bounds.height <= 0f) return null
        // 图层新鲜就直接用（静止常录的正常路径，零等待）；
        // 过期（滚动中/还没录过）才发一次强制请求并等它落定。
        if (layerStale[0]) {
            recordRequest++
            while (lastRecordedRequest[0] != recordRequest) withFrameNanos { }
        }
        val localBounds = androidx.compose.ui.geometry.Rect(
            (bounds.left - contentRootX) / pageScale,
            (bounds.top - contentRootY) / pageScale,
            (bounds.right - contentRootX) / pageScale,
            (bounds.bottom - contentRootY) / pageScale,
        )
        val viewport = androidx.compose.ui.geometry.Rect(
            0f, 0f, screenGraphicsLayer.size.width.toFloat(), screenGraphicsLayer.size.height.toFloat(),
        )
        if (!localBounds.overlaps(viewport)) return null
        return TransitionLayerSnapshot(screenGraphicsLayer, localBounds)
    }
    var scheduleNames by remember {
        mutableStateOf(
            initialScheduleNames ?: repository.getScheduleNames()
        )
    }
    LaunchedEffect(Unit) {
        // initial 值来自 ScheduleViewModel 的实时 StateFlow，已经是最新
        // （initial 为 null）仍然需要读。
        if (initialScheduleNames == null) {
            scheduleNames = repository.getScheduleNames()
        }
    }
    var currentScheduleId by remember {
        mutableStateOf(
            initialCurrentScheduleId ?: repository.getCurrentScheduleId()
        )
    }
    LaunchedEffect(Unit) {
        com.haooz.chedule.ui.utils.FeatureLog.switchSchedule(
            "screen_compose",
            "names=${scheduleNames.size} current=$currentScheduleId"
        )
        if (initialCurrentScheduleId == null) {
            currentScheduleId = repository.getCurrentScheduleId()
        }
    }
    var scheduleSummaries by remember {
        mutableStateOf(
            initialScheduleSummaries?.toMutableMap() ?: mutableMapOf()
        )
    }
    LaunchedEffect(initialScheduleSummaries) {
        scheduleSummaries = initialScheduleSummaries?.toMutableMap() ?: mutableMapOf()
    }
    // 文件夹：只存「课表名引用」，课表全局顺序仍由 scheduleNames 决定
    var folders by remember { mutableStateOf(repository.getScheduleFolders()) }
    // 当前课表所在文件夹默认展开，保证主页的卡片形变动画能取到它的位置
    var expandedFolderIds by remember {
        mutableStateOf(
            repository.getFolderIdOfSchedule(currentScheduleId)?.let { setOf(it) } ?: emptySet()
        )
    }
    val showAddDialogState: androidx.compose.runtime.MutableState<Boolean> =
        externalShowAddDialog ?: remember { mutableStateOf(false) }
    var showAddDialog by showAddDialogState
    var newScheduleName by remember { mutableStateOf("") }
    val isEditModeState = externalIsEditMode ?: remember { mutableStateOf(false) }
    var isEditMode by isEditModeState
    var editMode by remember { mutableStateOf("") }
    var showEditDialog by remember { mutableStateOf(false) }
    var editingScheduleName by remember { mutableStateOf("") }
    var editScheduleName by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deletingScheduleName by remember { mutableStateOf<String?>(null) }
    // 编辑模式选中项：课表名与文件夹 id 分开存，底部栏靠两者判断是否可操作
    var selectedSchedules by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedFolders by remember { mutableStateOf<Set<String>>(emptySet()) }
    val showAddFolderDialogState: androidx.compose.runtime.MutableState<Boolean> =
        externalShowAddFolderDialog ?: remember { mutableStateOf(false) }
    var showAddFolderDialog by showAddFolderDialogState
    var newFolderName by remember { mutableStateOf("") }
    var showEditFolderDialog by remember { mutableStateOf(false) }
    var editingFolderId by remember { mutableStateOf("") }
    var editFolderName by remember { mutableStateOf("") }
    var showMoveDialog by remember { mutableStateOf(false) }
    var currentCardBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var isSharingSchedule by remember { mutableStateOf(false) }
    var showShareConfirmDialog by remember { mutableStateOf(false) }
    var shareConfirmScheduleName by remember { mutableStateOf<String?>(null) }
    // —— 学期课表预览（手机端入口）：点课表行右侧「预览」打开 ——
    var previewScheduleName by remember { mutableStateOf<String?>(null) }

    // 内容指纹：这层录的是课表列表本体，像素只随列表数据、当前项/选中态与主题色板变化才补录一帧。
    // 卡片进场、顶栏收缩等平滑动画不进指纹，否则录制 → contentVersion++ → 顶栏玻璃重采样
    // → 整树再画 → 再录，页面临空也会按满帧重绘。
    // 主题色板决定列表底色/文字/勾选色，深浅切换或换配色后不补录会让玻璃里留着旧配色。
    val recordColorScheme = NexioTheme.colorScheme
    val recordContentKey = remember(
        scheduleNames, currentScheduleId, scheduleSummaries, folders,
        expandedFolderIds, isEditMode, selectedSchedules, selectedFolders,
        listSettled, recordColorScheme,
    ) {
        listOf(
            scheduleNames, currentScheduleId, scheduleSummaries, folders,
            expandedFolderIds, isEditMode, selectedSchedules, selectedFolders,
            listSettled, recordColorScheme,
        )
    }
    // 滚动与甩动期间列表像素逐帧位移，指纹不变也必须持续录制，否则顶栏玻璃折射的是手指按下前的内容；
    // 停手（含惯性结束）后 isScrollInProgress 归 false 即停录，最后一帧由指纹里的 listSettled 补录。
    val recordWhileScrolling: () -> Boolean = remember(listState) { { listState.isScrollInProgress } }
    LaunchedEffect(recordContentKey) {
        if (!embedded) prewarmRequest++
    }
    fun closePreview() {
        previewScheduleName = null
    }
    fun performShareSchedule(scheduleName: String) {
        if (isSharingSchedule) return
        onShareSchedule(scheduleName) { isSharingSchedule = it }
    }

    // 返回/点当前课表：保持当前选中，不重排列表，只关闭页面
    val dismissKeepCurrent = {
        com.haooz.chedule.ui.utils.FeatureLog.switchSchedule("select_current", currentScheduleId)
        if (!embedded) {
            onBackStart()
            scope.launch {
                val bounds = currentCardBounds
                onBack(captureCardLayer(bounds), bounds)
            }
        }
    }

    /** 选中另一张课表：切换后带着卡片截图做形变退出（根目录与文件夹内共用） */
    fun selectSchedule(scheduleName: String, bounds: androidx.compose.ui.geometry.Rect?) {
        if (scheduleName == currentScheduleId) {
            dismissKeepCurrent()
            return
        }
        com.haooz.chedule.ui.utils.FeatureLog.switchSchedule("select_other", scheduleName)
        // 不重排列表，只切换当前课表
        repository.switchToSchedule(scheduleName)
        currentScheduleId = scheduleName
        onScheduleChanged()
        // 内嵌分栏：切换后留在当前页，不做卡片形变
        if (embedded) return
        onBackStart()
        scope.launch {
            onBack(captureCardLayer(bounds), bounds)
        }
    }

    /** 课表行：根目录与文件夹内共用一份实现 */
    @Composable
    fun ScheduleItem(
        scheduleName: String,
        indent: Boolean,
        itemModifier: Modifier
    ) {
        val summary = remember(scheduleName, scheduleSummaries) {
            scheduleSummaries[scheduleName] ?: repository.getScheduleSummary(scheduleName)
        }
        val isCurrent = scheduleName == currentScheduleId
        var cardBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
        ScheduleCardRow(
            scheduleName = scheduleName,
            summary = summary,
            isCurrent = isCurrent,
            isEditMode = isEditMode,
            checked = scheduleName in selectedSchedules,
            onCheckedChange = { isChecked ->
                selectedSchedules = if (isChecked) selectedSchedules + scheduleName
                else selectedSchedules - scheduleName
            },
            isDeleting = deletingScheduleName == scheduleName,
            indent = indent,
            itemModifier = itemModifier,
            onBoundsChanged = { rect ->
                cardBounds = rect
                if (isCurrent) {
                    currentCardBounds = rect
                }
            },
            onClick = { selectSchedule(scheduleName, cardBounds) },
            onPreview = if (!embedded) {
                { previewScheduleName = scheduleName }
            } else null,
            onLongClick = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                if (!isEditMode) {
                    isEditMode = true
                    selectedSchedules = setOf(scheduleName)
                    selectedFolders = emptySet()
                    repository.getFolderIdOfSchedule(scheduleName)
                        ?.let { expandedFolderIds = expandedFolderIds + it }
                }
            }
        )
    }

    /** 文件夹行：点击原地展开/折叠内部课表 */
    @Composable
    fun FolderItem(
        folder: ScheduleFolder,
        itemModifier: Modifier
    ) {
        FolderCardRow(
            folderName = folder.name.orDefaultName(SwitchStr.defaultFolderName),
            scheduleCount = folder.schedules.count { it in scheduleNames },
            expanded = folder.id in expandedFolderIds,
            isEditMode = isEditMode,
            checked = folder.id in selectedFolders,
            onCheckedChange = { isChecked ->
                selectedFolders = if (isChecked) selectedFolders + folder.id
                else selectedFolders - folder.id
            },
            itemModifier = itemModifier,
            onClick = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                expandedFolderIds = if (folder.id in expandedFolderIds) {
                    expandedFolderIds - folder.id
                } else {
                    expandedFolderIds + folder.id
                }
            },
            onLongClick = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                if (!isEditMode) {
                    isEditMode = true
                    selectedFolders = setOf(folder.id)
                    selectedSchedules = emptySet()
                }
            }
        )
    }
    fun exitEditMode() {
        isEditMode = false
        editMode = ""
        selectedSchedules = emptySet()
        selectedFolders = emptySet()
    }
    val focusRequester = remember { FocusRequester() }
    val editFocusRequester = remember { FocusRequester() }
    // 不挂未被消费的 layerBackdrop：其录制结果无 drawBackdrop 使用，只会每帧额外离屏录制整页。
    val liquidGlassBackdrop = com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop()
    // 弹窗采样层统一由 overlayDialogBackdrop 判：平板左栏宿主提供了整页层就用整页的，手机回退本页。
    val dialogBackdrop = overlayDialogBackdrop(liquidGlassBackdrop)
    val isTablet = isTabletWidth()
    val tabletHorizontalPadding = if (isTablet) 20.dp else 16.dp
    LaunchedEffect(showAddDialog) {
        if (showAddDialog) {
            delay(180.milliseconds)
            focusRequester.requestFocus()
        }
    }
    LaunchedEffect(showEditDialog) {
        if (showEditDialog) {
            delay(180.milliseconds)
            editFocusRequester.requestFocus()
        }
    }
    LaunchedEffect(isEditMode) {
        if (isEditMode) {
            // 当前课表若在文件夹里，展开它，保证可见（用于主页卡片形变锚点）
            repository.getFolderIdOfSchedule(currentScheduleId)
                ?.let { expandedFolderIds = expandedFolderIds + it }
            // 兜底：长按进入编辑模式时都会先选中某一项；极端情况下未选中任何项时默认选中当前课表
            if (selectedSchedules.isEmpty() && selectedFolders.isEmpty()) {
                selectedSchedules = setOf(currentScheduleId)
            }
        } else {
            // 外层直接改状态退出时，清掉编辑选中，避免下次进入残留
            editMode = ""
            selectedSchedules = emptySet()
            selectedFolders = emptySet()
        }
    }
    NavigationBackHandlerFor(
        enabled = isEditMode,
        onBackCompleted = { exitEditMode() },
        onBackCancelled = { }
    )
    NavigationBackHandlerFor(
        enabled = !isEditMode && !embedded && previewScheduleName == null,
        onBackCompleted = { dismissKeepCurrent() },
        onBackCancelled = { }
    )
    val displayTitle = when {
        isEditMode -> SwitchStr.editSchedule()
        else -> SwitchStr.allSchedules()
    }
    val isPreviewing = previewScheduleName != null
    val modalActive = showAddDialog || showEditDialog || showDeleteDialog ||
        showAddFolderDialog || showEditFolderDialog || showMoveDialog ||
        showShareConfirmDialog || isSharingSchedule
    val tintArgb = NexioTheme.colorScheme.primary.toArgb().toLong()
    SideEffect {
        nativeChrome?.title = displayTitle
        nativeChrome?.tintArgb = tintArgb
    }
    if (nativeNavigation) {
        NativeDocumentOverlayEffect(isEditMode || modalActive)
        NativeDocumentLeadingActionEffect(NativeDocumentAction(
            symbol = if (isEditMode) "xmark" else "chevron.backward",
            label = if (isEditMode) SwitchStr.closeEdit() else CommonStr.back(),
            enabled = !modalActive,
            onClick = {
                when {
                    isPreviewing -> closePreview()
                    isEditMode -> exitEditMode()
                    else -> dismissKeepCurrent()
                }
            },
        ))
        NativeDocumentActionEffect(NativeDocumentAction(
            symbol = if (isEditMode || isPreviewing) "" else "plus",
            label = SwitchStr.addSchedule(),
            enabled = !isEditMode && !isPreviewing && !modalActive,
            onClick = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                showAddDialog = true
            },
        ))
        NativeDocumentSecondaryActionEffect(if (isEditMode || isPreviewing) null else NativeDocumentAction(
            symbol = "folder.badge.plus",
            label = SwitchStr.newFolder(),
            enabled = !modalActive,
            onClick = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                showAddFolderDialog = true
            },
        ))
    }

    // 学期课表预览：按标准路由转场（栈顶右侧推入 / 退出，底层视差 + 压暗）
    val previewProgress = remember { Animatable(0f) }
    var previewTarget by remember { mutableStateOf<SemesterPreviewTarget?>(null) }
    // 返回手势直接驱动预览层位移（与路由转场同一套跟手），松手后才收尾。
    PredictiveBackAnimation(
        enabled = previewScheduleName != null && !isEditMode,
        initialProgress = { previewProgress.value },
        onProgress = { previewProgress.snapTo(it) },
        onDismissed = { closePreview() },
        onCancelled = {
            scope.launch {
                previewProgress.animateTo(
                    1f,
                    resumeTween(previewProgress.value, NAV_ENTER_DURATION, NAV_ENTER_EASING),
                )
            }
        },
    )
    LaunchedEffect(previewScheduleName) {
        val name = previewScheduleName
        if (name != null) {
            // 读盘放 IO：课程与节次配置都要读仓储，放主线程会在点按当帧卡住转场
            val loaded = withContext(ioDispatcher) {
                SemesterPreviewTarget(
                    name = name,
                    courses = repository.getCoursesForSchedule(name),
                    sections = Triple(
                        repository.getMorningSections(name),
                        repository.getAfternoonSections(name),
                        repository.getEveningSections(name),
                    ),
                )
            }
            if (previewScheduleName != name) return@LaunchedEffect
            previewTarget = loaded
            // 等一帧让预览页完成首次组合与布局，再开始推入
            withFrameNanos { }
            previewProgress.animateTo(
                1f,
                resumeTween(previewProgress.value, NAV_ENTER_DURATION, NAV_ENTER_EASING),
            )
        } else {
            previewProgress.animateTo(
                0f,
                resumeTweenBack(previewProgress.value, NAV_EXIT_DURATION, NAV_EXIT_EASING),
            )
            previewTarget = null
        }
    }
    val previewCornerRadii = rememberScreenCornerRadiiPx()
    val previewClipShape = remember(previewCornerRadii, density) {
        if (previewCornerRadii.maxRadius > 0f) previewCornerRadii.toShape(density) else null
    }
    Box(modifier = Modifier.fillMaxSize()) {
        // 预览打开时主页整体左移，模拟路由下层视差
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) {
                        placeable.place(
                            (-NAV_PARALLAX * previewProgress.value * placeable.width).roundToInt(),
                            0,
                        )
                    }
                },
        ) {
        Scaffold(
            modifier = Modifier.consumeWindowInsets(PaddingValues(top = nativeBarInset)),
            topBar = {
                // 内嵌分栏：标题/操作由外层顶栏承载，这里不画系统式顶栏
                if (!embedded) {
                // 本页唯一材质状态：按钮玻璃走全站同一判据（本页遮罩常驻，不接 maskAlpha）
                val material = rememberTopBarMaterialState(scrollBehavior)
                ProgressiveBlurTopBar(
                    backdrop = liquidGlassBackdrop,
                    topInsetAdjustment = nativeBarInset,
                    noTopStatusBar = hostVerticalBarEdge(),
                ) {
                    CollapsibleTopAppBar(
                        title = displayTitle,
                        largeTitle = displayTitle,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                        scrollBehavior = scrollBehavior,
                        materialState = material,
                        contentPadding = {},
                        startAction = if (nativeNavigation) null else { backdropAlpha, shadowAlpha ->
                            IconButton(
                                onClick = {
                                    if (isEditMode) {
                                        exitEditMode()
                                    } else {
                                        dismissKeepCurrent()
                                    }
                                },
                                backdrop = liquidGlassBackdrop,
                                icon = if (isEditMode) NexioIcons.Normal.Close else NexioIcons.ChevronBackward,
                                contentDescription = if (isEditMode) CommonStr.close() else CommonStr.back(),
                                performHapticFeedback = false,
                                iconSize = if (isEditMode) 24.dp else 25.dp,
                                iconOffset = if (isEditMode) DpOffset.Zero else DpOffset(
                                    x = (-2).dp,
                                    y = 0.dp
                                ),
                                backdropAlpha = backdropAlpha,
                                shadowAlpha = shadowAlpha,
                            )
                        },
                        endAction = if (!isEditMode && !nativeNavigation) { backdropAlpha, shadowAlpha ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                        showAddDialog = true
                                    },
                                    backdrop = liquidGlassBackdrop,
                                    icon = NexioIcons.Add,
                                    contentDescription = CommonStr.add(),
                                    iconSize = 24.dp,
                                    backdropAlpha = backdropAlpha,
                                    shadowAlpha = shadowAlpha,
                                )
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                        showAddFolderDialog = true
                                    },
                                    backdrop = liquidGlassBackdrop,
                                    icon = NexioIcons.AddFolder,
                                    contentDescription = SwitchStr.newFolder(),
                                    iconSize = 26.dp,
                                    backdropAlpha = backdropAlpha,
                                    shadowAlpha = shadowAlpha,
                                )
                            }
                        } else null,
                    )
                }
                }
            },
            bottomBar = {
                var navBarVisible by remember { mutableStateOf(false) }
                // 滑动选择状态（MorphDropdownMenu 同款单一状态）
                val dragSelect = remember { BottomBarDragSelectState() }
                // 胶囊水平内边距：既是内容留白，也是滑选格子换算的左缘
                // （与下方 capsule 的 padding(horizontal = ...) 同一个值，改这里两处一起变）
                val bottomBarHPadding = 7.dp
                LaunchedEffect(isEditMode) {
                    navBarVisible = isEditMode
                }
                AnimatedVisibility(
                    visible = navBarVisible,
                    enter = EnterTransition.None,
                    exit = ExitTransition.None,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                    label = "BottomEditBar"
                ) {
                    val checkedCount = selectedSchedules.size + selectedFolders.size
                    val appear = transition.animateFloat(
                        transitionSpec = {
                            if (targetState == EnterExitState.Visible) {
                                tween(durationMillis = 320, easing = FastOutSlowInEasing)
                            } else {
                                tween(durationMillis = 200, easing = FastOutSlowInEasing)
                            }
                        },
                        label = "BottomEditBarAppear"
                    ) { if (it == EnterExitState.Visible) 1f else 0f }
                    val bottombarBlur = remember { Animatable(8f) }
                    LaunchedEffect(isEditMode) {
                        bottombarBlur.animateTo(
                            targetValue = if (isEditMode) 0f else 12f,
                            animationSpec = tween(
                                durationMillis = if (isEditMode) 300 else 200,
                                easing = FastOutSlowInEasing
                            )
                        )
                    }
                    // 胶囊底色：莫奈取色下跟随 surfaceContainer（与首页底栏、教务导入胶囊同一套）；
                    // 非莫奈保持原硬编码（亮 #FFFFFF/0.6、暗 #121212/0.54）；无材质档实色
                    val containerColor = if (NexioTheme.isDynamicColor) {
                        NexioTheme.colorScheme.surfaceContainer
                            .copy(alpha = AppMaterialSettings.solidSurfaceAlpha(if (isAppDarkTheme()) 0.54f else 0.6f))
                    } else if (!isAppDarkTheme()) Color(0xFFFFFFFF)
                        .copy(AppMaterialSettings.solidSurfaceAlpha(0.6f))
                    else Color(0xFF121212).copy(AppMaterialSettings.solidSurfaceAlpha(0.54f))

                    // 柔光玻璃：材质、档位、调色全由材质层给出；模糊走档位值，无材质档整体关。
                    // effects / shape / onDrawSurface 按引用比较，lambda 每帧新建会每帧重录采样层。
                    val bottomBarGlassBlur = AppMaterialSettings.glassBlurDp()
                    val bottomBarGlassOn = AppMaterialSettings.glassEffectsEnabled()
                    val bottomBarGlassStyle = AppMaterialSettings.chromeGlassStyle(
                        base = ScheduleSoftGlassStyle,
                        isDark = isAppDarkTheme(),
                        // 底部胶囊是「贴底 bar」类玻璃：走 BarFill + 大控件材质。
                        fill = BarFill,
                        tone = BrightLargeTone,
                    )
                    val bottomBarShapeBlock: () -> Shape = remember { { ContinuousCapsule() } }
                    val bottomBarEffects: com.haooz.softglass.backdrop.GlassEffectScope.() -> Unit =
                        remember(bottomBarGlassBlur, bottomBarGlassOn, bottomBarGlassStyle) {
                            {
                                if (bottomBarGlassOn) {
                                    blur(bottomBarGlassBlur.dp.toPx())
                                    runtimeShaderEffect(
                                        key = LIVE_SWITCH_BAR_GLASS_KEY,
                                        shaderString = SOFT_GLASS_LIVE_SHADER,
                                        uniformShaderName = "content",
                                    ) {
                                        applySoftGlass(
                                            style = bottomBarGlassStyle,
                                            width = size.width,
                                            height = size.height,
                                        )
                                    }
                                }
                            }
                        }
                    val bottomBarOnDrawSurface: DrawScope.() -> Unit = remember(containerColor) {
                        { drawRect(containerColor) }
                    }

                    // 按压高光：整条胶囊按哪亮哪。触发挂整条胶囊；下面的总手势会消费事件，
                    // 但 gestureModifier 是 observeConsumed=true 的纯视觉观察者，照常跟手。
                    val bottomBarScope = rememberCoroutineScope()
                    val interactiveHighlight = remember(bottomBarScope) {
                        InteractiveHighlight(
                            animationScope = bottomBarScope,
                            isDark = { GlassEnvironment.isDark },
                            useGlassLight = { AppMaterialSettings.glassEffectsEnabled() },
                        )
                    }
                    // 左右跟手推移的累计位移(px) —— 与主页底栏 LiquidBottomTabs 的
                    // offsetAnimation 同角色，归一化/回弹参数也逐字一致
                    val barDragOffset = remember { Animatable(0f) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val r = bottombarBlur.value
                                val blurRadiusPx = if (r > 0.01f) r * density.density else 0f
                                renderEffect = if (blurRadiusPx > 0f && isRenderEffectSupported()) {
                                    BlurEffect(null, blurRadiusPx, blurRadiusPx, TileMode.Clamp)
                                } else null
                            }
                            .glassTransform {
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                val p = appear.value
                                scaleX = 0.6f + 0.4f * p
                                scaleY = 0.6f + 0.4f * p
                                alpha = p
                                clip = false
                            }
                            // 底部间距与首页底栏 / 教务导入胶囊同一套算法
                            .padding(top = 28.dp, bottom = bottomFloatingPadding()),
                        contentAlignment = Alignment.Center
                    ) {
                        ProvideGlassPressLight(interactiveHighlight) {
                        // 外面多套的动画 Box：整条胶囊作为它的内容被整体包住
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(56.dp)
                                // 与主页底栏同一套形变：按压微放大，左右滑按栏宽归一化后
                                // EaseOut 压到 ±4dp。放在 drawBackdrop 之前 = 包住材质、高光与条目一起动。
                                .glassTransform {
                                    val fraction =
                                        (barDragOffset.value / size.width).coerceIn(-1f, 1f)
                                    translationX = 4f.dp.toPx() * fraction.sign *
                                        EaseOut.transform(abs(fraction))
                                    val press = interactiveHighlight.pressProgress
                                    val s = 1f + GlassDragPressScale * press
                                    scaleX = s
                                    scaleY = s
                                }
                                .drawBackdrop(
                                    backdrop = liquidGlassBackdrop,
                                    shape = bottomBarShapeBlock,
                                    effects = bottomBarEffects,
                                    // 柔光自己画玻璃色与方向光；无材质档不跑 shader，必须留容器色
                                    onDrawSurface = if (bottomBarGlassOn) null else bottomBarOnDrawSurface,
                                    melt = bottomBarGlassOn,
                                )
                                // 高光画在材质之上、条目之下（条目在 drawContent 里更靠内），
                                // 且被 drawBackdrop 的 clipPath 裁进胶囊外形
                                .then(interactiveHighlight.modifier)
                                .then(interactiveHighlight.gestureModifier)
                                // 底栏唯一手势：滑动选择 + 左右跟手推移 + 松手回弹。单一状态：按下即
                                // 命中，点按 = 滑动距离为 0 的滑选，故条目上不再有自己的手势。
                                .pointerInput(bottomBarScope) {
                                    val touchSlop = viewConfiguration.touchSlop
                                    awaitEachGesture {
                                        // 条目等宽（都 weight(1f)），按格下标换算命中；
                                        // 在手势内现算，栏宽变化后下次按下即生效
                                        val contentLeft = bottomBarHPadding.toPx()
                                        val cellWidth = (
                                            (size.width - contentLeft * 2f) /
                                                dragSelect.itemCount.coerceAtLeast(1)
                                            ).coerceAtLeast(1f)
                                        fun hitAt(x: Float) = dragSelect.hitTest(
                                            ((x - contentLeft) / cellWidth).toInt()
                                        )
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        down.consume()
                                        var lastHit = hitAt(down.position.x)
                                        var lastX = down.position.x
                                        var dragging = false
                                        while (true) {
                                            val event =
                                                awaitPointerEvent(PointerEventPass.Main)
                                            val change =
                                                event.changes.firstOrNull { it.id == down.id }
                                            if (change == null || !change.pressed) {
                                                // 松手：先取出命中项再清态，最后执行
                                                val hit = dragSelect.selected
                                                dragSelect.clear()
                                                // 回弹；纯点按没位移时 0→0 立即结束
                                                bottomBarScope.launch {
                                                    barDragOffset.animateTo(
                                                        0f,
                                                        spring(1f, 300f, 0.5f)
                                                    )
                                                }
                                                hit?.action?.invoke()
                                                break
                                            }
                                            if (!dragging && abs(
                                                    change.position.x - down.position.x
                                                ) > touchSlop
                                            ) {
                                                dragging = true
                                            }
                                            if (dragging) {
                                                // 左右推移：主页底栏同款。awaitEachGesture 是
                                                // 受限挂起作用域，suspend 调用只能进协程
                                                val target = barDragOffset.value +
                                                    change.position.x - lastX
                                                bottomBarScope.launch {
                                                    barDragOffset.snapTo(target)
                                                }
                                            }
                                            lastX = change.position.x
                                            // 逐帧改命中：滑动高光跟着手指走
                                            val hit = hitAt(change.position.x)
                                            if (hit != null && hit !== lastHit) {
                                                // 仅「换了一项」才震，按下即命中的那一下不震
                                                hapticFeedback.performHapticFeedback(
                                                    HapticFeedbackType.TextHandleMove
                                                )
                                            }
                                            lastHit = hit
                                            change.consume()
                                        }
                                    }
                                }
                                .padding(horizontal = bottomBarHPadding, vertical = 3.5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BottomBarItem(
                                    icon = NexioIcons.Forward,
                                    state = dragSelect,
                                    index = 0,
                                    label = SwitchStr.share(),
                                    enabled = selectedFolders.isEmpty() && selectedSchedules.size == 1 && !isSharingSchedule,
                                    onClick = {
                                        com.haooz.chedule.ui.utils.FeatureLog.switchSchedule("share_dialog")
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                        val selected = selectedSchedules.firstOrNull()
                                        if (selected != null && !isSharingSchedule) {
                                            if (!isScheduleShareable(selected)) {
                                                showToast(SwitchStr.cannotShareEmpty(selected))
                                            } else {
                                                shareConfirmScheduleName = selected
                                                showShareConfirmDialog = true
                                            }
                                        }
                                    }
                                )
                                BottomBarItem(
                                    icon = NexioIcons.Edit,
                                    state = dragSelect,
                                    index = 1,
                                    label = CommonStr.edit(),
                                    enabled = checkedCount == 1,
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                        if (checkedCount != 1) return@BottomBarItem
                                        val folderId = selectedFolders.firstOrNull()
                                        if (folderId != null) {
                                            val folder = folders.find { it.id == folderId }
                                            if (folder != null) {
                                                editingFolderId = folder.id
                                                editFolderName = folder.name.orDefaultName(SwitchStr.defaultFolderName)
                                                showEditFolderDialog = true
                                            }
                                            return@BottomBarItem
                                        }
                                        val selected = selectedSchedules.firstOrNull()
                                        if (selected != null) {
                                            editingScheduleName = selected
                                            editScheduleName = selected
                                            showEditDialog = true
                                        }
                                    }
                                )
                                BottomBarItem(
                                    icon = NexioIcons.MoveFile,
                                    state = dragSelect,
                                    index = 2,
                                    label = SwitchStr.move(),
                                    enabled = selectedSchedules.isNotEmpty() && selectedFolders.isEmpty(),
                                    onClick = {
                                        com.haooz.chedule.ui.utils.FeatureLog.switchSchedule("move_dialog")
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                        showMoveDialog = true
                                    }
                                )
                                BottomBarItem(
                                    icon = NexioIcons.Delete,
                                    state = dragSelect,
                                    index = 3,
                                    label = CommonStr.delete(),
                                    enabled = checkedCount >= 1,
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                        if (checkedCount >= 1) {
                                            showDeleteDialog = true
                                        }
                                    }
                                )
                            }
                        }
                        }
                    }
                }
            },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coordinates ->
                        val pos = coordinates.localToRoot(androidx.compose.ui.geometry.Offset.Zero)
                        contentRootX = pos.x
                        contentRootY = pos.y
                        onContentOffset(pos.x, pos.y)
                    }
                    .drawWithContent {
                        // 只在内容指纹变化（或显式请求）后补录一帧：退出形变要裁这一层，
                        // 提前录好 = 退出零等待；逐帧录则会把整页离屏渲染拖进每一帧。
                        val forced = lastRecordedRequest[0] != recordRequest
                        val prewarm = !embedded && listSettled &&
                            lastPrewarmRequest[0] != prewarmRequest
                        if (forced || prewarm) {
                            screenGraphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            lastRecordedRequest[0] = recordRequest
                            lastPrewarmRequest[0] = prewarmRequest
                            layerStale[0] = false
                            drawLayer(screenGraphicsLayer)
                        } else {
                            // 有内容还没补录进来（滚动中 / 未停稳）：这层已过期，退出时强制补录
                            if (lastPrewarmRequest[0] != prewarmRequest) layerStale[0] = true
                            drawContent()
                        }
                    }
                    .then(
                        // 无材质档：玻璃全关，采样录屏层不挂
                        if (AppMaterialSettings.isNoneTier()) Modifier
                        else Modifier.liquidGlassLayerBackdrop(
                            liquidGlassBackdrop,
                            // 采样源只在内容指纹变化或列表滚动中重录：逐帧录 → contentVersion++ →
                            // 顶栏玻璃重采样 → 整树再画 → 再录，页面临空也会按满帧重绘（切换形变时与形变抢 GPU）。
                            recordKey = recordContentKey,
                            mustRecord = recordWhileScrolling,
                        )
                    )
            ) {
                // 不 collect firstVisibleItemScrollOffset 写 state：会让滚动时整页每像素重组，而 listScrollY 未被读取。
                if (embedded) {
                    val currentOnScrollYChanged by rememberUpdatedState(onScrollYChanged)
                    LaunchedEffect(listState) {
                        // 与设置页左栏同式：index*8000+offset，越过首项后 offset 归零也不闪
                        snapshotFlow {
                            listState.firstVisibleItemIndex * 8_000 +
                                listState.firstVisibleItemScrollOffset
                        }.collect { offset -> currentOnScrollYChanged(offset) }
                    }
                }
                // Entry uses the current card's geometry without capturing the destination.
                // Keep one delivery per screen, including when later layouts move the card.
                val switchSnapshotDelivered = remember { intArrayOf(0) }
                LaunchedEffect(currentCardBounds) {
                    if (embedded) return@LaunchedEffect
                    if (switchSnapshotDelivered[0] != 0) return@LaunchedEffect
                    val bounds = currentCardBounds
                    if (bounds != null) {
                        // Entry only needs the destination geometry. Reveal the live card
                        // beneath the source morph instead of reading back a second full screen.
                        switchSnapshotDelivered[0] = 1
                        // Deliver the anchor even without a bitmap so entry can begin.
                        val adjustedBounds = androidx.compose.ui.geometry.Rect(
                            left = (bounds.left - contentRootX) / pageScale,
                            top = (bounds.top - contentRootY) / pageScale,
                            right = (bounds.right - contentRootX) / pageScale,
                            bottom = (bounds.bottom - contentRootY) / pageScale
                        )
                        onScreenReady(adjustedBounds)
                    }
                }
                // Once the first list layout is available, an offscreen card cannot
                // provide an entry anchor. Continue immediately rather than waiting 700 ms.
                LaunchedEffect(Unit) {
                    if (embedded) return@LaunchedEffect
                    snapshotFlow { listState.layoutInfo.viewportSize.height > 0 }.first { it }
                    withFrameNanos { }
                    if (currentCardBounds == null && switchSnapshotDelivered[0] == 0) {
                        switchSnapshotDelivered[0] = 1
                        onScreenReady(androidx.compose.ui.geometry.Rect.Zero)
                    }
                }
                Card(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NexioTheme.colorScheme.surface),
                    insideMargin = PaddingValues(0.dp),
                    colors = CardDefaults.defaultColors(
                        color = NexioTheme.colorScheme.surface,
                        contentColor = NexioTheme.colorScheme.onSurface
                    )
                ) {
                    // 未归入任何文件夹的课表；跟着课表列表与文件夹变化重算
                    val rootNames = remember(scheduleNames, folders) {
                        val grouped = folders.flatMap { it.schedules }.toSet()
                        scheduleNames.filter { it !in grouped }
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .scrollEdge(listState, scrollBehavior)
                            .scrollEndHaptic(
                                hapticFeedbackType = HapticFeedbackType.TextHandleMove
                            )
                            // 内嵌没有手机式折叠顶栏，折叠让位与 nestedScroll 会干扰列表滚动
                            .then(
                                if (embedded) Modifier
                                else Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                            ),
                        contentPadding = PaddingValues(
                            start = tabletHorizontalPadding,
                            end = tabletHorizontalPadding,
                            // 顶栏在本页 Scaffold 里，按「状态栏 + 顶栏高」算，不用 paddingValues
                            top = contentTopPadding ?: topBarContentTopPadding(scrollBehavior),
                            bottom = 60.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 根目录：文件夹（可原地展开）+ 未归档课表；文件夹内课表紧跟其文件夹卡片
                        folders.forEachIndexed { folderIndex, folder ->
                            // 文件夹卡片与它的课表放同一个 item：展开/收回时下方卡片跟着一起被推走。
                            // key 带序号：即便数据层出现重复 id，也不至于 LazyColumn 闪退。
                            item(key = "folder:${folder.id}#$folderIndex") {
                                Column(modifier = Modifier.animateItem(fadeInSpec = null)) {
                                    FolderItem(folder = folder, itemModifier = Modifier)
                                    CardExpand(
                                        visible = folder.id in expandedFolderIds,
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(top = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            val children =
                                                folder.schedules.filter { it in scheduleNames }
                                            CardExpand(visible = children.isEmpty()) {
                                                Text(
                                                    text = SwitchStr.folderEmpty(),
                                                    fontSize = 14.sp,
                                                    color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                                                    modifier = Modifier.padding(
                                                        start = 16.dp,
                                                        bottom = 4.dp
                                                    )
                                                )
                                            }
                                            CardExpand(visible = children.isNotEmpty()) {
                                                // 间距要落在内层 Column 上：外层 spacedBy 只作用于
                                                // CardExpand 整体，管不到它内部的多张子卡
                                                Column(
                                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    children.forEach { childName ->
                                                        ScheduleItem(
                                                            scheduleName = childName,
                                                            indent = true,
                                                            itemModifier = Modifier
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // 未归档课表：按添加时间顺序展示，不区分「当前/其他」，选中不重排
                        items(
                            count = rootNames.size,
                            key = { "root:${rootNames[it]}" }
                        ) { index ->
                            ScheduleItem(
                                scheduleName = rootNames[index],
                                indent = false,
                                itemModifier = Modifier.animateItem(fadeInSpec = null)
                            )
                        }
                    }
                }
            }
            OverlayDialog(
                title = SwitchStr.shareScheduleTitle(),
                summary = SwitchStr.shareConfirmSummary(shareConfirmScheduleName.orEmpty()),
                show = showShareConfirmDialog,
                liquidGlassBackdrop = dialogBackdrop,
                onDismissRequest = {
                    showShareConfirmDialog = false
                    shareConfirmScheduleName = null
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlatTextButton(
                        text = CommonStr.cancel(),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            showShareConfirmDialog = false
                            shareConfirmScheduleName = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FlatTextButton(
                        text = SwitchStr.confirmShare(),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            val name = shareConfirmScheduleName
                            showShareConfirmDialog = false
                            shareConfirmScheduleName = null
                            if (name != null) {
                                performShareSchedule(name)
                            }
                        },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            OverlayDialog(
                title = SwitchStr.newSchedule(),
                show = showAddDialog,
                liquidGlassBackdrop = dialogBackdrop,
                onDismissRequest = {
                    showAddDialog = false
                    newScheduleName = ""
                }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TextField(
                        value = newScheduleName,
                        onValueChange = { newScheduleName = it },
                        label = SwitchStr.scheduleNameLabel(),
                        modifier = Modifier.fillMaxWidth(),
                        requestFocus = showAddDialog
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showAddDialog = false
                                newScheduleName = ""
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            enabled = newScheduleName.isNotBlank(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                if (scheduleNames.contains(newScheduleName)) {
                                    showToast(SwitchStr.duplicateSchedule())
                                    return@FlatTextButton
                                }
                                val name = newScheduleName
                                showAddDialog = false
                                newScheduleName = ""
                                com.haooz.chedule.ui.utils.FeatureLog.switchSchedule("add", name)
                                scheduleNames = repository.addSchedule(name)
                                // 手动新建课表：自动新建默认专属时间配置（跟随课表名）
                                repository.createDefaultTimeConfigForSchedule(name)
                                currentScheduleId = name
                                repository.switchToSchedule(name)
                                onScheduleChanged()
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            OverlayDialog(
                title = SwitchStr.editSchedule(),
                show = showEditDialog,
                liquidGlassBackdrop = dialogBackdrop,
                onDismissRequest = {
                    showEditDialog = false
                    editScheduleName = ""
                }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TextField(
                        value = editScheduleName,
                        onValueChange = { editScheduleName = it },
                        label = SwitchStr.scheduleNameLabel(),
                        modifier = Modifier.fillMaxWidth(),
                        requestFocus = showEditDialog
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showEditDialog = false
                                editScheduleName = ""
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                if (editScheduleName.isBlank()) {
                                    showToast(SwitchStr.nameRequired())
                                    return@FlatTextButton
                                }
                                if (editScheduleName == editingScheduleName) {
                                    showEditDialog = false
                                    editScheduleName = ""
                                    return@FlatTextButton
                                }
                                if (scheduleNames.contains(editScheduleName)) {
                                    showToast(SwitchStr.duplicateSchedule())
                                    return@FlatTextButton
                                }
                                val oldName = editingScheduleName
                                val newName = editScheduleName
                                com.haooz.chedule.ui.utils.FeatureLog.switchSchedule("rename", "$oldName->$newName")
                                val wasChecked = oldName in selectedSchedules
                                showEditDialog = false
                                editScheduleName = ""
                                scheduleNames = repository.renameSchedule(oldName, newName)
                                folders = repository.getScheduleFolders()
                                selectedSchedules = if (wasChecked) setOf(newName) else selectedSchedules - oldName
                                if (currentScheduleId == oldName) {
                                    currentScheduleId = newName
                                    repository.switchToSchedule(newName)
                                }
                                onScheduleChanged()
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            val deleteFolderCount = selectedFolders.size
            val deleteScheduleCount = selectedSchedules.size
            val deleteDialogTitle = when {
                deleteFolderCount > 0 && deleteScheduleCount > 0 -> SwitchStr.deleteSchedulesAndFolders()
                deleteFolderCount > 0 -> SwitchStr.disbandFolder()
                else -> SwitchStr.deleteSchedule()
            }
            val deleteDialogText = when {
                deleteFolderCount > 0 && deleteScheduleCount > 0 ->
                    SwitchStr.deleteMixedConfirm(deleteScheduleCount, deleteFolderCount)
                deleteFolderCount > 0 ->
                    SwitchStr.disbandOnlyConfirm()
                else -> SwitchStr.deleteSchedulesConfirm()
            }
            OverlayDialog(
                title = deleteDialogTitle,
                show = showDeleteDialog,
                liquidGlassBackdrop = dialogBackdrop,
                onDismissRequest = { showDeleteDialog = false }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = deleteDialogText,
                        style = NexioTheme.textStyles.body1,
                        color = NexioTheme.colorScheme.onSurface,
                        // 父 Column 居中摆位：选定项变化会换整段文案，按中心收放才不会先贴左边
                        textAlign = TextAlign.Center,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showDeleteDialog = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlatTextButton(
                            text = if (deleteScheduleCount > 0) CommonStr.delete() else SwitchStr.disband(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                val selectedNames = selectedSchedules.toList()
                                val folderIds = selectedFolders.toList()
                                com.haooz.chedule.ui.utils.FeatureLog.switchSchedule(
                                    "delete", selectedNames.joinToString()
                                )
                                showDeleteDialog = false
                                exitEditMode()
                                // 先解散文件夹：课表回到根目录再删，避免删完留下空壳文件夹
                                if (folderIds.isNotEmpty()) {
                                    folderIds.forEach { id -> folders = repository.disbandScheduleFolder(id) }
                                }
                                scope.launch {
                                    selectedNames.forEach { name ->
                                        deletingScheduleName = name
                                        delay(300.milliseconds)
                                        scheduleNames = repository.deleteSchedule(name)
                                        if (currentScheduleId == name && scheduleNames.isNotEmpty()) {
                                            currentScheduleId = scheduleNames.first()
                                            repository.switchToSchedule(currentScheduleId)
                                        }
                                    }
                                    deletingScheduleName = null
                                    folders = repository.getScheduleFolders()
                                    if (selectedNames.isNotEmpty()) onScheduleChanged()
                                }
                            },
                            textColor = ComposeColor(0xFFF44336),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            OverlayDialog(
                title = SwitchStr.newFolder(),
                show = showAddFolderDialog,
                liquidGlassBackdrop = dialogBackdrop,
                onDismissRequest = {
                    showAddFolderDialog = false
                    newFolderName = ""
                }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        label = SwitchStr.folderNameLabel(),
                        modifier = Modifier.fillMaxWidth(),
                        requestFocus = showAddFolderDialog
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showAddFolderDialog = false
                                newFolderName = ""
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            enabled = newFolderName.isNotBlank(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                if (folders.any { it.name == newFolderName }) {
                                    showToast(SwitchStr.duplicateFolder())
                                    return@FlatTextButton
                                }
                                val name = newFolderName
                                com.haooz.chedule.ui.utils.FeatureLog.switchSchedule("add_folder", name)
                                val created = repository.addScheduleFolder(name)
                                folders = created
                                // 刚建的文件夹直接展开，方便接着往里搬课表
                                created.lastOrNull()?.id
                                    ?.let { expandedFolderIds = expandedFolderIds + it }
                                showAddFolderDialog = false
                                newFolderName = ""
                                exitEditMode()
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            OverlayDialog(
                title = SwitchStr.renameFolder(),
                show = showEditFolderDialog,
                liquidGlassBackdrop = dialogBackdrop,
                onDismissRequest = {
                    showEditFolderDialog = false
                    editFolderName = ""
                }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TextField(
                        value = editFolderName,
                        onValueChange = { editFolderName = it },
                        label = SwitchStr.folderNameLabel(),
                        modifier = Modifier.fillMaxWidth(),
                        requestFocus = showEditFolderDialog
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showEditFolderDialog = false
                                editFolderName = ""
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            enabled = editFolderName.isNotBlank(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                if (editFolderName == (folders.find { it.id == editingFolderId }?.name ?: "")) {
                                    showEditFolderDialog = false
                                    editFolderName = ""
                                    return@FlatTextButton
                                }
                                if (folders.any { it.name == editFolderName && it.id != editingFolderId }) {
                                    showToast(SwitchStr.duplicateFolder())
                                    return@FlatTextButton
                                }
                                com.haooz.chedule.ui.utils.FeatureLog.switchSchedule(
                                    "rename_folder", editFolderName
                                )
                                folders = repository.renameScheduleFolder(editingFolderId, editFolderName)
                                showEditFolderDialog = false
                                editFolderName = ""
                                exitEditMode()
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            OverlayDialog(
                title = SwitchStr.moveTo(),
                summary = SwitchStr.moveSelectedCount(selectedSchedules.size),
                show = showMoveDialog,
                liquidGlassBackdrop = dialogBackdrop,
                onDismissRequest = { showMoveDialog = false }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoveTargetRow(
                        title = SwitchStr.allSchedules(),
                        subtitle = SwitchStr.moveToRoot(),
                        icon = NexioIcons.MoveFile,
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            showMoveDialog = false
                            folders = repository.moveSchedulesToFolder(selectedSchedules.toList(), null)
                            exitEditMode()
                        }
                    )
                    folders.forEach { folder ->
                        MoveTargetRow(
                            title = folder.name.orDefaultName(SwitchStr.defaultFolderName),
                            subtitle = SwitchStr.scheduleCountN(folder.schedules.size),
                            icon = NexioIcons.Folder,
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showMoveDialog = false
                                folders = repository.moveSchedulesToFolder(
                                    selectedSchedules.toList(),
                                    folder.id
                                )
                                expandedFolderIds = expandedFolderIds + folder.id
                                exitEditMode()
                            }
                        )
                    }
                }
            }
        }
        }

        // 预览层：标准路由式转场（底层压暗 + 栈顶右侧滑入）
        val target = previewTarget
        if (target != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val p = previewProgress.value
                        if (p > 0f) drawRect(Color.Black.copy(alpha = NAV_BG_DIM * p))
                    },
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height) {
                            val p = previewProgress.value
                            placeable.place(
                                ((1f - p) * placeable.width).roundToInt(),
                                0,
                            )
                        }
                    }
                    .clipDuringTransition(previewClipShape) {
                        val p = previewProgress.value
                        p > 0f && p < 1f
                    },
            ) {
                SemesterSchedulePreviewScreen(
                    scheduleName = target.name,
                    courses = target.courses,
                    morningSections = target.sections.first,
                    afternoonSections = target.sections.second,
                    eveningSections = target.sections.third,
                    onBack = { closePreview() },
                    onSaveImage = onSaveScheduleImage,
                )
            }
        }
    }
}

/** 切换页的课表卡片：编辑模式下变复选框行；indent 表示它挂在文件夹里 */
@Composable
private fun ScheduleCardRow(
    scheduleName: String,
    summary: String,
    isCurrent: Boolean,
    isEditMode: Boolean,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isDeleting: Boolean,
    indent: Boolean,
    itemModifier: Modifier,
    onBoundsChanged: (androidx.compose.ui.geometry.Rect) -> Unit,
    onClick: () -> Unit,
    onPreview: (() -> Unit)? = null,
    onLongClick: () -> Unit
) {
    // 入场/退场统一走 CardRevealSpec；当前课表不参与入场动画，与进场形变锚点对齐
    val cardReveal = rememberCardRevealState(visible = !isDeleting, animateEnter = !isCurrent)
    Card(
        modifier = itemModifier
            .fillMaxWidth()
            .then(if (indent) Modifier.padding(start = 14.dp) else Modifier)
            .cardRevealLayer(cardReveal)
            .onGloballyPositioned { coordinates ->
                val position =
                    coordinates.localToRoot(androidx.compose.ui.geometry.Offset.Zero)
                val size = coordinates.size
                onBoundsChanged(
                    androidx.compose.ui.geometry.Rect(
                        left = position.x,
                        top = position.y,
                        right = position.x + size.width,
                        bottom = position.y + size.height
                    )
                )
            },
        insideMargin = PaddingValues(0.dp)
    ) {
        if (isEditMode) {
            CheckboxPreference(
                title = scheduleName,
                summary = summary,
                checked = checked,
                onCheckedChange = onCheckedChange,
                checkboxLocation = CheckboxLocation.End
            )
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                showIndication = false,
                insideMargin = PaddingValues(
                    horizontal = 16.dp,
                    vertical = 16.dp
                ),
                pressFeedbackType = PressFeedbackType.None,
                onClick = onClick,
                onLongPress = onLongClick
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = scheduleName,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = NexioTheme.colorScheme.onSurface
                        )
                        if (summary.isNotEmpty()) {
                            Text(
                                text = summary,
                                fontSize = 14.sp,
                                color = NexioTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                    if (isCurrent) {
                        Icon(
                            imageVector = NexioIcons.Basic.Check,
                            contentDescription = SwitchStr.currentSchedule(),
                            tint = NexioTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (onPreview != null) {
                        // 预览入口：点它只打开学期课表预览，不切换课表
                        // 固定放在行尾，当前课表的对勾在它左侧，按钮位置不随勾选变化
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onPreview),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = NexioIcons.Show,
                                contentDescription = SwitchStr.preview(),
                                tint = NexioTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 文件夹卡片：点击原地展开/折叠里面的课表 */
@Composable
private fun FolderCardRow(
    folderName: String,
    scheduleCount: Int,
    expanded: Boolean,
    isEditMode: Boolean,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    itemModifier: Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val cardReveal = rememberCardRevealState()
    // 与展开/收回的高度动画同一条曲线同一时长，箭头和列表移动才是连贯的
    val expandRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else -90f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "folderExpandRotation"
    )
    Card(
        modifier = itemModifier
            .fillMaxWidth()
            .cardRevealLayer(cardReveal),
        insideMargin = PaddingValues(0.dp)
    ) {
        if (isEditMode) {
            // 编辑模式下仍保留左侧文件夹图标，右侧放复选框（点整行即可切换选中）
            Card(
                modifier = Modifier.fillMaxWidth(),
                showIndication = true,
                insideMargin = PaddingValues(
                    horizontal = 16.dp,
                    vertical = 14.dp
                ),
                pressFeedbackType = PressFeedbackType.None,
                onClick = { onCheckedChange(!checked) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = NexioIcons.FolderFill,
                        contentDescription = SwitchStr.folder(),
                        tint = NexioTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folderName,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = NexioTheme.colorScheme.onSurface
                        )
                        Text(
                            text = SwitchStr.scheduleCountN(scheduleCount),
                            fontSize = 14.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                    Checkbox(
                        state = if (checked) ToggleableState.On else ToggleableState.Off,
                        onClick = { onCheckedChange(!checked) }
                    )
                }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                showIndication = true,
                insideMargin = PaddingValues(
                    horizontal = 16.dp,
                    vertical = 14.dp
                ),
                pressFeedbackType = PressFeedbackType.None,
                onClick = onClick,
                onLongPress = onLongClick
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (expanded) NexioIcons.FolderFill else NexioIcons.Folder,
                        contentDescription = SwitchStr.folder(),
                        tint = NexioTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folderName,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = NexioTheme.colorScheme.onSurface
                        )
                        Text(
                            text = SwitchStr.scheduleCountN(scheduleCount),
                            fontSize = 14.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                    Icon(
                        imageVector = NexioIcons.ChevronForward,
                        contentDescription = null,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = expandRotation },
                        tint = NexioTheme.colorScheme.onSurfaceVariantActions
                    )
                }
            }
        }
    }
}

/** 「移动到」弹窗里的目标行 */
@Composable
private fun MoveTargetRow(
    title: String,
    subtitle: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        showIndication = true,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        colors = overlayCardColors(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = NexioTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = NexioTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrEmpty()) {
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        color = NexioTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            }
        }
    }
}

/**
 * 底栏滑动选择的单项登记：松手时要执行的动作 + 是否可用。
 * 不登记位置区间 —— 条目都是 `weight(1f)` 等宽格，命中由手势侧按格下标换算。
 */
private class BottomBarItemEntry {
    var enabled = true
    var action: (() -> Unit)? = null
}

/**
 * 底栏滑动选择状态，与 `MorphDropdownMenu` 的跟手滑选同款单一状态设计：
 * 按下即命中 → 逐帧改命中 → 松手执行；点按 = 滑动距离为 0 的滑选，共用同一条路径。
 * 因此条目上不能再挂 detectTapGestures/clickable：两个手势状态互相抢事件会跳状态
 * （无障碍改走 semantics onClick）。
 */
private class BottomBarDragSelectState {
    /** 按格下标登记；map 而非 list：下标由调用方显式给，不依赖组合顺序 */
    private val entries = mutableMapOf<Int, BottomBarItemEntry>()

    /** 当前命中项；null = 松手不执行（禁用项 / 落在条目之外的 padding 区） */
    var selected by mutableStateOf<BottomBarItemEntry?>(null)
        private set

    /** 参与换算的条目数（= 内容区格数） */
    val itemCount: Int get() = entries.size
    fun register(index: Int, entry: BottomBarItemEntry) {
        entries[index] = entry
    }
    fun unregister(index: Int, entry: BottomBarItemEntry) {
        if (entries[index] === entry) entries.remove(index)
        if (selected === entry) selected = null
    }
    fun hitTest(index: Int): BottomBarItemEntry? {
        val hit = entries[index]?.takeIf { it.enabled }
        selected = hit
        return hit
    }
    fun clear() {
        selected = null
    }
}

@Composable
private fun RowScope.BottomBarItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    state: BottomBarDragSelectState,
    index: Int,
    onClick: () -> Unit
) {
    val entry = remember { BottomBarItemEntry() }
    DisposableEffect(state, entry, index) {
        state.register(index, entry)
        onDispose { state.unregister(index, entry) }
    }
    // 每次重组刷新，拿不到最新 onClick / enabled 的话会执行旧闭包
    SideEffect {
        entry.action = onClick
        entry.enabled = enabled
    }
    // 命中即按压：点按与滑选是同一条路径，pressAlpha 的弹簧负责进出过渡
    val isPressed = state.selected === entry
    val pressAlpha by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(150),
        label = "pressAlpha"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) DefaultSinkScale else 1f,
        animationSpec = tween(150),
        label = "pressScale"
    )
    val pressTint = if (isAppDarkTheme()) ComposeColor.White else ComposeColor.Black
    val pressTintAlpha = if (isAppDarkTheme()) 0.1f else 0.06f
    Column(
        modifier = Modifier
            // 条目自己不挂手势（见 BottomBarDragSelectState）：点按与滑选统一由胶囊上的
            // 总手势处理，这里只补无障碍语义。semantics onClick 不产生手势、不抢事件。
            .semantics {
                role = Role.Button
                onSemanticsClick(label = label) {
                    if (enabled) onClick()
                    true
                }
            }
            .drawWithContent {
                if (pressAlpha > 0f) {
                    val extraWidth = 3.dp.toPx()
                    val overlayWidth = size.width + extraWidth * 2
                    val overlayHeight = size.height
                    val capsule = ContinuousCapsule()
                    val outline = capsule.createOutline(
                        Size(overlayWidth, overlayHeight),
                        layoutDirection,
                        this
                    )
                    val path = androidx.compose.ui.graphics.Path().apply {
                        when (outline) {
                            is androidx.compose.ui.graphics.Outline.Generic -> addPath(outline.path)
                            is androidx.compose.ui.graphics.Outline.Rounded -> addRoundRect(outline.roundRect)
                            is androidx.compose.ui.graphics.Outline.Rectangle -> addRect(outline.rect)
                        }
                    }
                    val centerX = size.width / 2f + extraWidth
                    val centerY = size.height / 2f
                    path.transform(androidx.compose.ui.graphics.Matrix().apply {
                        translate(-extraWidth, 0f)
                        translate(centerX, centerY)
                        scale(pressScale, pressScale, 0f)
                        translate(-centerX, -centerY)
                    })
                    drawPath(
                        path = path,
                        color = pressTint.copy(alpha = pressTintAlpha * pressAlpha)
                    )
                }
                drawContent()
            }
            .clip(ContinuousCapsule())
            .fillMaxHeight()
            .weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) NexioTheme.colorScheme.onSurface else NexioTheme.colorScheme.onSurface.copy(
                alpha = 0.38f
            ),
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = if (enabled) NexioTheme.colorScheme.onSurface else NexioTheme.colorScheme.onSurface.copy(
                alpha = 0.38f
            ),
            textAlign = TextAlign.Center,
        )
    }
}
