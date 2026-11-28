package com.haooz.chedule.ui.utils

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw

/**
 * 本页是否正在绘制（没被上层页面盖住）。页内自持的逐帧动画据此暂停：
 * [skipDrawWhen] 只挡绘制，动画循环仍会每帧请求绘制，被盖住时白白跑满帧率。
 */
val LocalPageVisible = compositionLocalOf { true }

/**
 * 暂停这一层的绘制但保留组合与状态：只挡 draw，布局与重组不受影响，静止时因此无开销。
 *
 * @param paused 在 draw 阶段求值，可安全读取快照状态（变化自动触发失效重画）。
 */
fun Modifier.skipDrawWhen(paused: () -> Boolean): Modifier = this then SkipDrawElement(paused)

/** [SkipDrawElement.update] 里必须显式 [invalidateDraw] */
private data class SkipDrawElement(
    private val paused: () -> Boolean,
) : ModifierNodeElement<SkipDrawNode>() {
    override fun create() = SkipDrawNode(paused)
    override fun update(node: SkipDrawNode) {
        node.paused = paused
        node.invalidateDraw()
    }
}

private class SkipDrawNode(
    var paused: () -> Boolean,
) : Modifier.Node(), DrawModifierNode {
    override fun ContentDrawScope.draw() {
        if (!paused()) drawContent()
    }
}
