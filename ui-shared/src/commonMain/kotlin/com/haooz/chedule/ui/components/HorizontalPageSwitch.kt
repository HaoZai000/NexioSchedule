package com.haooz.chedule.ui.components

import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import com.haooz.chedule.ui.utils.skipDrawWhen
import kotlin.math.abs

/**
 * 新页入窗时的分帧组合时钟；null = 这页已在窗口内，保持一次性组合。
 *
 * 值从 0 逐帧递增到 [PageMountStages]，页内各自按阈值放行。只给首帧离锚点较远、
 * 一定在屏外的页挂——相邻页随时可能被拖进视野，必须一次组合完。
 */
internal val LocalPageMountStage = staticCompositionLocalOf<State<Int>?> { null }

/** 内层横向 Pager 的可滑动区域（root 坐标）；外层翻日手势要跳过这块区域。 */
class NestedHorizontalPagerBoundsState {
    var bounds by mutableStateOf<Rect?>(null)
        internal set
}

val LocalNestedHorizontalPagerBounds = compositionLocalOf { NestedHorizontalPagerBoundsState() }

/** 新页组合摊开的帧数：骨架之外的分批次数。 */
internal const val PageMountStages = 4

/**
 * 横向平铺 [pageCount] 页；切页只做位移，窗口内页常驻。
 *
 * @param swipeEnabled 是否允许手指左右拖动切页
 * @param onGestureStart 手指横向接管页面
 * @param onGestureEnd 松手落点页
 */
@Composable
fun HorizontalPageSwitch(
    state: PageSwitchState,
    pageCount: Int,
    modifier: Modifier = Modifier,
    swipeEnabled: Boolean = true,
    beyondPageCount: Int = 1,
    /**
     * 组合窗口的锚点；null = 跟随当前页。
     *
     * 传入稳定锚点后，窗口不会在拖动过半时跟着 currentPage 跳变：翻页全程只有已经
     * 组合好的页参与绘制，新页会在松手停稳后由调用方自己把锚点挪过去。
     */
    windowAnchor: (() -> Int)? = null,
    /** 被别的交互占用的指针（长按拖课的那根）：翻页要跳过它，但其余手指照常可用。 */
    blockedPointerId: () -> PointerId? = { null },
    /**
     * 拖课浮层占住第一根指针时，第二只手的纵向位移旁路喂给页内滚动容器。
     * 只有周 pager 传：`verticalScroll` 的 `awaitEachGesture` 要等所有手指抬起，
     * 第一根一直按着时第二只手的事件没人处理，故把其纵向位移旁路给页内滚动。
     */
    onVerticalScroll: ((Float) -> Unit)? = null,
    onGestureStart: () -> Unit = {},
    onGestureEnd: (Int) -> Unit = {},
    content: @Composable (Int) -> Unit,
) {
    state.pageCount = pageCount.coerceAtLeast(1)
    val nestedBounds = LocalNestedHorizontalPagerBounds.current

    // 页数收口
    LaunchedEffect(state.pageCount) {
        if (!state.dragging && state.position.value > state.last) state.snapTo(state.lastPage)
    }

    val switchCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    BoxWithConstraints(
        modifier.clipToBounds().onGloballyPositioned { switchCoords[0] = it }
    ) {
        val pageWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val pos: () -> Float = { state.visual }
        // 回调每帧取最新：pointerInput 的 key 只有 state / pageWidthPx，不能把 lambda 塞进 key
        val latestVerticalScroll = rememberUpdatedState(onVerticalScroll)
        val dragModifier = if (!swipeEnabled) {
        Modifier
    } else {
        Modifier.horizontalPageDragGesture(
            state = state,
            pageWidthPx = pageWidthPx,
            blockedPointerId = blockedPointerId,
            nestedBounds = nestedBounds,
            switchCoords = switchCoords,
            verticalScrollSink = latestVerticalScroll,
            onGestureStart = onGestureStart,
            onGestureEnd = onGestureEnd,
        )
    }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(dragModifier)
                // 位置在绘制期读
                .graphicsLayer { translationX = -pos() * pageWidthPx },
        ) {
            Pages(
                state = state,
                pageCount = pageCount.coerceAtLeast(1),
                beyond = beyondPageCount.coerceAtLeast(0),
                windowAnchor = windowAnchor,
                content = content,
            )
        }
    }
}

