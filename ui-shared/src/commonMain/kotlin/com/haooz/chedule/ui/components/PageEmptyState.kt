package com.haooz.chedule.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.shape.continuousBorder
import com.haooz.softglass.shape.continuousSurface
import kotlin.math.roundToInt

private const val EmptyStateCenterFraction = 0.46f

@Composable
internal fun LazyItemScope.LazyPageEmptyState(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    EmptyStateLayout(heightProbe = Modifier.fillParentMaxHeight()) {
        EmptyStateContent(icon, title, summary, modifier, action)
    }
}

@Composable
internal fun PageEmptyState(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    EmptyStateLayout(modifier) {
        EmptyStateContent(icon, title, summary, Modifier, action)
    }
}

/** 对齐窗口而不是列表剩余空间。列表项高度无上限，用占位测出可用高度，不截断大字号内容。 */
@Composable
private fun EmptyStateLayout(
    modifier: Modifier = Modifier,
    heightProbe: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val window = LocalWindowInfo.current.containerSize
    val targetY = window.height * EmptyStateCenterFraction
    val page = LocalDocumentPageLayout.current
    val bar = page?.scrollBehavior
    val titleMeasured by remember(bar) { derivedStateOf { bar == null || bar.currentHeightPx > 0f } }
    // 大标题首次量出高度后重新定锚，后续折叠、滚动与回弹都不再抵消父层位移。
    val initialTop = remember(page, window, LocalDensity.current, titleMeasured) { floatArrayOf(Float.NaN) }
    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            Spacer(heightProbe)
            content()
        },
    ) { measurables, constraints ->
        val viewport = measurables[0].measure(constraints)
        val body = measurables[1].measure(constraints.copy(minHeight = 0))
        val height = maxOf(viewport.height, body.height)
        layout(body.width, height) {
            // 内嵌卡片或小窗口没有多余空间时，优先保证内容在可见范围内。
            val free = height - body.height
            if (free == 0) {
                body.placeRelative(0, 0)
                return@layout
            }
            if (targetY <= 0f) return@layout
            if (initialTop[0].isNaN()) {
                val coords = coordinates ?: return@layout
                // 两者共用转场图层，首帧就能得到未缩放的起点，不必先居中再等动画结束。
                val top = if (page != null) {
                    val root = page.root?.takeIf { it.isAttached } ?: return@layout
                    root.localPositionOf(coords, Offset.Zero).y
                } else {
                    coords.positionInWindow().y
                }
                if (!top.isFinite()) return@layout
                initialTop[0] = top
            }
            val y = (targetY - initialTop[0] - body.height / 2f).roundToInt().coerceIn(0, free)
            body.placeRelative(0, y)
        }
    }
}

@Composable
private fun EmptyStateContent(
    icon: ImageVector,
    title: String,
    summary: String?,
    modifier: Modifier,
    action: (@Composable () -> Unit)?,
) {
    val colors = NexioTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyStateIllustration(icon)
        Column(
            Modifier.widthIn(max = 300.dp).fillMaxWidth().padding(top = 16.dp)
                .semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, Modifier.fillMaxWidth(), style = NexioTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold, color = colors.onSurface, textAlign = TextAlign.Center)
            if (!summary.isNullOrBlank()) {
                Text(summary, Modifier.fillMaxWidth().padding(top = 6.dp), style = NexioTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary, textAlign = TextAlign.Center)
            }
        }
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

@Composable
private fun EmptyStateIllustration(icon: ImageVector) {
    val colors = NexioTheme.colorScheme
    val paper = Modifier.size(width = 64.dp, height = 78.dp)
    Box(Modifier.size(width = 96.dp, height = 92.dp), contentAlignment = Alignment.Center) {
        Box(paper.offset(x = (-8).dp, y = (-2).dp).rotate(-12f)
            .continuousSurface(color = colors.primary.copy(alpha = 0.14f), cornerRadius = 12.dp))
        Column(
            modifier = paper.offset(y = 3.dp)
                .continuousSurface(color = colors.surfaceContainer, cornerRadius = 12.dp)
                .continuousBorder(width = 1.dp, color = colors.primary.copy(alpha = 0.24f), cornerRadius = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, null, Modifier.size(30.dp), tint = colors.primary)
            Spacer(Modifier.height(10.dp))
            Spacer(Modifier.size(34.dp, 3.dp).continuousSurface(colors.primary.copy(alpha = 0.24f), 1.5.dp))
            Spacer(Modifier.height(5.dp))
            Spacer(Modifier.size(22.dp, 3.dp).continuousSurface(colors.primary.copy(alpha = 0.16f), 1.5.dp))
        }
    }
}
