/**
 * 平台玻璃按钮：反射调用 HyperOS 框架的 setMiGlass 等接口，材质由框架绘制而非 App shader。
 */
package com.haooz.chedule.ui.activities.oobe

import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.util.Log
import android.view.View
import android.view.ViewOutlineProvider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal actual fun HyperOSPlatformGlassButton(
    modifier: Modifier,
    alpha: Float,
    scale: Float,
    onClick: () -> Unit,
): Boolean {
    if (!HyperOSGlassMaterial.isAvailable()) return false
    AndroidView(
        factory = { context -> HyperOSGlassButtonView(context) },
        modifier = modifier,
        update = { view ->
            view.alpha = alpha
            view.scaleX = scale
            view.scaleY = scale
            view.setOnClickListener { onClick() }
        },
    )
    return true
}

private class HyperOSGlassButtonView(context: Context) : View(context) {
    private val density = resources.displayMetrics.density
    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_ARROW
        style = Paint.Style.STROKE
        strokeWidth = ARROW_STROKE_WIDTH_DP * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val arrowPath = Path()
    private var materialApplied = false

    init {
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, view.height / 2f)
            }
        }
        clipToOutline = true
        setWillNotDraw(false)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        applyMaterialIfNeeded()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        invalidateOutline()
        applyMaterialIfNeeded()
    }

    private fun applyMaterialIfNeeded() {
        if (!materialApplied && width > 0 && height > 0) {
            materialApplied = HyperOSGlassMaterial.apply(this)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // MorphingButton.drawArrow：中心绘制，线段 38dp、箭头 18dp/45°、3dp 圆头。
        val shaft = ARROW_SHAFT_LENGTH_DP * density
        val head = ARROW_HEAD_LENGTH_DP * density
        val radians = Math.toRadians(45.0)
        val cosA = cos(radians).toFloat()
        val sinA = sin(radians).toFloat()
        val tipX = shaft / 2f
        arrowPath.reset()
        arrowPath.moveTo(-shaft / 2f, 0f)
        arrowPath.lineTo(tipX, 0f)
        arrowPath.moveTo(tipX, 0f)
        arrowPath.lineTo(tipX - cosA * head, -sinA * head)
        arrowPath.moveTo(tipX, 0f)
        arrowPath.lineTo(tipX - cosA * head, sinA * head)
        canvas.save()
        canvas.translate(width / 2f, height / 2f)
        canvas.drawPath(arrowPath, arrowPaint)
        canvas.restore()
    }

    private companion object {
        const val COLOR_ARROW = 0xFF6B5A42.toInt()
        const val ARROW_SHAFT_LENGTH_DP = 38f
        const val ARROW_HEAD_LENGTH_DP = 18f
        const val ARROW_STROKE_WIDTH_DP = 3f
    }
}

private object HyperOSGlassMaterial {
    private const val TAG = "HyperOSGlass"

    /** GlassMaterialHelper.GLASS_DATA（逐字一致）。 */
    private val GLASS_DATA = floatArrayOf(
        0.5f, 1.0f, 0.0f, 1.0f, 0.8f, 4.0f, 0.4f, 0.15f, 0.0f, 1.0f, 0.05f, 1.0f,
        1.0f, 1.0f, 0.1f, 0.1f, 0.7f, 1.2f, 1.0f, 20.0f, 1.0f, 1000.0f, 400.0f, 0.2f,
        1.0f, -0.3f, 0.5f, 0.0f, 1.0f, 0.7f, 0.25f, 1.0f, 1.5f, 3.0f, 0.0f, 11.0f,
        0.0f, 1.0f, 1.0f, 0.17f, 0.23f, 0.16f,
    )

    private const val GLASS_BLUR_RADIUS = 70
    private const val GLASS_BLUR_RADIUS_MAX = 500

    private var available: Boolean? = null

    fun isAvailable(): Boolean {
        available?.let { return it }
        val result = try {
            // miuix.* 不在本进程 classpath，但 setMiGlass 是平台 View 的 OEM 方法，可直接探测。
            View::class.java.getMethod("setMiGlass", FloatArray::class.java)
            true
        } catch (t: Throwable) {
            Log.w(TAG, "platform glass unavailable: ${t.message}")
            false
        }
        available = result
        return result
    }

    fun apply(view: View): Boolean {
        return try {
            val int = Int::class.javaPrimitiveType!!
            val arrayListClass = ArrayList::class.java
            val floatArrayClass = FloatArray::class.java
            val boolean = Boolean::class.javaPrimitiveType!!

            invoke(view, "setMiViewBlurMode", int, 1)
            invoke(view, "setMiBackgroundBlendColors", arrayListClass, ArrayList<Any>())
            invoke(view, "setMiViewMaterialType", int, 1)
            invoke(view, "setMiGlass", floatArrayClass, GLASS_DATA)
            invoke(view, "setMiBackgroundBlurMode", int, 1)
            invoke(view, "setMiBackgroundBlurType", int, 0)
            invoke(view, "setMiBackgroundBlurRadius", int, 0)
            invoke(view, "setPassWindowBlurEnabled", boolean, false)
            view.javaClass.getMethod(
                "setMiGlassBlurRadius",
                int,
                int,
            ).invoke(view, GLASS_BLUR_RADIUS, GLASS_BLUR_RADIUS_MAX)
            Log.d(TAG, "glass material applied")
            true
        } catch (t: Throwable) {
            Log.w(TAG, "apply glass failed: ${t.message}")
            false
        }
    }

    private fun invoke(view: View, name: String, type: Class<*>, value: Any) {
        view.javaClass.getMethod(name, type).invoke(view, value)
    }
}