/** 横向翻页手势：每帧挑一根未被其它交互占用的按下指针，避免 draggable 锁死首根指针导致多指时无法翻页。 */
private fun Modifier.horizontalPageDragGesture(
    state: PageSwitchState,
    pageWidthPx: Float,
    blockedPointerId: () -> PointerId?,
    nestedBounds: NestedHorizontalPagerBoundsState,
    switchCoords: Array<LayoutCoordinates?>,
    verticalScrollSink: State<((Float) -> Unit)?>,
    onGestureStart: () -> Unit,
    onGestureEnd: (Int) -> Unit,
): Modifier = pointerInput(state, pageWidthPx) {
    awaitPointerEventScope {
        val slop = viewConfiguration.touchSlop
        var pointer: PointerId? = null
        var downX = 0f
        var downY = 0f
        var lastX = 0f
        var lastY = 0f
        var lastT = 0L
        var velocity = 0f
        var dragging = false
        // 本次手势一旦纵向滚动就锁死为纵向：否则「先上滑再下滑」时，
        // totalY 回到起点附近会让 |dx| > |dy| 成立，翻页把正在下滑的手势抢走。
        var verticalClaimed = false

        fun finish() {
            if (dragging) onGestureEnd(state.release(-velocity / pageWidthPx, pageWidthPx))
            dragging = false
            pointer = null
            velocity = 0f
            verticalClaimed = false
        }

    // 助手卡里的横向 Pager 区域交给内层自己处理，外层不抢这根手指
    fun PointerInputChange.inNestedPager(): Boolean {
        val bounds = nestedBounds.bounds ?: return false
        val origin = switchCoords[0]?.positionInRoot() ?: return false
        val rootX = position.x + origin.x
        val rootY = position.y + origin.y
        return rootX >= bounds.left && rootX <= bounds.right &&
            rootY >= bounds.top && rootY <= bounds.bottom
    }

    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        val blocked = blockedPointerId()
        // 还没起拖时，新按下的手指优先：按住卡片那只手不动、另一只手翻周。
        if (!dragging && event.changes.any {
                it.changedToDown() && it.id != blocked && !it.isConsumed && it.id != pointer &&
                    !it.inNestedPager()
            }
        ) {
            pointer = null
        }
        val change = if (pointer == null) {
            event.changes.firstOrNull {
                it.id != blocked && it.pressed && !it.isConsumed && !it.inNestedPager()
            }
        } else {
            event.changes.firstOrNull { it.id == pointer }
        }
            // 已跟的那根被别的交互接管（长按拖课）或被消费：放手，下一帧改挑另一根手指
            if (change != null && (change.id == blocked || change.isConsumed)) {
                finish()
                continue
            }
            if (change == null) {
                finish()
                continue
            }
            if (pointer == null) {
                pointer = change.id
                downX = change.position.x
                downY = change.position.y
                lastX = downX
                lastY = downY
                lastT = change.uptimeMillis
                velocity = 0f
                verticalClaimed = false
            }
            if (!change.pressed) {
                finish()
                continue
            }
            val totalX = change.position.x - downX
            val totalY = change.position.y - downY
            val dy = change.position.y - lastY
            lastY = change.position.y
            if (!dragging) {
                // 纵向主导时整段留给 verticalScroll，不抢上下滑
                if (!verticalClaimed && abs(totalX) > slop && abs(totalX) > abs(totalY) * 1.2f) {
                    dragging = true
                    state.beginDrag()
                    onGestureStart()
                    state.dragBy(-totalX / pageWidthPx)
                    lastX = change.position.x
                    lastT = change.uptimeMillis
                } else if (
                    blocked != null && change.id != blocked &&
                    verticalScrollSink.value != null &&
                    abs(totalY) > slop && abs(totalY) >= abs(totalX)
                ) {
                    // 一只手按住拖课浮层不放 ⇒ 页内 verticalScroll 的 awaitEachGesture
                    // 卡在 awaitAllPointersUp()，第二只手的滚动事件没人处理。
                    // 这里直接把逐帧纵向位移喂给共享 ScrollState；consume 掉是为了
                    // 万一页内手势协程恢复，不会同一根手指滚两遍。
                    verticalScrollSink.value?.invoke(dy)
                    change.consume()
                } else if (blocked == null && abs(totalY) > slop) {
                    // 纵向滚动已接管本次手势，之后就算手指拐回来也不翻页
                    verticalClaimed = true
                }
            } else {
                val dx = change.position.x - lastX
                val dt = (change.uptimeMillis - lastT).coerceAtLeast(1L)
                velocity = dx / dt * 1000f
                state.dragBy(-dx / pageWidthPx)
                lastX = change.position.x
                lastT = change.uptimeMillis
                change.consume()
            }
        }
    }
}

