package com.haooz.chedule.ui.navigation

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import com.haooz.chedule.ui.utils.LocalContentFrozen
import com.haooz.chedule.ui.utils.skipDrawWhen
import kotlin.math.roundToInt

/** 转场到位时触发玻璃重采样的离散脉冲。 */
val LocalMainLayerRedrawSignal = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * 主界面整层的转场位移（px，负 = 左移），供「按窗口坐标采壁纸」的玻璃补回
 */
@Stable
class MainLayerTranslation {
    var dxPx: Float = 0f
}

val LocalMainLayerTranslation = staticCompositionLocalOf { MainLayerTranslation() }

/**
 * 转场进度 0..1，栈顶与常驻主界面各持一份，由宿主施加视差。
 * 主界面那份只在 depth 跨越 0/1 时驱动。
 */
@Stable
class NavTransitionState(initialValue: Float = 0f) {
    // 显式 .floatValue：委托操作符只在 @Composable 上下文可用，这是个普通类
    private val raw = mutableFloatStateOf(initialValue)

    /** 当前进度；只在 layout / draw lambda 里读，组合期读会逐帧重组。 */
    val value: Float get() = raw.floatValue

    /** 突变代数：作废旧动画，保证跟手值不被入场动画盖回。 */
    private var mutation = 0

    /**
     * 从当前值续播到 [target]。
     * @return false 表示被打断，调用方不要跑收尾。
     */
    suspend fun animateTo(target: Float, spec: AnimationSpec<Float>): Boolean {
        val token = ++mutation
        animate(
            initialValue = raw.floatValue,
            targetValue = target,
            initialVelocity = 0f,
            animationSpec = spec,
        ) { value, _ -> if (token == mutation) raw.floatValue = value }
        return token == mutation
    }

    /** 预测性返回跟手：逐帧直接落值、不播动画，并把正在跑的转场动画挤掉（见 [mutation]）。 */
    fun snapTo(target: Float) {
        mutation++
        raw.floatValue = target.coerceIn(0f, 1f)
    }
}

/** 主界面与下层页共用的转场视差系数。 */
const val NAV_PARALLAX = 0.24f

/** initialValue 仅首次组合生效，栈恢复时不重播入场。 */
@Composable
fun rememberNavTransitionState(initialValue: Float = 0f): NavTransitionState =
    remember { NavTransitionState(initialValue) }

/** 主界面外层容器：按进度施加视差，完全被推走即停画。 */

@Composable
fun MainLayerTransition(
    state: NavTransitionState,
    modifier: Modifier = Modifier,
    paused: () -> Boolean = { state.value >= 1f },
    content: @Composable () -> Unit,
) {
    // 主界面精确归位才补一帧重采样，中间帧不变则不重绘
    val settledEpoch = remember { mutableIntStateOf(0) }
    LaunchedEffect(state) {
        var wasSettled = true
        snapshotFlow { state.value }.collect { v ->
            val settled = v <= 0f
            if (settled && !wasSettled) settledEpoch.intValue++
            wasSettled = settled
        }
    }
    // 稳定引用：draw 期读，组合期读会逐帧重组
    val redraw: () -> Unit = remember(state) { { settledEpoch.intValue } }
    // 整层位移：layout 期写，玻璃在 draw 期读
    val translation = remember { MainLayerTranslation() }
    // 主界面被推开/拉回的那段同样冻结内容动效，只搬这一层的像素
    val frozen = remember { derivedStateOf { state.value > 0f && state.value < 1f } }
    CompositionLocalProvider(
        LocalMainLayerRedrawSignal provides redraw,
        LocalMainLayerTranslation provides translation,
        LocalContentFrozen provides frozen.value,
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .skipDrawWhen(paused)
                .layout { measurable, constraints ->
                    // 原样 measure，位移只在 place 阶段施加，子节点不重测
                    val placeable = measurable.measure(constraints)
                    val dx = (-NAV_PARALLAX * state.value * placeable.width).roundToInt()
                    translation.dxPx = dx.toFloat()
                    layout(placeable.width, placeable.height) {
                        placeable.place(dx, 0)
                    }
                },
        ) { content() }
    }
}
