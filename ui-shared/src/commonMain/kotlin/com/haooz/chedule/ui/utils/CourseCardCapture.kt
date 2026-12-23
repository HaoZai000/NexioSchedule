/**
 * 课程卡截图：源卡片按需把自身内容录进独立图层，展开动画据此做逐卡形变。
 *
 * 所有矩形统一使用根布局坐标；只有真正展开时才录制像素。
 */
package com.haooz.chedule.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/** course.id -> 该课程在组合树中的所有卡片实例。 */
typealias CourseCardCaptureRegistry = MutableMap<String, MutableList<CourseCardCapture>>

val LocalCourseCardCaptures =
    compositionLocalOf<CourseCardCaptureRegistry> { mutableStateMapOf() }

@Composable
fun rememberCourseCardCaptures(): CourseCardCaptureRegistry = remember { mutableStateMapOf() }

/** 卡片所属界面：同一课程的截图按来源区分，避免跨页混用。 */
enum class CourseCardSource {
    Schedule,
    Today,
    ExpandStage,
}

/** 源卡片所在页面的作用域 */
@Immutable
data class CourseCardCaptureScope(
    val source: CourseCardSource,
    val page: Int,
    val detail: Int = 0,
)

/** 某个页面作用域中的一张源卡 */
@Immutable
data class CourseCardSourceKey(
    val scope: CourseCardCaptureScope,
    val id: String,
)

/** 当前页面内的卡片作用域；页面在根组合处提供，卡片在 [rememberCourseCardCapture] 时登记。 */
val LocalCourseCardCaptureScope = staticCompositionLocalOf<CourseCardCaptureScope?> { null }

/** 课表周页的源卡作用域：物理页 + 实际周次，避免借位页/相邻页串在一起。 */
fun scheduleCourseCardScope(physicalPage: Int, week: Int): CourseCardCaptureScope =
    CourseCardCaptureScope(CourseCardSource.Schedule, physicalPage, week)

/** 今日日页的源卡作用域：物理页 + 日期。 */
fun todayCourseCardScope(physicalPage: Int, epochDay: Int): CourseCardCaptureScope =
    CourseCardCaptureScope(CourseCardSource.Today, physicalPage, epochDay)

/** 源卡片的一张完整截图，[rect] 为根布局坐标。 */
@Stable
class CourseCardShot(
    val bitmap: ImageBitmap,
    val rect: Rect,
) {
    val srcOffset: IntOffset = IntOffset.Zero
    val srcSize: IntSize get() = IntSize(bitmap.width, bitmap.height)
}

@Stable
class CourseCardCapture(
    val layer: GraphicsLayer,
    val source: CourseCardSource,
    val scope: CourseCardCaptureScope? = null,
) {
    /** 最近一次布局位置（根坐标）；滑出屏幕 / 节点回收后作为兜底。 */
    var rect: Rect = Rect.Zero

    /** 最近一次仍与屏幕相交的位置，滑出屏幕时用它把落点停在屏幕边缘。 */
    private var lastVisibleRect: Rect = Rect.Zero

    /** 当前挂载中的布局坐标；翻页与滚动可能是图层平移，必须现算而不是只信回调缓存的 rect。 */
    private var coordinates: LayoutCoordinates? = null

    val requestToken = mutableIntStateOf(0)
    var recordedToken = 0
        private set

    val needsRecording: Boolean get() = requestToken.intValue > recordedToken

    fun markRecorded() {
        recordedToken = requestToken.intValue
    }

    internal fun updateCoordinates(coords: LayoutCoordinates) {
        coordinates = coords
        rect = coords.rootRect()
    }

    internal fun detach() {
        coordinates = null
    }

    /** 当前实时矩形（根坐标） */
    fun boundsInRoot(viewport: Rect? = null): Rect? {
        val coords = coordinates
        if (coords != null && coords.isAttached) {
            val live = coords.rootRect()
            if (live.isUsable()) {
                rect = live
                if (viewport == null) return live
                if (live.overlaps(viewport)) {
                    lastVisibleRect = live
                    return live
                }
                return lastVisibleRect.takeIf { it.isUsable() } ?: live
            }
        }
        return lastVisibleRect.takeIf { it.isUsable() } ?: rect.takeIf { it.isUsable() }
    }
}

/** 注册卡片并持有录制图层，只有收到录制请求时才真正记录像素。 */
@Composable
internal fun rememberCourseCardCapture(
    courseId: String,
    source: CourseCardSource,
    registry: CourseCardCaptureRegistry = LocalCourseCardCaptures.current,
): CourseCardCapture {
    val scope = LocalCourseCardCaptureScope.current
    val layer = rememberGraphicsLayer()
    val capture = remember(layer, source, courseId, scope) { CourseCardCapture(layer, source, scope) }

    DisposableEffect(registry, capture) {
        val instances = registry.getOrPut(courseId) { mutableListOf() }
        instances += capture
        onDispose {
            capture.detach()
            instances -= capture
            if (instances.isEmpty()) registry -= courseId
        }
    }
    return capture
}

