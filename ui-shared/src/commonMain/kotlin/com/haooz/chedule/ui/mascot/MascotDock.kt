package com.haooz.chedule.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize

/** 同一页的卡片所有者会在翻到一半或借位归还时更换，期间保留最后一个已摆放的位置。 */
internal class MascotDock {
    var last by mutableStateOf<Rect?>(null)
    val reveal = Animatable(1f)
}

@Composable
internal fun rememberMascotDock(
    stage: MascotStage, index: Int, window: IntSize, transferring: Boolean, motion: Boolean,
): MascotDock {
    val dock = remember(stage, index, window) { MascotDock() }
    val measured = stage.anchors[index]
    if (measured != null) SideEffect { dock.last = measured }
    val missing = measured == null
    LaunchedEffect(dock, missing, missing && transferring, motion) {
        if (!missing) {
            if (dock.reveal.value != 1f) {
                if (motion) dock.reveal.animateTo(1f, tween(178)) else dock.reveal.snapTo(1f)
            }
        } else if (!transferring && dock.last != null) {
            // 邻页先销毁旧锚点，布局才报告新锚点。让该帧先完成，避免同一次交接先退再进。
            withFrameNanos { }
            if (stage.anchors[index] != null) return@LaunchedEffect
            if (motion) dock.reveal.animateTo(0f, tween(139)) else dock.reveal.snapTo(0f)
            if (stage.anchors[index] == null) dock.last = null
        }
    }
    return dock
}

/** 平板从主页切向设置等侧栏页时只有一端存在小奈，沿用宿主的透明度和缩放。 */
internal class CompanionTabFade(val minScale: Float, val visibility: () -> Float)