/**
 * 顶栏区域的手势
 *
 * @param state 被驱动的翻页状态；null（平板 / 班次）时只拦纵向
 * @param onGestureEnd 松手落点页
 */
@Composable
fun Modifier.topBarPageDrag(
    state: PageSwitchState?,
    onGestureEnd: (Int) -> Unit = {},
): Modifier {
    val latestState = rememberUpdatedState(state)
    val latestEnd = rememberUpdatedState(onGestureEnd)
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    // 一页的宽度 = 屏幕宽，不是这个节点自己的宽：顶栏是满宽，但「更多」那颗按钮只有 42dp，
    // 用节点宽当分母会把位移放大十几倍
    val pageWidthPx = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toFloat().coerceAtLeast(1f)
    }
    return this
        .onGloballyPositioned { coords[0] = it }
        .pointerInput(Unit) {
            fun rootOf(offset: Offset): Offset {
                val c = coords[0]
                return if (c != null && c.isAttached) c.localToRoot(offset) else offset
            }
            awaitPointerEventScope {
                val slop = viewConfiguration.touchSlop
                while (true) {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    val downRoot = rootOf(down.position)
                    var dragging = false
                    var blocking = false
                    var lastX = downRoot.x
                    var lastT = down.uptimeMillis
                    var velocity = 0f
                    val widthPx = pageWidthPx

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val p = rootOf(change.position)
                        val totalX = p.x - downRoot.x
                        val totalY = p.y - downRoot.y
                        if (!dragging && !blocking) {
                            val target = latestState.value
                            if (target != null && abs(totalX) > slop && abs(totalX) > abs(totalY) * 1.2f) {
                                dragging = true
                                target.beginDrag()
                                // 判定前累计的位移一次性补上，页面不会落后手指一截
                                target.dragBy(-totalX / widthPx)
                                lastX = p.x
                                lastT = change.uptimeMillis
                                change.consume()
                            } else if (abs(totalY) > slop) {
                                // 纵向滚动已接管本次手势，之后就算手指拐回来也不翻页
                                blocking = true
                                change.consume()
                            }
                        } else if (dragging) {
                            val dx = p.x - lastX
                            val dt = (change.uptimeMillis - lastT).coerceAtLeast(1L)
                            velocity = dx / dt * 1000f
                            latestState.value?.dragBy(-dx / widthPx)
                            lastX = p.x
                            lastT = change.uptimeMillis
                            change.consume()
                        } else {
                            change.consume()
                        }
                    }
                    if (dragging) {
                        val target = latestState.value
                        if (target != null) {
                            latestEnd.value(target.release(-velocity / widthPx, widthPx))
                        }
                    }
                }
            }
        }
}