/**
 * 测量卡片矩形，并在收到请求时把当前内容录入图层。
 *
 * 位置优先取 [restCoordinates]（变换层外侧的测量结果），避免按压缩放被算进卡片尺寸。
 */
internal fun Modifier.courseCardCapture(
    capture: CourseCardCapture,
    restCoordinates: Array<LayoutCoordinates?>? = null,
): Modifier =
    onGloballyPositioned { coordinates ->
        val coords = restCoordinates?.getOrNull(0)?.takeIf { it.isAttached } ?: coordinates
        if (!coords.isAttached) return@onGloballyPositioned
        capture.updateCoordinates(coords)
    }.drawWithContent {
        if (capture.needsRecording) {
            capture.layer.record { this@drawWithContent.drawContent() }
            capture.markRecorded()
        }
        drawContent()
    }

/** 在当前列的候选源卡里选出本次展开使用的实例（按页面作用域收口）。 */
internal fun selectCourseCardCaptures(
    registry: CourseCardCaptureRegistry,
    courseIds: List<String>,
    nearAnchor: Rect,
    preferredSource: CourseCardSource,
): Map<String, CourseCardCapture> {
    val ids = courseIds.distinct()
    val candidates: Map<String, Pair<CourseCardCapture, Rect>> = buildMap {
        ids.forEach { id ->
            val best = registry[id].orEmpty()
                .filter { it.source == preferredSource }
                .mapNotNull { capture ->
                    val rect = capture.boundsInRoot() ?: capture.rect
                    if (!rect.isUsable() || !rect.sameColumnAs(nearAnchor)) null
                    else capture to rect
                }
                .minByOrNull { (_, rect) -> distanceSquared(rect.center, nearAnchor.center) }
            if (best != null) put(id, best)
        }
    }
    val scope = ids.firstOrNull()?.let { candidates[it]?.first?.scope }
    return buildMap {
        ids.forEach { id ->
            val (capture, _) = candidates[id] ?: return@forEach
            if (scope == null || capture.scope == scope) put(id, capture)
        }
    }
}

/** 请求录制并等待两帧，返回可用的逐卡截图。 */
internal suspend fun captureCourseCards(
    captures: Map<String, CourseCardCapture>,
): Map<String, CourseCardShot> {
    captures.values.forEach { it.requestToken.intValue = it.recordedToken + 1 }

    // 位置更新与录制请求各需一帧落地，之后才能读取图层
    withFrameNanos { }
    withFrameNanos { }

    return buildMap {
        captures.forEach { (id, capture) ->
            val rect = capture.boundsInRoot() ?: capture.rect
            if (!rect.isUsable() || capture.needsRecording) return@forEach
            val bitmap = try {
                capture.layer.toImageBitmap()
            } catch (_: Exception) {
                return@forEach
            }
            if (bitmap.width <= 0 || bitmap.height <= 0) return@forEach
            put(id, CourseCardShot(bitmap, rect))
        }
    }
}

/** 请求录制并等待两帧，返回可用的逐卡截图。 */
internal suspend fun captureCourseCards(
    registry: CourseCardCaptureRegistry,
    courseIds: List<String>,
    nearAnchor: Rect,
    preferredSource: CourseCardSource,
): Map<String, CourseCardShot> = captureCourseCards(
    selectCourseCardCaptures(registry, courseIds, nearAnchor, preferredSource)
)

/** 只取已测量的位置，避免展开瞬间源卡闪回。 */
internal fun courseCardRects(
    registry: CourseCardCaptureRegistry,
    courseIds: List<String>,
    nearAnchor: Rect,
    preferredSource: CourseCardSource,
): Map<String, Rect> = selectCourseCardCaptures(
    registry, courseIds, nearAnchor, preferredSource
).mapValues { (_, capture) -> capture.boundsInRoot() ?: capture.rect }

private fun LayoutCoordinates.rootRect(): Rect {
    val origin = localToRoot(Offset.Zero)
    return Rect(
        left = origin.x,
        top = origin.y,
        right = origin.x + size.width,
        bottom = origin.y + size.height,
    )
}

/** 与 [near] 水平方向至少重叠一半，视为同一列。 */
private fun Rect.sameColumnAs(near: Rect): Boolean {
    if (near.width <= 0f) return true
    val overlap = minOf(right, near.right) - maxOf(left, near.left)
    return overlap >= minOf(width, near.width) * 0.5f
}

private fun Rect.isUsable(): Boolean = width > 0f && height > 0f && isFinite

private fun distanceSquared(a: Offset, b: Offset): Float {
    val dx = a.x - b.x
    val dy = a.y - b.y
    return dx * dx + dy * dy
}
