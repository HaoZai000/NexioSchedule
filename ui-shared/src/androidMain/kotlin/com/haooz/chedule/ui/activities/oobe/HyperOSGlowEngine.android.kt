/** HyperOS 4 欢迎页背景 */
package com.haooz.chedule.ui.activities.oobe

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.ColorSpace
import android.graphics.HardwareRenderer
import android.graphics.Mesh
import android.graphics.MeshSpecification
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.hardware.HardwareBuffer
import android.media.ImageReader
import android.os.Build
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.imageResource
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// =====================================================================================
// 入口
// =====================================================================================

@Composable
internal actual fun HyperOSWelcomeBackdrop(
    state: HyperOSBackdropState,
    modifier: Modifier,
    active: Boolean,
) {
    // MeshSpecification / Mesh 是 API 34 才有的类；低版本构造引擎会直接 NoClassDefFoundError。
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        HyperOSWelcomeBackdropSkia(state, modifier, active)
        return
    }
    // Android 走 ROM 原版管线：IntelliLight → Mesh（顶点 shader）→ 0.3x 离屏 →
    // PostProcess → 放大 → 字标 RenderNode 模糊；其余平台走 commonMain 全屏直绘。
    val wordmark = currentWordmarkRes()
    val logoBitmap = imageResource(wordmark.logo).asAndroidBitmap()
    val udfBitmap = imageResource(wordmark.udf).asAndroidBitmap()
    val density = LocalDensity.current.density
    val engine = remember(logoBitmap, udfBitmap, density) {
        HyperOSGlowEngine(logoBitmap, udfBitmap, density)
    }
    DisposableEffect(engine) {
        onDispose { engine.release() }
    }
    // 引擎每帧推进物理 / 调色；背景透明时停帧，画面不可见、视觉不变。
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(engine, active) {
        if (!active) return@LaunchedEffect
        while (true) {
            withFrameNanos { tick++ }
        }
    }
    ComposeCanvas(modifier) {
        if (active) {
            tick
            drawIntoCanvas { canvas ->
                engine.draw(
                    canvas.nativeCanvas,
                    size.width.roundToInt(),
                    size.height.roundToInt(),
                    state,
                )
            }
        }
    }
}

// =====================================================================================
// 渲染引擎
// =====================================================================================

private const val LOW_RES_SCALE = 0.3f
private const val REF_HEIGHT = 2608f
private const val LOGO_CENTER_RATIO = 0.41f
private const val LOGO_WIDTH_DP_PHONE = 330f

private class HwTarget(val width: Int, val height: Int) {
    private val reader = ImageReader.newInstance(
        width,
        height,
        PixelFormat.RGBA_8888,
        3,
        HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT,
    )
    private val node = RenderNode("hyperos-glow")
    private val renderer = HardwareRenderer().apply {
        setContentRoot(node)
        setSurface(reader.surface)
    }

    fun begin(): Canvas {
        node.setPosition(0, 0, width, height)
        return node.beginRecording(width, height)
    }

    fun finish(): Bitmap? {
        node.endRecording()
        renderer.createRenderRequest().setWaitForPresent(false).syncAndDraw()
        val image = reader.acquireLatestImage() ?: return null
        val buffer = image.hardwareBuffer
        if (buffer == null) {
            image.close()
            return null
        }
        val bitmap = Bitmap.wrapHardwareBuffer(buffer, ColorSpace.get(ColorSpace.Named.SRGB))
        buffer.close()
        image.close()
        return bitmap
    }

    fun release() {
        renderer.destroy()
        reader.close()
    }
}

