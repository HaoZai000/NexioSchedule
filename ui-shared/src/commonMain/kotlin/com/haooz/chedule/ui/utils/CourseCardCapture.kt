/**
 * 课程卡截图：源卡片按需把自身内容录进独立图层，展开动画据此做逐卡形变。
 *
 * 所有矩形统一使用根布局坐标；只有真正展开时才录制像素。
 */
package com.haooz.chedule.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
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

/** 源卡片的一张完整截图，[rect] 为根布局坐标。 */
@Stable
class CourseCardShot(
    val bitmap: ImageBitmap,
    val rect: Rect,
    val drawOrder: Int,
) {
    val srcOffset: IntOffset = IntOffset.Zero
    val srcSize: IntSize get() = IntSize(bitmap.width, bitmap.height)
}

@Stable
class CourseCardCapture(
    val layer: GraphicsLayer,
    val source: CourseCardSource,
) {
    var rect: Rect = Rect.Zero
    var drawOrder: Int = 0
    val requestToken = mutableIntStateOf(0)
    var recordedToken = 0
        private set

    val needsRecording: Boolean get() = requestToken.intValue > recordedToken

    fun markRecorded() {
        recordedToken = requestToken.intValue
    }
}

/** 注册卡片并持有录制图层，只有收到录制请求时才真正记录像素。 */
@Composable
internal fun rememberCourseCardCapture(
    courseId: String,
    source: CourseCardSource,
    drawOrder: Int,
    registry: CourseCardCaptureRegistry = LocalCourseCardCaptures.current,
): CourseCardCapture {
    val layer = rememberGraphicsLayer()
    val capture = remember(layer, source, courseId) { CourseCardCapture(layer, source) }
    capture.drawOrder = drawOrder

    DisposableEffect(registry, capture) {
        val instances = registry.getOrPut(courseId) { mutableListOf() }
        instances += capture
        onDispose {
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
        val origin = coords.localToRoot(Offset.Zero)
        capture.rect = Rect(
            left = origin.x,
            top = origin.y,
            right = origin.x + coords.size.width,
            bottom = origin.y + coords.size.height,
        )
    }.drawWithContent {
        if (capture.needsRecording) {
            capture.layer.record { this@drawWithContent.drawContent() }
            capture.markRecorded()
        }
        drawContent()
    }

/** 请求录制并等待两帧，返回可用的逐卡截图。 */
internal suspend fun captureCourseCards(
    registry: CourseCardCaptureRegistry,
    courseIds: List<String>,
    nearAnchor: Rect,
    preferredSource: CourseCardSource,
): Map<String, CourseCardShot> {
    val captures = selectCaptures(registry, courseIds, nearAnchor, preferredSource)
    captures.values.forEach { it.requestToken.intValue = it.recordedToken + 1 }

    // 位置更新与录制请求各需一帧落地，之后才能读取图层
    withFrameNanos { }
    withFrameNanos { }

    return buildMap {
        captures.forEach { (id, capture) ->
            if (!capture.rect.isUsable() || capture.needsRecording) return@forEach
            val bitmap = try {
                capture.layer.toImageBitmap()
            } catch (_: Exception) {
                return@forEach
            }
            if (bitmap.width <= 0 || bitmap.height <= 0) return@forEach
            put(id, CourseCardShot(bitmap, capture.rect, capture.drawOrder))
        }
    }
}

/** 只取已测量的位置，避免展开瞬间源卡闪回。 */
internal fun courseCardRects(
    registry: CourseCardCaptureRegistry,
    courseIds: List<String>,
    nearAnchor: Rect,
    preferredSource: CourseCardSource,
): Map<String, Rect> = selectCaptures(registry, courseIds, nearAnchor, preferredSource)
    .mapValues { (_, capture) -> capture.rect }

/**
 * 返回从底到顶的绘制顺序，保持源界面既有的遮挡关系。
 *
 * 每张卡都上报了有效绘制序（>= 0）才用注册表里的真实序号；缺一张就整体退回 [fallback]，
 * 不做混拼（混拼会把没上报的卡推到末尾，层级就和源界面对不上）。
 * 列表卡与逐卡拍摄副本上报的是 -1，即「不参与层序」，按缺卡处理。
 */
internal fun courseCardLayerOrder(
    registry: CourseCardCaptureRegistry,
    courseIds: List<String>,
    nearAnchor: Rect,
    preferredSource: CourseCardSource,
    fallback: List<String>,
): List<String> {
    val ids = courseIds.distinct()
    val idSet = ids.toSet()
    val fallbackSet = fallback.toSet()
    val reported = selectCaptures(registry, ids, nearAnchor, preferredSource)
        .entries
        .filter { it.value.drawOrder >= 0 }
        .sortedBy { it.value.drawOrder }
        .map { it.key }
    if (reported.size == ids.size) return reported
    return fallback.filter { it in idSet } + ids.filter { it !in fallbackSet }
}

private fun selectCaptures(
    registry: CourseCardCaptureRegistry,
    courseIds: List<String>,
    nearAnchor: Rect,
    preferredSource: CourseCardSource,
): Map<String, CourseCardCapture> = buildMap {
    courseIds.distinct().forEach { id ->
        val capture = registry[id].orEmpty()
            .filter { it.source == preferredSource && it.rect.isUsable() }
            // 周 pager 的相邻页同样在组合树里且被平移了整页，只认同当前列的实例
            .filter { it.rect.sameColumnAs(nearAnchor) }
            .minByOrNull { distanceSquared(it.rect.center, nearAnchor.center) }
        if (capture != null) put(id, capture)
    }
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
