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
import com.haooz.nexioui.motion.MorphSourceKey
import com.haooz.nexioui.motion.MorphSourceRegistration
import com.haooz.nexioui.motion.rememberMorphSourceRegistration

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
    /** 库内源节点实时几何（含滑出视口 / 节点回收兜底），卡片只负责上报测量坐标。 */
    val registration: MorphSourceRegistration,
) {
    val requestToken = mutableIntStateOf(0)
    var recordedToken = 0
        private set

    val needsRecording: Boolean get() = requestToken.intValue > recordedToken

    fun markRecorded() {
        recordedToken = requestToken.intValue
    }

    /** 最近可用矩形（根坐标）；滑出屏幕或节点回收时停在最后可见位置。 */
    val rect: Rect get() = registration.boundsInRoot() ?: Rect.Zero

    fun boundsInRoot(viewport: Rect? = null): Rect? = registration.boundsInRoot(viewport)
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
    val registration = rememberMorphSourceRegistration(MorphSourceKey(courseId, scope))
    val capture = remember(layer, source, courseId, scope, registration) {
        CourseCardCapture(layer, source, scope, registration)
    }

    DisposableEffect(registry, capture) {
        val instances = registry.getOrPut(courseId) { mutableListOf() }
        instances += capture
        onDispose {
            capture.registration.detach()
            instances -= capture
            if (instances.isEmpty()) registry -= courseId
        }
    }
    return capture
}

/**
 * 测量卡片矩形，并在收到请求时把当前内容录入图层。
 *
 * 坐标仍优先取 [restCoordinates]（变换层外侧的测量结果），避免卡片自身按压缩放
 * 被算进矩形；实时位置与滑出屏幕兜底交由 NexioUI 的 [MorphSourceRegistration]。
 */
internal fun Modifier.courseCardCapture(
    capture: CourseCardCapture,
    restCoordinates: Array<LayoutCoordinates?>? = null,
): Modifier =
    onGloballyPositioned { coordinates ->
        val coords = restCoordinates?.getOrNull(0)?.takeIf { it.isAttached } ?: coordinates
        if (coords.isAttached) capture.registration.updateCoordinates(coords)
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
    viewport: Rect? = null,
): Map<String, CourseCardCapture> {
    val ids = courseIds.distinct()
    val candidates: Map<String, Pair<CourseCardCapture, Rect>> = buildMap {
        ids.forEach { id ->
            val best = registry[id].orEmpty()
                .filter { it.source == preferredSource }
                .mapNotNull { capture ->
                    val rect = capture.boundsInRoot(viewport) ?: return@mapNotNull null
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
            val rect = capture.boundsInRoot() ?: return@forEach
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
    viewport: Rect? = null,
): Map<String, CourseCardShot> = captureCourseCards(
    selectCourseCardCaptures(registry, courseIds, nearAnchor, preferredSource, viewport)
)

/** 只取已测量的位置，避免展开瞬间源卡闪回。 */
internal fun courseCardRects(
    registry: CourseCardCaptureRegistry,
    courseIds: List<String>,
    nearAnchor: Rect,
    preferredSource: CourseCardSource,
    viewport: Rect? = null,
): Map<String, Rect> = selectCourseCardCaptures(
    registry, courseIds, nearAnchor, preferredSource, viewport
).mapValues { (_, capture) -> capture.boundsInRoot(viewport) ?: capture.rect }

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