internal class HyperOSGlowEngine(
    private val logoBitmap: Bitmap,
    private val udfBitmap: Bitmap,
    private val density: Float,
) {
    // ---------- 物理状态（IntelliLightPainter.Physics） ----------
    private val springFlame = Spring()
    private val springOn = Spring()
    private val springVolume = Spring()
    private val springGlow = Spring()
    private val springZoning = Spring()
    private val springEnergy = Spring()
    private val springLightness = Spring()
    private val lights = Array(8) { FloatArray(2) }

    private var chipRotation = 0f
    private val lightXBias = FloatArray(8)
    private val lightXScale = FloatArray(8) { 1f }
    private var chipRandomOffset = floatArrayOf(
        -80.79679f, -151.77667f, 289.53015f, 133.59625f, 152.01352f, 90.91115f,
        -256.38846f, 78.98083f, 230.8243f, -136.37402f, -38.153152f, 159.89685f,
        -13.360941f, -157.33534f, -135.0559f, -84.44102f, -200.09569f, -8.089579f,
        238.59375f, 245.52487f, -263.6614f, 242.79184f, 2.7137518f, 9.775186f,
    )

    // ---------- 调色（HOME_PALETTES_HEX，mIsHomeScene=true） ----------
    private val paletteHex = arrayOf(
        arrayOf("#998FEF", "#998FEF", "#998FEF", "#98AAFA", "#998FEF", "#998FEF", "#998FEF", "#98AAFA"),
        arrayOf("#E58BA7", "#E58BA7", "#E58BA7", "#D5A2E6", "#E58BA7", "#E58BA7", "#E58BA7", "#D5A2E6"),
        arrayOf("#FFAD5B", "#FFAD5B", "#FFAD5B", "#FFD2C6", "#FFAD5B", "#FFAD5B", "#FFAD5B", "#FFD2C6"),
        arrayOf("#A5DD63", "#A5DD63", "#A5DD63", "#ECE071", "#A5DD63", "#A5DD63", "#A5DD63", "#ECE071"),
        arrayOf("#1284C6", "#1284C6", "#1284C6", "#49D0D0", "#1284C6", "#1284C6", "#1284C6", "#49D0D0"),
    )
    private val labPalettes: Array<Array<FloatArray>> = Array(paletteHex.size) { p ->
        Array(8) { i -> rgb2lab(hex2rgb(paletteHex[p][i])) }
    }
    private val currentLab = Array(8) { labPalettes[0][it].copyOf() }
    private val fromLab = Array(8) { labPalettes[0][it].copyOf() }
    private val targetLab = Array(8) { labPalettes[0][it].copyOf() }
    private val transStart = FloatArray(8) { -10f }
    private val phaseOffsets = FloatArray(8) {
        val v = sin(it * 311.7 + 3.1) * 43758.5453
        ((v - floor(v)) * 0.7).toFloat()
    }
    private var paletteIndex = 0
    private var colorTime = 0f
    private val lightColors = Array(8) { lab2rgb(currentLab[it]) }

    private var uPower = 0f
    private var uLightness = 10f

    // ---------- 网格 / 时间 ----------
    private var meshAnimTime = 0f
    private var postTime = 0f
    private var postTimeDir = 1f
    private var lastNano = 0L

    // ---------- shader ----------
    private val intelliShader = RuntimeShader(INTELLI_SHADER)
    private val glowShader = RuntimeShader(GLOW_SHADER).apply {
        setInputShader("inputShader", intelliShader)
    }
    private val postShader = RuntimeShader(POST_SHADER)
    private val logoShader = RuntimeShader(LOGO_SHADER)

    private val meshPaint = Paint().apply {
        isAntiAlias = true
        shader = glowShader
    }
    private val postPaint = Paint().apply { shader = postShader }
    private val logoPaint = Paint().apply { shader = logoShader }
    private val upscalePaint = Paint().apply { isFilterBitmap = true }
    private val logoNode = RenderNode("hyperos-logo")
    private var logoBlurApplied = -1f

    // ---------- 网格 ----------
    private val meshSpec = MeshSpecification.make(
        arrayOf(MeshSpecification.Attribute(MeshSpecification.TYPE_FLOAT3, 0, "uvPatch")),
        12,
        arrayOf(MeshSpecification.Varying(MeshSpecification.TYPE_FLOAT2, "globalUV")),
        MESH_VERT_SHADER,
        MESH_FRAG_SHADER,
    )
    private val meshVertexBuffer = buildVertexBuffer()
    private val meshIndexBuffer = buildIndexBuffer()
    private val meshPatchX = Array(12) { FloatArray(16) }
    private val meshPatchY = Array(12) { FloatArray(16) }
    private val meshPositions = Array(20) { FloatArray(2) }

    // ---------- 离屏 ----------
    private var lowW = 0
    private var lowH = 0
    private var meshTarget: HwTarget? = null
    private var postTarget: HwTarget? = null
    private var meshBitmap: Bitmap? = null
    private var bgShader: BitmapShader? = null

    private val logoTextureShader = BitmapShader(logoBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
        // FILTER_MODE_LINEAR = 2（Shader 常量未公开）
        setFilterMode(2)
    }
    private val udfTextureShader = BitmapShader(udfBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
        // FILTER_MODE_LINEAR = 2（Shader 常量未公开）
        setFilterMode(2)
    }

    init {
        initPhysics()
        updatePhysics(70f)
        updateFragData()
        intelliShader.setFloatUniform("uResolution", 1080f, 1920f)
        intelliShader.setFloatUniform("uBgColor", 0.949f, 0.961f, 0.984f)
        logoShader.setInputShader("uMainLogo", logoTextureShader)
        logoShader.setInputShader("uMainLogoUdf", udfTextureShader)
        logoShader.setFloatUniform("uMainLogoInsetElevation", 0.83f)
    }

    // =================================================================================
    // 绘制
    // =================================================================================

    fun draw(canvas: Canvas, width: Int, height: Int, state: HyperOSBackdropState) {
        if (width <= 0 || height <= 0) return

        val now = System.nanoTime()
        // GlowController.MAX_DELTA_SECONDS = 0.05f
        val dt = if (lastNano == 0L) 0f else ((now - lastNano) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
        lastNano = now

        ensureTargets(width, height)

        // --- 光场物理 ---
        lightProgress = state.lightProgress
        update(dt)
        // settingProgress 0→1 收束到 #F7F7F7，返回时退回 0；归零后恢复流光调色循环
        val settingBlend = state.settingProgress
        if (settingBlend > 0.0005f) {
            if (settingFromLab == null) beginSettingState()
            applySettingState(settingBlend)
        } else {
            if (settingFromLab != null) {
                // 退出白化：以当前颜色为调色起点，避免用冻结的 from/target 重算导致跳色。
                for (i in 0 until 8) {
                    for (c in 0 until 3) {
                        fromLab[i][c] = currentLab[i][c]
                        targetLab[i][c] = currentLab[i][c]
                    }
                    transStart[i] = colorTime
                }
                settingFromLab = null
            }
            refreshLightColors()
        }
        updateUniforms(width, height, state)

        // --- Pass 1：网格 + glow（低分辨率） ---
        val meshTargetLocal = meshTarget ?: return
        val meshCanvas = meshTargetLocal.begin()
        drawMesh(meshCanvas, dt)
        val newMeshBitmap = meshTargetLocal.finish()
        if (newMeshBitmap != null) {
            meshBitmap = newMeshBitmap
            bgShader = BitmapShader(newMeshBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                // FILTER_MODE_LINEAR = 2（Shader 常量未公开）
                setFilterMode(2)
            }
        }

        // --- Pass 2：后处理（低分辨率） ---
        val postTargetLocal = postTarget ?: return
        val postCanvas = postTargetLocal.begin()
        val bg = bgShader
        if (bg != null) {
            postShader.setInputShader("uMeshGradient", bg)
            postCanvas.drawRect(0f, 0f, lowW.toFloat(), lowH.toFloat(), postPaint)
        } else {
            // 网格首帧尚未就绪（HardwareRenderer 需要一帧）：保持入场前的全黑。
            postCanvas.drawColor(android.graphics.Color.BLACK)
        }
        val lowResult = postTargetLocal.finish()

        // --- 放大到全屏 ---
        if (lowResult != null) {
            canvas.drawBitmap(lowResult, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), upscalePaint)
        }

        // --- 字标（全分辨率玻璃合成） ---
        drawLogo(canvas, width, height, state)
    }

    private fun ensureTargets(width: Int, height: Int) {
        val w = max(1, (width * LOW_RES_SCALE).roundToInt())
        val h = max(1, (height * LOW_RES_SCALE).roundToInt())
        if (w == lowW && h == lowH) return
        meshTarget?.release()
        postTarget?.release()
        lowW = w
        lowH = h
        meshTarget = HwTarget(w, h)
        postTarget = HwTarget(w, h)
        meshBitmap = null
        bgShader = null
        intelliShader.setFloatUniform("uResolution", w.toFloat(), h.toFloat())
        glowShader.setFloatUniform("uILResolution", w.toFloat(), h.toFloat())
        postShader.setFloatUniform("uResolution", w.toFloat(), h.toFloat())
    }

    private fun updateUniforms(width: Int, height: Int, state: HyperOSBackdropState) {
        // IntelliLight
        intelliShader.setFloatUniform("uPower", uPower)
        intelliShader.setFloatUniform("uLightness", uLightness)
        for (i in 0 until 8) {
            intelliShader.setFloatUniform("uLight$i", lights[i][0], lights[i][1])
            intelliShader.setFloatUniform("uLightColor$i", lightColors[i])
        }

        // postprocessing（低分辨率坐标）
        postShader.setFloatUniform("uTime", postTime)
        postShader.setFloatUniform("uRippleMaskProgress", state.rippleProgress)
        postShader.setFloatUniform("uRippleMaskOpacity", state.rippleOpacity)
        postShader.setFloatUniform("uRippleMaskCenter", lowW * 0.5f, lowH * state.waveCenterY)
        postShader.setFloatUniform("uWaveProgress", state.waveProgress)
        postShader.setFloatUniform("uWaveOpacity", state.waveOpacity)
        postShader.setFloatUniform("uWaveCenter", lowW * 0.5f, lowH * state.waveCenterY)

        val half = state.buttonHalf * LOW_RES_SCALE
        val cx = state.buttonCenterX * LOW_RES_SCALE
        val cy = state.buttonCenterY * LOW_RES_SCALE
        val radius = state.buttonRadius * LOW_RES_SCALE
        postShader.setFloatUniform("uBtnCenter", cx, cy)
        postShader.setFloatUniform("uBtnHalfSize", half, half)
        postShader.setFloatUniform("uBtnRadius", radius)
        postShader.setFloatUniform("uShadowOpacity", if (half > 0f) state.buttonShadowAlpha else 0f)
        postShader.setFloatUniform("uShadowColor", lightColors[0])
        // 原版以按钮直径（half*2）为基准：
        //   spread=*0.155, blur=*0.057, offset=*0.3, causticBlur=*0.09
        val diameter = half * 2f
        postShader.setFloatUniform("uDropSpread", diameter * 0.155f)
        postShader.setFloatUniform("uDropBlur", diameter * 0.057f)
        postShader.setFloatUniform("uDropOffset", diameter * 0.3f, diameter * 0.3f)
        postShader.setFloatUniform("uDropScale", 1f)
        postShader.setFloatUniform("uDropOpacity", 0.5f)
        postShader.setFloatUniform("uCausticSpread", 0f)
        postShader.setFloatUniform("uCausticBlur", diameter * 0.09f)
        postShader.setFloatUniform("uCausticOffset", diameter * 0.3f, diameter * 0.3f)
        postShader.setFloatUniform("uCausticScale", 1f)
        postShader.setFloatUniform("uCausticOpacity", 1f)

        // 字标
        logoShader.setFloatUniform("uResolution", width.toFloat(), height.toFloat())
        logoShader.setFloatUniform("uBgResolution", lowW.toFloat(), lowH.toFloat())
        logoShader.setFloatUniform(
            "uMainLogoResolution",
            logoBitmap.width.toFloat(),
            logoBitmap.height.toFloat(),
        )
        val isTablet = width.toFloat() / density >= 600f
        val logoWidthDp = if (isTablet) 380f else LOGO_WIDTH_DP_PHONE
        logoShader.setFloatUniform("uLogoWidthRatio", logoWidthDp * density / width.toFloat())
        logoShader.setFloatUniform("uLogoCenterRatio", LOGO_CENTER_RATIO)
        logoShader.setFloatUniform("uMainLogoOpacity", state.logoOpacity)
        logoShader.setFloatUniform("uMainLogoScale", state.logoScale)
        logoShader.setFloatUniform("uMainLogoY", state.logoYRef)
        logoShader.setFloatUniform("uRippleMaskProgress", state.rippleProgress)
        logoShader.setFloatUniform("uRippleMaskOpacity", state.rippleOpacity)
        logoShader.setFloatUniform("uRippleMaskCenter", width * 0.5f, height * state.waveCenterY)
    }

    private fun drawMesh(canvas: Canvas, dt: Float) {
        val progress = lightProgress
        if (progress <= 0f) {
            // 与 MeshGradientPainter.drawStatic 相同：用初始控制点。
            for (i in 0 until 20) {
                meshPositions[i][0] = MESH_POINTS[i][0]
                meshPositions[i][1] = MESH_POINTS[i][1]
            }
        } else {
            meshAnimTime += dt * 0.8f
            for (i in 0 until 20) {
                val d = MESH_SPEEDS[i] * meshAnimTime + i
                meshPositions[i][0] = MESH_POINTS[i][0] +
                    MESH_OFFSETS[i][0] * kotlin.math.cos(d) * progress
                meshPositions[i][1] = MESH_POINTS[i][1] +
                    MESH_OFFSETS[i][1] * kotlin.math.sin(d) * progress
            }
        }
        buildAllPatches()

        meshVertexBuffer.rewind()
        meshIndexBuffer.rewind()
        val mesh = Mesh(
            meshSpec,
            Mesh.TRIANGLES,
            meshVertexBuffer,
            TOTAL_VERTS,
            meshIndexBuffer,
            RectF(0f, 0f, lowW.toFloat(), lowH.toFloat()),
        )
        meshPaint.shader = glowShader
        glowShader.setInputShader("inputShader", intelliShader)
        mesh.setFloatUniform("uResolution", lowW.toFloat(), lowH.toFloat())
        mesh.setFloatUniform("uILResolution", lowW.toFloat(), lowH.toFloat())
        for (i in 0 until 12) {
            mesh.setFloatUniform("uPX$i", meshPatchX[i])
            mesh.setFloatUniform("uPY$i", meshPatchY[i])
        }
        canvas.drawMesh(mesh, BlendMode.SRC_OVER, meshPaint)
    }

    private var lightProgress = 0f

    private fun drawLogo(canvas: Canvas, width: Int, height: Int, state: HyperOSBackdropState) {
        if (state.logoOpacity <= 0.001f) return
        val bg = bgShader ?: return

        logoShader.setInputShader("uBackground", bg)

        val logoWidthRatio = logoShaderWidthRatio(width)
        val texAspect = logoBitmap.width.toFloat() / logoBitmap.height.toFloat()
        val baseW = logoWidthRatio
        val baseH = baseW * (width.toFloat() / height.toFloat()) / texAspect
        val w = baseW * state.logoScale
        val h = baseH * state.logoScale
        val centerY = LOGO_CENTER_RATIO + state.logoYRef / REF_HEIGHT
        val left = (0.5f - w * 0.5f) * width
        val top = (centerY - h * 0.5f) * height
        val right = (0.5f + w * 0.5f) * width
        val bottom = (centerY + h * 0.5f) * height
        if (right <= left || bottom <= top) return

        val pad = state.logoBlur * 3f + 2f
        val l = max(0f, left - pad)
        val t = max(0f, top - pad)
        val r = min(width.toFloat(), right + pad)
        val b = min(height.toFloat(), bottom + pad)
        if (r <= l || b <= t) return

        // 必须按全屏尺寸绘制，fragCoord 才能与 uResolution / logo 位置对齐。
        logoNode.setPosition(0, 0, width, height)
        val lc = logoNode.beginRecording(width, height)
        lc.drawRect(0f, 0f, width.toFloat(), height.toFloat(), logoPaint)
        logoNode.endRecording()

        val blur = state.logoBlur
        if (blur > 0.1f) {
            if (blur != logoBlurApplied) {
                logoNode.setRenderEffect(RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP))
                logoBlurApplied = blur
            }
        } else if (logoBlurApplied >= 0f) {
            logoNode.setRenderEffect(null)
            logoBlurApplied = -1f
        }
        canvas.drawRenderNode(logoNode)
    }

    private fun logoShaderWidthRatio(width: Int): Float {
        val isTablet = width.toFloat() / density >= 600f
        return (if (isTablet) 380f else LOGO_WIDTH_DP_PHONE) * density / width
    }

    fun release() {
        meshTarget?.release()
        postTarget?.release()
        meshTarget = null
        postTarget = null
        meshBitmap = null
        bgShader = null
        logoNode.discardDisplayList()
    }

    // =================================================================================
    // 物理（IntelliLightPainter）
    // =================================================================================

    private fun initPhysics() {
        calibrateLightBias()
        newSpring(springFlame, 0f, 0f, 0.018f, 0.19000006f)
        newSpring(springOn, 0f, 0f, 0.018f, 0.19000006f)
        newSpring(springVolume, 0f, 0f, 0.026999999f, 0.31937504f)
        newSpring(springGlow, 0f, 0f, 0.026999999f, 0.31937504f)
        newSpring(springZoning, 1f, 0f, 0.018f, 0.19000006f)
        newSpring(springEnergy, 0f, 0f, 0.012f, 0.097500026f)
        newSpring(springLightness, 5f, 0f, 0.009f, 0.059099972f)
    }

    private fun calibrateLightBias() {
        val sums = FloatArray(8)
        val mins = FloatArray(8) { Float.MAX_VALUE }
        val maxs = FloatArray(8) { -Float.MAX_VALUE }
        val g1 = FloatArray(2)
        val g2 = FloatArray(2)
        for (step in 0 until 2000) {
            val f2 = step * 0.05f
            for (i in 0 until 8) {
                val i5 = i * 3
                val f3 = f2 * 0.05f
                val n1 = noise2Final(i5 - 8.5f, chipRandomOffset[i5] + f3, g1, g2)
                val n2 = noise2Final(i5 + 1 - 8.5f, chipRandomOffset[i5 + 1] + f3, g1, g2)
                val n3 = noise2Final(i5 + 2 - 8.5f, chipRandomOffset[i5 + 2] + f3, g1, g2)
                val a = n1 * 12.56637f
                val b = n2 * 12.56637f
                val c = n3 * 12.56637f
                val value = sin(c) * (-sin(b)) * sin(a) + kotlin.math.cos(c) * kotlin.math.cos(b)
                sums[i] += value
                if (value < mins[i]) mins[i] = value
                if (value > maxs[i]) maxs[i] = value
            }
        }
        for (i in 0 until 8) {
            val bias = sums[i] / 2000f
            lightXBias[i] = bias
            val spread = max(kotlin.math.abs(mins[i] - bias), kotlin.math.abs(maxs[i] - bias))
            lightXScale[i] = if (spread > 0.001f) 1f / spread else 1f
        }
    }

    private fun newSpring(s: Spring, value: Float, velocity: Float, maxAccel: Float, amount: Float) {
        s.value = value
        s.curVelocity = velocity
        s.maxAcceleration = maxAccel
        s.springAmount = amount
    }

    private fun update(dt: Float) {
        val maxIterations = max(1, (60 * dt).roundToInt())
        repeat(maxIterations) { updatePhysics(70f) }
        updateFragData()
        if (dt > 0f) {
            colorTime += dt * 0.8f
            if (settingFromLab == null) updatePaletteCycling()
            postTime += dt * postTimeDir
            if (postTime >= 2f) {
                postTime = 2f
                postTimeDir = -1f
            } else if (postTime <= 0f) {
                postTime = 0f
                postTimeDir = 1f
            }
        }
    }

    private fun updatePhysics(ms: Float) {
        updatePhysicsTick()
        finalizeStateForFrame()
    }

    private fun updatePhysicsTick() {
        val f = 0f // micPowerLevel
        val f2 = f * f * 0.7f + 0.7f
        updateSpring(springFlame, f2)
        updateSpring(springOn, 1f)
        val tickDelta = 1f / 60f
        updateSpring(springVolume, f)
        // 原版在 updateSpring(volumeSpring) 之后读取 volume。
        val volume = springVolume.value
        val onVelocity = springOn.curVelocity
        var f7 = 2.5f * tickDelta * volume
        val f8 = if (onVelocity >= 0f) 20f * onVelocity else 0f
        val f9 = 25f * tickDelta
        if (f7 > f9) f7 = f9
        updateSpring(springGlow, min(f8 * 0.3f + volume, 1.3f))
        updateSpring(springZoning, 1f)
        chipRotation += f7 * 0.5f + 0.7f * tickDelta
    }

    private fun updateSpring(s: Spring, target: Float) {
        val value = s.value
        val amount = s.springAmount
        val f4 = ((1f - amount) * value) + (target * amount) - value
        if (f4 == 0f) return
        val velocity = s.curVelocity
        val maxAccel = s.maxAcceleration
        val diff = f4 - velocity
        val f8 = when {
            diff > maxAccel -> velocity + maxAccel
            diff < -maxAccel -> velocity - maxAccel
            else -> velocity + diff
        }
        s.curVelocity = f8
        val applied = if (f4 >= 0f) {
            if (f4 < f8) s.curVelocity = f4
            f8
        } else {
            if (f8 < f4) s.curVelocity = f4
            f8
        }
        s.value = value + applied
    }

    private fun finalizeStateForFrame() {
        val g1 = FloatArray(2)
        val g2 = FloatArray(2)
        val grid = springZoning.value
        var i = 0
        var lightIndex = 0
        while (i < 24) {
            val f4 = chipRotation * 0.05f
            val n1 = noise2Final(i - 8.5f, chipRandomOffset[i] + f4, g1, g2)
            val n2 = noise2Final(i + 1 - 8.5f, chipRandomOffset[i + 1] + f4, g1, g2)
            val n3 = noise2Final(i + 2 - 8.5f, chipRandomOffset[i + 2] + f4, g1, g2)
            val a = n1 * 12.56637f
            val b = n2 * 12.56637f
            val c = n3 * 12.56637f
            val sinA = sin(a)
            val cosA = kotlin.math.cos(a)
            val sinB = sin(b)
            val cosB = kotlin.math.cos(b)
            val sinC = sin(c)
            val cosC = ((-sinB) * sinC * sinA) + (kotlin.math.cos(c) * cosB)
            var f6 = (cosC - lightXBias[lightIndex]) * lightXScale[lightIndex]
            var f7 = (-cosA) * sinC
            if (grid > 1e-4f) {
                val targetX: Float
                val targetY: Float
                val baseY: Float
                if (lightIndex <= 3) {
                    targetX = 0.3f * f6
                    targetY = 0.22f * f7
                    baseY = 0.35f
                } else {
                    targetX = 0.3f * f6
                    targetY = 0.1f * f7
                    baseY = -0.31f
                }
                f6 += (targetX - f6) * grid
                f7 += ((targetY + baseY) - f7) * grid
            }
            lights[lightIndex][0] = f6 * 0.9f
            lights[lightIndex][1] = f7 * 0.9f
            lightIndex++
            i += 3
        }
        repulse()
    }

    private fun repulse() {
        val minDist = 0.5f
        val strength = 1f
        for (i in 0 until 8) {
            for (j in i + 1 until 8) {
                val dx = lights[i][0] - lights[j][0]
                val dy = lights[i][1] - lights[j][1]
                val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                if (dist < minDist && dist > 0.001f) {
                    val t = 1f - dist / minDist
                    val force = t * t * strength
                    val fx = dx * force
                    val fy = dy * force
                    lights[i][0] += fx
                    lights[i][1] += fy
                    lights[j][0] -= fx
                    lights[j][1] -= fy
                }
            }
        }
    }

    private fun updateFragData() {
        uPower = springGlow.value
        uLightness = springLightness.value + 10f
    }

    // =================================================================================
    // 调色
    // =================================================================================

    private fun updatePaletteCycling() {
        if (colorTime < 3f) return
        val next = (((floor((colorTime - 3f) / 3f)).toInt()) + 1) % labPalettes.size
        if (next == paletteIndex) return
        paletteIndex = next
        for (i in 0 until 8) {
            animateLightColor(i, labPalettes[next][i], phaseOffsets[i] * 3f)
        }
    }

    private fun animateLightColor(index: Int, to: FloatArray, delaySec: Float) {
        fromLab[index][0] = currentLab[index][0]
        fromLab[index][1] = currentLab[index][1]
        fromLab[index][2] = currentLab[index][2]
        targetLab[index][0] = to[0]
        targetLab[index][1] = to[1]
        targetLab[index][2] = to[2]
        transStart[index] = colorTime + delaySec
    }

    private fun refreshLightColors() {
        for (i in 0 until 8) {
            val t = ((colorTime - transStart[i]) / 3f).coerceIn(0f, 1f)
            currentLab[i][0] = fromLab[i][0] + (targetLab[i][0] - fromLab[i][0]) * t
            currentLab[i][1] = fromLab[i][1] + (targetLab[i][1] - fromLab[i][1]) * t
            currentLab[i][2] = fromLab[i][2] + (targetLab[i][2] - fromLab[i][2]) * t
            val c = lab2rgb(currentLab[i])
            lightColors[i][0] = c[0]
            lightColors[i][1] = c[1]
            lightColors[i][2] = c[2]
        }
    }

    // =================================================================================
    // enterSettingStateGlobal：进入语言页时光色收束到 #F7F7F7，进度由 bgOut 驱动（0..1）。
    // =================================================================================

    private var settingFromLab: Array<FloatArray>? = null
    private val settingTargetLab = rgb2lab(floatArrayOf(0.969f, 0.969f, 0.969f))

    private fun beginSettingState() {
        settingFromLab = Array(8) { currentLab[it].copyOf() }
    }

    private fun applySettingState(blend: Float) {
        val from = settingFromLab ?: return
        // blend 由 bgOut 直接驱动，这里只做插值。
        val t = blend.coerceIn(0f, 1f)
        for (i in 0 until 8) {
            val src = from[i]
            currentLab[i][0] = src[0] + (settingTargetLab[0] - src[0]) * t
            currentLab[i][1] = src[1] + (settingTargetLab[1] - src[1]) * t
            currentLab[i][2] = src[2] + (settingTargetLab[2] - src[2]) * t
            val c = lab2rgb(currentLab[i])
            lightColors[i][0] = c[0]
            lightColors[i][1] = c[1]
            lightColors[i][2] = c[2]
        }
    }

    // =================================================================================
    // 网格
    // =================================================================================

    private fun buildAllPatches() {
        for (row in 0 until 4) {
            for (col in 0 until 3) {
                val patch = row * 3 + col
                val i4 = row * 4 + col
                val i5 = (row + 1) * 4 + col
                val i6 = i4 + 1
                val i7 = i5 + 1
                buildPatch(
                    meshPositions[i4][0], meshPositions[i5][0], meshPositions[i6][0], meshPositions[i7][0],
                    0f, 0f, 0f, 0f, 0.33333334f, 0.33333334f, 0.33333334f, 0.33333334f,
                    meshPatchX[patch],
                )
                buildPatch(
                    meshPositions[i4][1], meshPositions[i5][1], meshPositions[i6][1], meshPositions[i7][1],
                    0.25f, 0.25f, 0.25f, 0.25f, 0f, 0f, 0f, 0f,
                    meshPatchY[patch],
                )
            }
        }
    }

    private fun buildPatch(
        f: Float, f2: Float, f3: Float, f4: Float,
        f5: Float, f6: Float, f7: Float, f8: Float,
        f9: Float, f10: Float, f11: Float, f12: Float,
        out: FloatArray,
    ) {
        out[0] = f
        out[1] = f2
        out[2] = f5
        out[3] = f6
        out[4] = f3
        out[5] = f4
        out[6] = f7
        out[7] = f8
        out[8] = f9
        out[9] = f10
        out[10] = 0f
        out[11] = 0f
        out[12] = f11
        out[13] = f12
        out[14] = 0f
        out[15] = 0f
    }

    private fun buildVertexBuffer(): java.nio.FloatBuffer {
        val buffer = java.nio.ByteBuffer.allocateDirect(TOTAL_VERTS * 12)
            .order(java.nio.ByteOrder.nativeOrder())
            .asFloatBuffer()
        for (patch in 0 until 12) {
            for (y in 0 until 20) {
                for (x in 0 until 20) {
                    // 与 ROM 一致：uvPatch.x = 外层索引，uvPatch.y = 内层索引
                    buffer.put(y / 19f)
                    buffer.put(x / 19f)
                    buffer.put(patch.toFloat())
                }
            }
        }
        buffer.rewind()
        return buffer
    }

    private fun buildIndexBuffer(): java.nio.ShortBuffer {
        val buffer = java.nio.ByteBuffer.allocateDirect(TOTAL_INDICES * 2)
            .order(java.nio.ByteOrder.nativeOrder())
            .asShortBuffer()
        for (patch in 0 until 12) {
            val base = patch * VERTS_PER_PATCH
            for (y in 0 until 19) {
                for (x in 0 until 19) {
                    val i0 = y * 20 + base + x
                    buffer.put(i0.toShort())
                    buffer.put((i0 + 20).toShort())
                    buffer.put((i0 + 1).toShort())
                    buffer.put((i0 + 1).toShort())
                    buffer.put((i0 + 20).toShort())
                    buffer.put((i0 + 21).toShort())
                }
            }
        }
        buffer.rewind()
        return buffer
    }

    private companion object {
        const val VERTS_PER_PATCH = 400
        const val TOTAL_VERTS = 4800
        const val TOTAL_INDICES = 25992

        val MESH_POINTS = arrayOf(
            floatArrayOf(-0.09f, -0.02f), floatArrayOf(0.4f, -0.03f),
            floatArrayOf(0.72f, -0.04f), floatArrayOf(1.09f, -0.04f),
            floatArrayOf(-0.09f, 0.26f), floatArrayOf(0.33f, 0.32f),
            floatArrayOf(0.72f, 0.36f), floatArrayOf(1.09f, 0.25f),
            floatArrayOf(-0.09f, 0.5f), floatArrayOf(0.33f, 0.66f),
            floatArrayOf(0.71f, 0.65f), floatArrayOf(1.09f, 0.5f),
            floatArrayOf(-0.09f, 0.8f), floatArrayOf(0.29f, 0.87f),
            floatArrayOf(0.82f, 0.85f), floatArrayOf(1.09f, 0.75f),
            floatArrayOf(-0.09f, 1.06f), floatArrayOf(0.4f, 1.06f),
            floatArrayOf(0.72f, 1.05f), floatArrayOf(1.09f, 1.06f),
        )
        val MESH_OFFSETS = arrayOf(
            floatArrayOf(0f, 0f), floatArrayOf(0.1f, 0f), floatArrayOf(0f, 0f), floatArrayOf(0f, 0f),
            floatArrayOf(0f, 0.09f), floatArrayOf(0.15f, 0.14f), floatArrayOf(0.13f, 0.13f), floatArrayOf(0f, 0f),
            floatArrayOf(0f, 0.09f), floatArrayOf(0.1f, 0.09f), floatArrayOf(0.08f, 0.1f), floatArrayOf(0f, 0f),
            floatArrayOf(0f, 0f), floatArrayOf(0.1f, 0f), floatArrayOf(0f, 0f), floatArrayOf(0f, 0f),
            floatArrayOf(0f, 0f), floatArrayOf(0f, 0f), floatArrayOf(0f, 0f), floatArrayOf(0f, 0f),
        )
        val MESH_SPEEDS = floatArrayOf(
            1f, 1f, 1f, 1f, 1f, 0.8f, 1f, 1f, 1f, -1f,
            1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f,
        )

        val PERM = intArrayOf(
            151, 160, 137, 91, 90, 15, 131, 13, 201, 95, 96, 53, 194, 233, 7, 225,
            140, 36, 103, 30, 69, 142, 8, 99, 37, 240, 21, 10, 23, 190, 6, 148,
            247, 120, 234, 75, 0, 26, 197, 62, 94, 252, 219, 203, 117, 35, 11, 32,
            57, 177, 33, 88, 237, 149, 56, 87, 174, 20, 125, 136, 171, 168, 68, 175,
            74, 165, 71, 134, 139, 48, 27, 166, 77, 146, 158, 231, 83, 111, 229, 122,
            60, 211, 133, 230, 220, 105, 92, 41, 55, 46, 245, 40, 244, 102, 143, 54,
            65, 25, 63, 161, 1, 216, 80, 73, 209, 76, 132, 187, 208, 89, 18, 169,
            200, 196, 135, 130, 116, 188, 159, 86, 164, 100, 109, 198, 173, 186, 3, 64,
            52, 217, 226, 250, 124, 123, 5, 202, 38, 147, 118, 126, 255, 82, 85, 212,
            207, 206, 59, 227, 47, 16, 58, 17, 182, 189, 28, 42, 223, 183, 170, 213,
            119, 248, 152, 2, 44, 154, 163, 70, 221, 153, 180, 155, 167, 43, 172, 9,
            129, 22, 39, 253, 19, 98, 108, 110, 79, 113, 224, 232, 178, 185, 112, 104,
            218, 246, 97, 228, 251, 34, 242, 193, 238, 210, 144, 12, 191, 179, 162, 241,
            81, 51, 145, 235, 249, 14, 239, 107, 49, 192, 214, 31, 181, 199, 106, 157,
            184, 84, 204, 176, 115, 121, 50, 45, 127, 4, 150, 254, 138, 236, 205, 93,
            222, 114, 67, 29, 24, 72, 243, 141, 128, 195, 78, 66, 215, 61, 156, 180,
        )
        val PERM512 = IntArray(512) { PERM[it and 255] }

        fun noise2Final(f: Float, f2: Float, g1: FloatArray, g2: FloatArray): Float {
            val i = f.toInt() - if (f <= 0.0) 1 else 0
            val j = f2.toInt() - if (f2 <= 0.0) 1 else 0
            val fx = f - i
            val fy = f2 - j
            val x1 = fx - 1f
            val y1 = fy - 1f
            val u = fx * fx * fx * (((fx * 6f) - 15f) * fx + 10f)
            val v = fy * fy * fy * (((6f * fy) - 15f) * fy + 10f)
            val p = PERM512
            val pi = p[j and 255]
            val ii = i and 255
            val iNext = i + 1
            val lo1 = p[pi + ii]
            val hi1 = p[(pi + iNext) and 255]
            val pj = p[(j + 1) and 255]
            val lo2 = p[ii + pj]
            val hi2 = p[(pj + iNext) and 255]
            calcGrad(lo1, hi1, fx, fy, x1, y1, g1, false)
            calcGrad(lo2, hi2, fx, fy, x1, y1, g2, true)
            val low = g1[1] + (g2[1] - g1[1]) * v
            val high = g1[0] + (g2[0] - g1[0]) * v
            return (low + u * (high - low)) * 0.507f
        }

        /** 与 ROM 的 calcGrad / calcGrad2 保持一致（second=true 时使用 y-1）。 */
        fun calcGrad(lo: Int, hi: Int, fx: Float, fy: Float, x1: Float, y1: Float, out: FloatArray, second: Boolean) {
            val b4 = lo and 4
            val b2 = lo and 2
            val b1 = lo and 1
            val h4 = hi and 4
            val h2 = hi and 2
            val h1 = hi and 1

            val edge = if (second) y1 else fy
            var f5 = if (b4 != 0) x1 else edge
            var f6 = if (h4 != 0) fx else edge
            var f3 = x1
            var f = fx
            if (b4 != 0) f3 = edge
            if (h4 != 0) f = edge
            val f7 = if (b2 != 0) -2f else 2f
            val f8 = if (h2 != 0) -2f else 2f
            if (b1 != 0) f3 = -f3
            if (h1 != 0) f = -f
            out[0] = f7 * f5 + f3
            out[1] = f8 * f6 + f
        }
    }
}