/** 窗口内的页按屏宽并排摆放，坐标用绝对页号。 */
@Composable
private fun Pages(
    state: PageSwitchState,
    pageCount: Int,
    beyond: Int,
    windowAnchor: (() -> Int)?,
    content: @Composable (Int) -> Unit,
) {
    val lastPage = (pageCount - 1).coerceAtLeast(0)
    // 单次翻页保留原窗口。连翻或借位交接跨出窗口时，同一帧就得补齐可见页，不能等协程追上。
    val anchor by remember(state, windowAnchor, beyond, lastPage) {
        derivedStateOf {
            // 今日与课表等小窗口已包含全部页面，越过中点时无需重新计算槽位。
            if (beyond >= lastPage) return@derivedStateOf 0
            val preferred = windowAnchor?.invoke()
            val center = if (preferred == null || beyond == 0) {
                state.currentPage
            } else {
                val delta = state.visual - preferred
                // 连翻时按跨过的整页数推进，不在第二天过半时又挂一个邻页。
                if (abs(delta) <= beyond) preferred else preferred + delta.toInt()
            }
            center.coerceIn(0, lastPage)
        }
    }
    val first = (anchor - beyond).coerceAtLeast(0)
    val lastVisible = (anchor + beyond).coerceAtMost(lastPage)
    Layout(
        content = {
            for (index in first..lastVisible) {
                // key 用绝对页号
                key(index) {
                    // 独立 composable：锚点移位时已挂着的页参数不变，可跳过、不跟着重组
                    PageSlot(state = state, index = index, content = content)
                }
            }
        },
    ) { measurables, constraints ->
        val pageWidth = constraints.maxWidth
        // 高度不受限：按内容最高页取容器高；固定高度：每页整屏
        val unboundedHeight = constraints.maxHeight == Constraints.Infinity
        val placeables = measurables.map {
            if (unboundedHeight) {
                it.measure(Constraints(minWidth = pageWidth, maxWidth = pageWidth))
            } else {
                it.measure(Constraints.fixed(pageWidth, constraints.maxHeight))
            }
        }
        val h = if (unboundedHeight) {
            placeables.maxOfOrNull { it.height } ?: 0
        } else {
            constraints.maxHeight
        }
        layout(pageWidth, h) {
            placeables.forEachIndexed { i, placeable ->
                placeable.place((first + i) * pageWidth, 0)
            }
        }
    }
}

/** 单页槽位：只决定首帧分帧与否和屏外跳过绘制，锚点变化不使其重组。 */
@Composable
private fun PageSlot(
    state: PageSwitchState,
    index: Int,
    content: @Composable (Int) -> Unit,
) {
    // 首次入窗且在屏外（含锚点移位补挂的邻页）：分帧组合，避免整页挤进一帧；
    // 不观察 state.visual，避免订阅位置导致每帧重组
    val staged = remember {
        Snapshot.withoutReadObservation { abs(index - state.visual) >= 1f }
    }
    // 只在进出视口时使绘制失效，连续位移交给父图层；否则邻页的采样层也会跟着重录。
    val offscreen by remember(state, index) {
        derivedStateOf { abs(index - state.visual) >= 1f }
    }
    // 一页 = 一个 measurable
    Box(Modifier.fillMaxSize().skipDrawWhen { offscreen }) {
        if (staged) StagedPageMount { content(index) } else content(index)
    }
}

/** 屏外预挂页分批放行：不在 [StagedPageMount] 时钟里（正常页）立即组合。 */
@Composable
internal fun PageMountGate(threshold: Int, content: @Composable () -> Unit) {
    val stage = LocalPageMountStage.current
    if (stage != null) {
        val released by remember(stage, threshold) {
            derivedStateOf { stage.value >= threshold }
        }
        if (!released) return
    }
    content()
}

/**
 * 新页入窗：先组骨架，随后每帧放行一批，把整页组合摊到 [PageMountStages] + 1 帧。
 *
 * 时钟只往下传，页内用它决定各自何时挂载；页在屏外，晚几帧补齐看不见。
 */
@Composable
private fun StagedPageMount(content: @Composable () -> Unit) {
    val stage = remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (stage.intValue < PageMountStages) {
            withFrameNanos { }
            stage.intValue++
        }
    }
    CompositionLocalProvider(LocalPageMountStage provides stage) { content() }
}
