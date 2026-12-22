package io.github.alexzhirkevich.compottie.dynamic

import androidx.compose.ui.graphics.Color

/**
 * 鸿蒙端兜底（上游无 ohos 变体）：动态属性不生效，只要共享代码里的 DSL 能编译。
 *
 * 签名与上游保持一致的只有调用面：属性提供者在鸿蒙侧不接收动画状态，lambda 写法不变。
 */
fun interface PropertyProvider<T> {
    operator fun invoke(source: T): T
}

interface DynamicDraw {
    fun color(provider: PropertyProvider<Color>)
}

interface DynamicStroke : DynamicDraw

interface DynamicFill : DynamicDraw

interface DynamicShapeLayer {
    fun stroke(vararg path: String, builder: DynamicStroke.() -> Unit)
    fun fill(vararg path: String, builder: DynamicFill.() -> Unit)
}

interface LottieDynamicProperties {
    fun shapeLayer(vararg path: String, builder: DynamicShapeLayer.() -> Unit)
}

private object NoopDynamicProperties : LottieDynamicProperties {
    override fun shapeLayer(vararg path: String, builder: DynamicShapeLayer.() -> Unit) = Unit
}

fun createLottieDynamicProperties(
    builder: LottieDynamicProperties.() -> Unit,
): LottieDynamicProperties {
    builder(NoopDynamicProperties)
    return NoopDynamicProperties
}