private class Spring {
    var value = 0f
    var curVelocity = 0f
    var maxAcceleration = 0f
    var springAmount = 0f
}

// =====================================================================================
// 颜色工具（与 IntelliLightPainter 一致：sRGB <-> CIELAB）
// =====================================================================================

private val WHITE = floatArrayOf(95.047f, 100f, 108.883f)

private fun hex2rgb(hex: String): FloatArray {
    val s = if (hex.startsWith("#")) hex.substring(1) else hex
    return floatArrayOf(
        s.substring(0, 2).toInt(16) / 255f,
        s.substring(2, 4).toInt(16) / 255f,
        s.substring(4, 6).toInt(16) / 255f,
    )
}

private fun linearize(f: Float): Float =
    if (f > 0.04045f) Math.pow(((f + 0.055f) / 1.055f).toDouble(), 2.4).toFloat() else f / 12.92f

private fun delinearize(f: Float): Float =
    if (f > 0.0031308f) Math.pow(f.toDouble(), 0.4166666666666667).toFloat() * 1.055f - 0.055f else f * 12.92f

private fun labF(f: Float): Float =
    if (f > 0.008856f) Math.cbrt(f.toDouble()).toFloat() else f * 7.787f + 0.13793103f

private fun labFInv(f: Float): Float {
    val f2 = f * f * f
    return if (f2 > 0.008856f) f2 else (f - 0.13793103f) / 7.787f
}

private fun rgb2lab(rgb: FloatArray): FloatArray {
    val r = linearize(rgb[0]) * 100f
    val g = linearize(rgb[1]) * 100f
    val b = linearize(rgb[2]) * 100f
    val x = 0.4124f * r + 0.3576f * g + 0.1805f * b
    val y = 0.2126f * r + 0.7152f * g + 0.0722f * b
    val z = 0.0193f * r + 0.1192f * g + 0.9505f * b
    val fx = labF(x / WHITE[0])
    val fy = labF(y / WHITE[1])
    val fz = labF(z / WHITE[2])
    return floatArrayOf(116f * fy - 16f, (fx - fy) * 500f, (fy - fz) * 200f)
}

private fun lab2rgb(lab: FloatArray): FloatArray {
    val fy = (lab[0] + 16f) / 116f
    val fx = lab[1] / 500f + fy
    val fz = fy - lab[2] / 200f
    val x = labFInv(fx) * WHITE[0] / 100f
    val y = labFInv(fy) * WHITE[1] / 100f
    val z = labFInv(fz) * WHITE[2] / 100f
    return floatArrayOf(
        min(1f, max(0f, delinearize(3.2406f * x + (-1.5372f) * y + (-0.4986f) * z))),
        min(1f, max(0f, delinearize((-0.9689f) * x + 1.8758f * y + 0.0415f * z))),
        min(1f, max(0f, delinearize(0.0557f * x + (-0.204f) * y + 1.057f * z))),
    )
}

// =====================================================================================
// shader 源码（直接取自 Provision.apk res/raw/*.glsl）
// =====================================================================================

private const val MESH_FRAG_SHADER = """
uniform float2 uILResolution;
float2 main(const Varyings v, out float4 color) {
    color = float4(1.0);
    return v.globalUV * uILResolution;
}
"""

private val MESH_VERT_SHADER: String = buildString {
    for (i in 0 until 12) {
        append("uniform float uPX$i[16];\nuniform float uPY$i[16];\n")
    }
    append(
        """
uniform float2 uResolution;

float evalP(float m[16], float u, float v) {
    float u3=u*u*u,u2=u*u,v3=v*v*v,v2=v*v;
    float4 HU=float4(2*u3-3*u2+1,-2*u3+3*u2,u3-2*u2+u,u3-u2);
    float4 HV=float4(2*v3-3*v2+1,-2*v3+3*v2,v3-2*v2+v,v3-v2);
    float4 r;
    r.x=HU.x*m[0]+HU.y*m[4]+HU.z*m[8]+HU.w*m[12];
    r.y=HU.x*m[1]+HU.y*m[5]+HU.z*m[9]+HU.w*m[13];
    r.z=HU.x*m[2]+HU.y*m[6]+HU.z*m[10]+HU.w*m[14];
    r.w=HU.x*m[3]+HU.y*m[7]+HU.z*m[11]+HU.w*m[15];
    return dot(r,HV);
}

""",
    )
    for (axis in arrayOf("X", "Y")) {
        append("float evalP$axis(int idx,float u,float v){\n")
        for (i in 0 until 12) {
            append(if (i == 0) "    if" else "    else if")
            append("(idx==$i)return evalP(uP$axis$i,u,v);\n")
        }
        append("    return 0.0;\n}\n\n")
    }
    append(
        """
Varyings main(const Attributes attrs) {
    Varyings vOut;
    float u=attrs.uvPatch.x, v=attrs.uvPatch.y;
    int pIdx=int(attrs.uvPatch.z);
    float x=evalPX(pIdx,u,v);
    float y=evalPY(pIdx,u,v);
    vOut.position=float2(x*uResolution.x,(1.0-y)*uResolution.y);
    int pRow=pIdx/3;
    int pCol=pIdx-pRow*3;
    float gU=(float(pCol)*19.0+u*19.0)/57.0;
    float gV=(float(pRow)*19.0+v*19.0)/76.0;
    vOut.globalUV=float2(gU,gV);
    return vOut;
}
""",
    )
}

private const val INTELLI_SHADER = """
uniform float2 uResolution;
uniform float uPower;
uniform float uLightness;
uniform float3 uBgColor;

uniform float2 uLight0;  uniform float3 uLightColor0;
uniform float2 uLight1;  uniform float3 uLightColor1;
uniform float2 uLight2;  uniform float3 uLightColor2;
uniform float2 uLight3;  uniform float3 uLightColor3;
uniform float2 uLight4;  uniform float3 uLightColor4;
uniform float2 uLight5;  uniform float3 uLightColor5;
uniform float2 uLight6;  uniform float3 uLightColor6;
uniform float2 uLight7;  uniform float3 uLightColor7;

half3 applyLight(half2 pos, half2 lightPos, half3 lightColor, half3 current) {
    half dist = length(lightPos - pos);
    half s = smoothstep(1.0, 0.0, dist * 2.0);
    return mix(current, lightColor, s);
}

half4 main(float2 fragCoord) {
    float2 vUv = fragCoord / uResolution;
    half2 uv = half2(vUv.x - 0.5, 0.5 - vUv.y);

    half mixValue = mix(0.75, 0.775, half(uLightness));

    half3 col = half3(uBgColor);

    col = applyLight(uv, half2(uLight0), half3(uLightColor0), col);
    col = applyLight(uv, half2(uLight1), half3(uLightColor1), col);
    col = applyLight(uv, half2(uLight2), half3(uLightColor2), col);
    col = applyLight(uv, half2(uLight3), half3(uLightColor3), col);
    col = applyLight(uv, half2(uLight4), half3(uLightColor4), col);
    col = applyLight(uv, half2(uLight5), half3(uLightColor5), col);
    col = applyLight(uv, half2(uLight6), half3(uLightColor6), col);
    col = applyLight(uv, half2(uLight7), half3(uLightColor7), col);

    col = min(half3(1.0), col);

    half brightness = 1.0 + half(uPower) * 0.25;
    half luminance = dot(col, half3(0.2126, 0.7153, 0.0722));
    half3 mixColor = mix(half3(luminance), col, half3(brightness)) * mixValue;

    return half4(mixColor, 1.0);
}
"""

private const val GLOW_SHADER = """
uniform shader inputShader;
uniform float2 uILResolution;

half mitchell(half x) {
    half ax = abs(x);
    half ax2 = ax * ax;
    half ax3 = ax2 * ax;
    half inner = step(ax, 1.0) * ((7.0 * ax3 - 12.0 * ax2 + 5.333) / 6.0);
    half outer = step(1.0, ax) * step(ax, 2.0) *
                 ((-2.333 * ax3 + 12.0 * ax2 - 20.0 * ax + 10.667) / 6.0);
    return inner + outer;
}

half4 sampleMitchell(float2 uv) {
    float2 texSize = uILResolution;
    float2 coord = uv * texSize - 0.5;
    half2 f = half2(fract(coord));
    float2 base = floor(coord);
    float2 maxCoord = texSize - 1.0;

    half wy0 = mitchell(-1.0 - f.y);
    half wy1 = mitchell(-f.y);
    half wy2 = mitchell(1.0 - f.y);
    half wy3 = mitchell(2.0 - f.y);

    half wx0 = mitchell(-1.0 - f.x);
    half wx1 = mitchell(-f.x);
    half wx2 = mitchell(1.0 - f.x);
    half wx3 = mitchell(2.0 - f.x);

    half4 result = half4(0.0);
    half totalWeight = 0.0;

    float y0 = clamp(base.y - 1.0, 0.0, maxCoord.y) + 0.5;
    float y1 = clamp(base.y,       0.0, maxCoord.y) + 0.5;
    float y2 = clamp(base.y + 1.0, 0.0, maxCoord.y) + 0.5;
    float y3 = clamp(base.y + 2.0, 0.0, maxCoord.y) + 0.5;

    float x0 = clamp(base.x - 1.0, 0.0, maxCoord.x) + 0.5;
    float x1 = clamp(base.x,       0.0, maxCoord.x) + 0.5;
    float x2 = clamp(base.x + 1.0, 0.0, maxCoord.x) + 0.5;
    float x3 = clamp(base.x + 2.0, 0.0, maxCoord.x) + 0.5;

    half w;
    w = wx0 * wy0; result += w * half4(inputShader.eval(float2(x0, y0))); totalWeight += w;
    w = wx1 * wy0; result += w * half4(inputShader.eval(float2(x1, y0))); totalWeight += w;
    w = wx2 * wy0; result += w * half4(inputShader.eval(float2(x2, y0))); totalWeight += w;
    w = wx3 * wy0; result += w * half4(inputShader.eval(float2(x3, y0))); totalWeight += w;

    w = wx0 * wy1; result += w * half4(inputShader.eval(float2(x0, y1))); totalWeight += w;
    w = wx1 * wy1; result += w * half4(inputShader.eval(float2(x1, y1))); totalWeight += w;
    w = wx2 * wy1; result += w * half4(inputShader.eval(float2(x2, y1))); totalWeight += w;
    w = wx3 * wy1; result += w * half4(inputShader.eval(float2(x3, y1))); totalWeight += w;

    w = wx0 * wy2; result += w * half4(inputShader.eval(float2(x0, y2))); totalWeight += w;
    w = wx1 * wy2; result += w * half4(inputShader.eval(float2(x1, y2))); totalWeight += w;
    w = wx2 * wy2; result += w * half4(inputShader.eval(float2(x2, y2))); totalWeight += w;
    w = wx3 * wy2; result += w * half4(inputShader.eval(float2(x3, y2))); totalWeight += w;

    w = wx0 * wy3; result += w * half4(inputShader.eval(float2(x0, y3))); totalWeight += w;
    w = wx1 * wy3; result += w * half4(inputShader.eval(float2(x1, y3))); totalWeight += w;
    w = wx2 * wy3; result += w * half4(inputShader.eval(float2(x2, y3))); totalWeight += w;
    w = wx3 * wy3; result += w * half4(inputShader.eval(float2(x3, y3))); totalWeight += w;

    return result / totalWeight;
}

half gradientNoise(half2 uv) {
    return fract(52.9829 * fract(dot(uv, half2(0.06711, 0.00584))));
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / uILResolution;
    half3 color = sampleMitchell(uv).rgb;
    color += (1.0 / 255.0) * gradientNoise(half2(fragCoord)) - (0.5 / 255.0);
    return half4(color, 1.0);
}
"""

private const val POST_SHADER = """
uniform shader uMeshGradient;

uniform float2 uResolution;
uniform float  uTime;
uniform float  uRippleMaskProgress;
uniform float  uRippleMaskOpacity;
uniform float2 uRippleMaskCenter;

uniform float  uWaveProgress;
uniform float  uWaveOpacity;
uniform float2 uWaveCenter;

uniform float2 uBtnCenter;
uniform float2 uBtnHalfSize;
uniform float  uBtnRadius;
uniform float  uShadowOpacity;
uniform float3 uShadowColor;
uniform float  uDropSpread;
uniform float  uDropBlur;
uniform float2 uDropOffset;
uniform float  uDropScale;
uniform float  uDropOpacity;
uniform float  uCausticSpread;
uniform float  uCausticBlur;
uniform float2 uCausticOffset;
uniform float  uCausticScale;
uniform float  uCausticOpacity;

half luminance(half3 color) {
    return dot(color, half3(0.2126, 0.7152, 0.0722));
}

half calculateRippleMask(float2 xy, float2 center, half progress, half opacity) {
    float2 rippleScale = float2(1.0, 0.95);
    half dist = half(length((xy - center) * rippleScale));
    float maxRadius = 0.0;
    maxRadius = max(maxRadius, length((float2(0.0, 0.0) - center) * rippleScale));
    maxRadius = max(maxRadius, length((float2(uResolution.x, 0.0) - center) * rippleScale));
    maxRadius = max(maxRadius, length((float2(0.0, uResolution.y) - center) * rippleScale));
    maxRadius = max(maxRadius, length((uResolution - center) * rippleScale));
    // 黑幕过渡带宽度取最远角距离，前沿随 progress 从中心推到屏幕外。
    half width = half(maxRadius);
    half u = mix(-width * 0.5, half(maxRadius), progress);
    half b = 1.0 - smoothstep(0.0, 1.0, (dist - u) / width);
    return b * opacity;
}

half calculateRippleWave(float2 xy, float2 center, half progress, half opacity) {
    float2 rippleScale = float2(1.0, 0.95);
    half dist = half(length((xy - center) * rippleScale));
    float maxRadius = length((float2(uResolution.x, 0.0) - center) * rippleScale);
    half radius = mix(half(0.0), half(maxRadius), progress);
    half waveDist = abs(dist - radius);
    half halo = exp(-pow(waveDist / half(60.0), half(2.0)));
    half ring = min(halo, half(1.0));
    return ring * opacity;
}

float hash2D(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.13);
    p3 += dot(p3, p3.yzx + 3.333);
    return fract((p3.x + p3.y) * p3.z);
}

float valueNoise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash2D(i);
    float b = hash2D(i + float2(1.0, 0.0));
    float c = hash2D(i + float2(0.0, 1.0));
    float d = hash2D(i + float2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbmNoise(float2 p) {
    float v = 0.5 * valueNoise(p);
    p *= 2.01;
    v += 0.25 * valueNoise(p);
    return v * 1.333;
}

half boxSdf(half2 p, half2 b, half r) {
    half2 d = abs(p) - b + r;
    return min(max(d.x, d.y), 0.0) + length(max(d, half2(0.0))) - r;
}

half drawInnerGlow(half d, half strength) {
    return clamp(exp(d * strength) * step(d, 0.0), 0.0, 1.0);
}

half buttonSdf(half2 xy, half2 center, half2 halfSize, half radius) {
    half2 p = xy - center;
    half2 d = abs(p) - halfSize + radius;
    return min(max(d.x, d.y), 0.0) + length(max(d, half2(0.0))) - radius;
}

half sdfExpFalloff(half sdf, half blurWidth) {
    return exp(-max(sdf, 0.0) / max(blurWidth, 0.001));
}

half4 drawSoftShadow(float2 xy, float2 center, float2 halfSize, float radius,
                     float spread, float blur, float2 offset,
                     float opacity, half3 tint, float scale, float maxDispersion) {
    float2 scaledHalf = halfSize * scale;
    float scaledRadius = min(max(radius * scale, 1.0), min(scaledHalf.x, scaledHalf.y));

    half baseSdf = buttonSdf(half2(xy), half2(center), half2(scaledHalf), half(scaledRadius));
    half edgeAa = 1.0;
    half outsideMask = smoothstep(-edgeAa, edgeAa, baseSdf);

    float energy = scaledRadius / (scaledRadius + max(blur, 1.0) * 0.01);

    float2 offsetCenter = center + offset;

    float2 dir = offsetCenter - center;
    float dirLen = length(dir);
    dir = dirLen > 0.0001 ? dir / dirLen : float2(0.0, -1.0);

    float2 p = xy - offsetCenter;
    float drift = dot(p, dir);
    float drift01 = clamp((drift + scaledRadius) / max(2.0 * scaledRadius, 0.001), 0.0, 1.0);
    float dispersion = mix(1.0, maxDispersion, drift01);
    float dispersionEnergy = 1.0 / mix(1.0, 2.0, drift01);

    float shapeScale = 1.0 - clamp(blur / max(scaledRadius, 1.0) * 4.0, 0.0, 1.0);
    float2 shrunkHalf = max(scaledHalf * shapeScale, float2(0.0));
    float shrunkR = max(1.0, scaledRadius * shapeScale);

    half sdf = (buttonSdf(half2(xy), half2(offsetCenter), half2(shrunkHalf), half(shrunkR)) - half(spread)) / half(dispersion);
    half alpha = sdfExpFalloff(sdf, half(blur)) * outsideMask * half(opacity) * half(energy) * half(dispersionEnergy);

    return half4(tint * alpha, alpha);
}

half4 blendNormal(half4 src, half4 dst) {
    half3 c = src.rgb + dst.rgb * (1.0 - src.a);
    half a = src.a + dst.a * (1.0 - src.a);
    return half4(c, a);
}

half4 blendScreen(half4 src, half4 dst) {
    return half4(
        1.0 - (1.0 - src.rgb) * (1.0 - dst.rgb),
        src.a + dst.a * (1.0 - src.a)
    );
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / uResolution;
    float flippedY = 1.0 - uv.y;

    half4 color = half4(uMeshGradient.eval(fragCoord));
    color.rgb *= color.a;

    half rippleMask = calculateRippleMask(fragCoord, uRippleMaskCenter,
        half(uRippleMaskProgress), half(uRippleMaskOpacity));

    color = mix(half4(0.0, 0.0, 0.0, 1.0), color, rippleMask);

    half wave = calculateRippleWave(fragCoord, uWaveCenter, half(uWaveProgress), half(uWaveOpacity));
    color = blendScreen(half4(half3(wave), wave), color);

    half2 center = half2(uResolution * 0.5);
    half sdf = boxSdf(half2(fragCoord) - center, center, 0.0) / 100.0;

    float2 noiseUV = float2(uv.x, flippedY);
    float2 noiseCoord = noiseUV * 0.9 + float2(uTime * 0.3, uTime * 0.21);
    half noiseMod = half(smoothstep(0.0, 1.0, fbmNoise(noiseCoord)));

    half innerGlow = drawInnerGlow(sdf, 3.0) * noiseMod;
    innerGlow = mix(innerGlow, 1.0, smoothstep(0.02, 0.0, -sdf));
    innerGlow = mix(1.0, innerGlow, smoothstep(0.0, 0.8, flippedY));
    innerGlow = mix(0.0, innerGlow, smoothstep(0.2, 0.75, luminance(color.rgb)));
    color = mix(color, half4(1.0, 1.0, 1.0, 1.0), innerGlow * smoothstep(0.6, 1.0, rippleMask));

    if (uShadowOpacity > 0.001) {
        half4 shadow = drawSoftShadow(fragCoord, uBtnCenter, uBtnHalfSize, uBtnRadius,
            uDropSpread, uDropBlur, uDropOffset,
            uDropOpacity * uShadowOpacity, half3(uShadowColor), uDropScale, 10.0);
        color = blendNormal(shadow, color);

        half4 caustic = drawSoftShadow(fragCoord, uBtnCenter, uBtnHalfSize, uBtnRadius,
            uCausticSpread, uCausticBlur, uCausticOffset,
            uCausticOpacity * uShadowOpacity, half3(1.0), uCausticScale, 4.0);
        color = blendScreen(caustic, color);
    }

    return color;
}
"""

private const val LOGO_SHADER = """
uniform shader uBackground;
uniform shader uMainLogo;
uniform shader uMainLogoUdf;

uniform float2 uResolution;
uniform float2 uBgResolution;
uniform float2 uMainLogoResolution;
uniform float  uLogoWidthRatio;
uniform float  uLogoCenterRatio;
uniform float  uMainLogoOpacity;
uniform float  uMainLogoScale;
uniform float  uMainLogoY;
uniform float  uMainLogoInsetElevation;
uniform float  uRippleMaskProgress;
uniform float  uRippleMaskOpacity;
uniform float2 uRippleMaskCenter;

const float REF_HEIGHT = 2608.0;

half luminance(half3 color) {
    return dot(color, half3(0.2126, 0.7152, 0.0722));
}

half calculateRippleMask(float2 xy, float2 center, half progress, half opacity) {
    float2 rippleScale = float2(1.0, 0.95);
    half dist = half(length((xy - center) * rippleScale));
    // 与后处理黑幕同步收窄软边，字标底色的揭示范围保持一致。
    half width = half(length(uResolution) * 0.225);
    float maxRadius = 0.0;
    maxRadius = max(maxRadius, length((float2(0.0, 0.0) - center) * rippleScale));
    maxRadius = max(maxRadius, length((float2(uResolution.x, 0.0) - center) * rippleScale));
    maxRadius = max(maxRadius, length((float2(0.0, uResolution.y) - center) * rippleScale));
    maxRadius = max(maxRadius, length((uResolution - center) * rippleScale));
    half u = mix(-width * 0.5, half(maxRadius), progress);
    half b = 1.0 - smoothstep(0.0, 1.0, (dist - u) / width);
    return b * opacity;
}

half overlayChannel(half base, half blend) {
    return base < 0.5
        ? 2.0 * base * blend
        : 1.0 - 2.0 * (1.0 - base) * (1.0 - blend);
}

half4 computeLogoColor(half3 backdrop) {
    half3 c0 = half3(64.0 / 255.0);
    half a0 = 0.52;
    half lum0 = luminance(c0);
    half3 lumBlended = clamp(backdrop + (lum0 - luminance(backdrop)), 0.0, 1.0);
    half3 rgb0 = mix(backdrop, lumBlended, a0);

    half3 c1 = half3(204.0 / 255.0);
    half a1 = 0.30;
    half3 blended1 = half3(
        overlayChannel(rgb0.r, c1.r),
        overlayChannel(rgb0.g, c1.g),
        overlayChannel(rgb0.b, c1.b)
    );
    half3 rgb1 = mix(rgb0, blended1, a1);

    half3 c2 = half3(77.0 / 255.0);
    half a2 = 0.75;
    half3 rgb2 = min(rgb1 + c2 * a2, half3(1.0));

    half a3 = 0.20;
    half3 rgb3 = min(rgb2 + half3(a3), half3(1.0));

    half alpha = a0;
    alpha = alpha + a1 * (1.0 - alpha);
    alpha = min(alpha + a2, 1.0);
    alpha = min(alpha + a3, 1.0);

    return half4(rgb3, alpha);
}

half4 blendScreen(half4 src, half4 dst) {
    return half4(
        1.0 - (1.0 - src.rgb) * (1.0 - dst.rgb),
        src.a + dst.a * (1.0 - src.a)
    );
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / uResolution;

    float texAspect = uMainLogoResolution.x / uMainLogoResolution.y;
    float2 baseLogoSize = float2(uLogoWidthRatio, 0.0);
    baseLogoSize.y = baseLogoSize.x * (uResolution.x / uResolution.y) / texAspect;
    float2 logoSize = baseLogoSize * uMainLogoScale;
    float2 logoCenter = float2(0.5, uLogoCenterRatio);
    logoCenter.y += uMainLogoY / REF_HEIGHT;

    float2 logoStart = logoCenter - logoSize * 0.5;
    float2 st = (uv - logoStart) / logoSize;

    if (st.x < 0.0 || st.x > 1.0 || st.y < 0.0 || st.y > 1.0) {
        return half4(0.0);
    }

    float2 bgCoord = uv * uBgResolution;
    half4 bgColor = half4(uBackground.eval(bgCoord));
    bgColor.rgb *= bgColor.a;
    half rippleMask = calculateRippleMask(fragCoord, uRippleMaskCenter,
        half(uRippleMaskProgress), half(uRippleMaskOpacity));
    bgColor = mix(half4(0.0, 0.0, 0.0, 1.0), bgColor, rippleMask);
    half3 backdrop = bgColor.rgb;

    float2 texCoord = st * uMainLogoResolution;
    half4 tex = half4(uMainLogo.eval(texCoord));
    half4 logoTint = computeLogoColor(backdrop);
    half a = tex.a * half(uMainLogoOpacity) * logoTint.a;
    half4 result = half4(logoTint.rgb * a, a);

    half udf = half4(uMainLogoUdf.eval(texCoord)).r;

    half udfR = half4(uMainLogoUdf.eval(texCoord + float2(1.0, 0.0))).r;
    half udfL = half4(uMainLogoUdf.eval(texCoord - float2(1.0, 0.0))).r;
    half udfD = half4(uMainLogoUdf.eval(texCoord + float2(0.0, 1.0))).r;
    half udfU = half4(uMainLogoUdf.eval(texCoord - float2(0.0, 1.0))).r;
    half2 grad = half2(udfR - udfL, udfD - udfU);
    half2 edgeNormal = length(grad) > 0.0001 ? normalize(grad) : half2(0.0);

    half insetWidth = mix(0.5, 0.02, half(uMainLogoInsetElevation));

    {
        half2 lightDir = normalize(half2(0.3, 0.6));
        half facing = clamp(-dot(edgeNormal, lightDir), 0.0, 1.0);
        half falloff = smoothstep(insetWidth, 0.0, udf);
        half insetAlpha = facing * falloff * tex.a;
        half4 insetColor = half4(half3(insetAlpha), insetAlpha) * half(uMainLogoOpacity);
        result = blendScreen(insetColor, result);
    }

    {
        half2 lightDir = normalize(half2(-0.488, -0.488));
        half facing = clamp(-dot(edgeNormal, lightDir), 0.0, 1.0);
        half falloff = smoothstep(insetWidth, 0.0, udf);
        half insetAlpha = facing * falloff * tex.a;
        half4 insetColor = half4(half3(insetAlpha), insetAlpha) * half(uMainLogoOpacity);
        result = blendScreen(insetColor, result);
    }

    return result;
}
"""
