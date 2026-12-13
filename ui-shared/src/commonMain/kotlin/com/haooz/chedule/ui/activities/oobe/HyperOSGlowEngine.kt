/** HyperOS 4 欢迎页背景：共享正向网格光场、低分辨率后处理与全分辨率字标。 */
package com.haooz.chedule.ui.activities.oobe

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Canvas as BitmapCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.VertexMode
import androidx.compose.ui.graphics.Vertices
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.SystemRegion
import com.haooz.chedule.uishared.resources.Res
import com.haooz.chedule.uishared.resources.nexio_wordmark_en_logo
import com.haooz.chedule.uishared.resources.nexio_wordmark_en_udf
import com.haooz.chedule.uishared.resources.nexio_wordmark_hk_logo
import com.haooz.chedule.uishared.resources.nexio_wordmark_hk_udf
import com.haooz.chedule.uishared.resources.nexio_wordmark_jp_logo
import com.haooz.chedule.uishared.resources.nexio_wordmark_jp_udf
import com.haooz.chedule.uishared.resources.nexio_wordmark_tw_logo
import com.haooz.chedule.uishared.resources.nexio_wordmark_tw_udf
import com.haooz.chedule.uishared.resources.nexio_wordmark_zh_logo
import com.haooz.chedule.uishared.resources.nexio_wordmark_zh_udf
import com.haooz.softglass.platform.isRenderEffectSupported
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource
import top.yukonga.miuix.kmp.shader.RuntimeShader
import top.yukonga.miuix.kmp.shader.asComposeShader
import top.yukonga.miuix.kmp.shader.isRuntimeShaderSupported
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// =====================================================================================
// 入口
// =====================================================================================

/** 字标纹理：按区域选本地化文案，跟随系统或显式语言偏好。 */
private data class WordmarkResources(val logo: DrawableResource, val udf: DrawableResource)

private fun currentWordmarkRes(): WordmarkResources = when (AppLanguage.wordmarkRegion) {
    SystemRegion.ZH_CN -> WordmarkResources(Res.drawable.nexio_wordmark_zh_logo, Res.drawable.nexio_wordmark_zh_udf)
    SystemRegion.ZH_TW -> WordmarkResources(Res.drawable.nexio_wordmark_tw_logo, Res.drawable.nexio_wordmark_tw_udf)
    SystemRegion.ZH_HK -> WordmarkResources(Res.drawable.nexio_wordmark_hk_logo, Res.drawable.nexio_wordmark_hk_udf)
    SystemRegion.JA -> WordmarkResources(Res.drawable.nexio_wordmark_jp_logo, Res.drawable.nexio_wordmark_jp_udf)
    SystemRegion.OTHER -> WordmarkResources(Res.drawable.nexio_wordmark_en_logo, Res.drawable.nexio_wordmark_en_udf)
}

/** active=false 时整层已透明；frozen 仅停时钟，退场仍绘制最后一帧。 */
@Composable
internal fun HyperOSWelcomeBackdrop(
    state: HyperOSBackdropState,
    modifier: Modifier,
    active: Boolean = true,
    frozen: Boolean = false,
) {
    val wordmark = currentWordmarkRes()
    val logo = imageResource(wordmark.logo)
    val udf = if (isRuntimeShaderSupported()) imageResource(wordmark.udf) else null
    val density = LocalDensity.current.density
    val engine = remember(logo, udf, density) { HyperOSGlowEngine(logo, udf, density) }
    val postLayer = rememberGraphicsLayer()
    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(engine, active, frozen) {
        if (!active || frozen) return@LaunchedEffect
        engine.resetClock()
        while (true) withFrameNanos { frame = it }
    }
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            if (active) engine.drawField(this, postLayer, frame, state, frozen)
        }
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                val radius = state.logoBlur
                renderEffect = if (radius > 0.1f && state.logoOpacity > 0.001f && isRenderEffectSupported()) {
                    BlurEffect(null, radius, radius, TileMode.Clamp)
                } else null
            },
        ) {
            if (active && state.logoOpacity > 0.001f) {
                frame // 字标采样随光色更新，在绘制阶段订阅。
                engine.drawLogo(this, state)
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

private class HyperOSGlowEngine(
    private val logoBitmap: ImageBitmap,
    udfBitmap: ImageBitmap?,
    private val density: Float,
) {
    // ---------- 物理状态（IntelliLightPainter.Physics） ----------
    private val springFlame = SpringSkia()
    private val springOn = SpringSkia()
    private val springVolume = SpringSkia()
    private val springGlow = SpringSkia()
    private val springZoning = SpringSkia()
    private val springEnergy = SpringSkia()
    private val springLightness = SpringSkia()
    private val lights = Array(8) { FloatArray(2) }

    private var chipRotation = 0f
    // 固定种子按原版 2000 步标定的均值与逆振幅，不在每次进入欢迎/完成页时重新采样。
    private val lightXBias = floatArrayOf(
        0.014157542f, 0.059622217f, 0.43998376f, 0.17611521f,
        0.090856686f, 0.12005536f, 0.0061947918f, -0.009828722f,
    )
    private val lightXScale = floatArrayOf(
        0.9861065f, 0.9450211f, 0.69757277f, 0.85146916f,
        0.9174249f, 0.8930299f, 0.99426275f, 0.99026734f,
    )
    private val chipRandomOffset = floatArrayOf(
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

    // ---------- 时间 ----------
    private var postTime = 0f
    private var postTimeDir = 1f
    private var lastNano = 0L
    private var physicsFrames = 0f

    private val postShader = udfBitmap?.let { RuntimeShader(POST_SHADER) }
    private val logoShader = udfBitmap?.let {
        RuntimeShader(LOGO_SHADER).apply {
            setInputShader("uMainLogo", ImageShader(logoBitmap))
            setInputShader("uMainLogoUdf", ImageShader(it))
            setFloatUniform("uMainLogoInsetElevation", 0.83f)
        }
    }

    // ---------- 网格（AdmissionAnimator 的双三次曲面） ----------
    private var meshAnimTime = 0f
    private val meshPositions = Array(20) { FloatArray(2) }
    private val mesh = GlowMesh()
    private val meshPaint = Paint().apply { color = Color.White }
    private var field: ImageBitmap? = null
    private lateinit var fieldCanvas: BitmapCanvas

    init {
        initPhysics()
        updatePhysics()
        updateFragData()
    }

    fun resetClock() {
        lastNano = 0L
    }

    private fun tick(now: Long, state: HyperOSBackdropState) {
        val dt = if (lastNano == 0L) 0f else ((now - lastNano) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastNano = now
        updateMesh(dt, state.lightProgress)
        update(dt)
        // settingProgress 0→1 收束到 #F7F7F7，返回时退回 0；归零后恢复流光调色循环
        val settingBlend = state.settingProgress
        if (settingBlend > 0.0005f) {
            if (settingFromLab == null) beginSettingState()
            applySettingState(settingBlend)
        } else {
            if (settingFromLab != null) {
                // 退出白化：把当前颜色直接定成调色起点，避免跳到另一个色板。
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
    }

    fun drawField(
        scope: DrawScope,
        postLayer: GraphicsLayer,
        frame: Long,
        state: HyperOSBackdropState,
        frozen: Boolean,
    ) = with(scope) {
        if (size.isEmpty()) return@with
        val w = max(1, (size.width * LOW_RES_SCALE).roundToInt())
        val h = max(1, (size.height * LOW_RES_SCALE).roundToInt())
        val cached = field?.takeIf { it.width == w && it.height == h }
        val bitmap = cached ?: ImageBitmap(w, h).also {
            field = it
            fieldCanvas = BitmapCanvas(it)
        }
        // 退场期间即使父级重新录制也只复用最后一帧；窗口换尺寸时仍需填满新画布。
        if (!frozen || cached == null) {
            tick(frame, state)
            mesh.update(meshPositions, w, h, lights, lightColors, uPower, uLightness)
            fieldCanvas.drawVertices(mesh.vertices, BlendMode.Modulate, meshPaint)
            if (postShader != null) {
                // Skia 的 ImageShader 持有快照，两层在本帧共用形变后的光色。
                val background = ImageShader(bitmap)
                postShader.setInputShader("uMeshGradient", background)
                logoShader?.setInputShader("uBackground", background)
                updateUniforms(postShader, w, h, state)
                postLayer.compositingStrategy = CompositingStrategy.Offscreen
                postLayer.record(size = IntSize(w, h)) {
                    drawRect(ShaderBrush(postShader.asComposeShader()))
                }
            }
        }
        if (postShader == null) {
            drawImage(bitmap, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()))
        } else {
            scale(size.width / w, size.height / h, pivot = Offset.Zero) { drawLayer(postLayer) }
        }
    }

    fun drawLogo(scope: DrawScope, state: HyperOSBackdropState) = with(scope) {
        val bitmap = field ?: return@with
        if (size.isEmpty()) return@with
        val width = size.width.roundToInt()
        val height = size.height.roundToInt()
        val logoWidth = width * logoShaderWidthRatio(width) * state.logoScale
        val logoHeight = logoWidth * logoBitmap.height / logoBitmap.width
        val top = height * (LOGO_CENTER_RATIO + state.logoYRef / REF_HEIGHT) - logoHeight / 2
        val left = (width - logoWidth) / 2
        if (logoShader == null) {
            drawImage(
                logoBitmap,
                dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                dstSize = IntSize(logoWidth.roundToInt(), logoHeight.roundToInt()),
                alpha = state.logoOpacity,
                colorFilter = ColorFilter.tint(Color(0xFF454367)),
            )
        } else {
            updateLogoUniforms(logoShader, width, height, bitmap, state)
            drawRect(
                brush = ShaderBrush(logoShader.asComposeShader()),
                topLeft = Offset(left, top),
                size = Size(logoWidth, logoHeight),
            )
        }
    }

    private fun updateMesh(dt: Float, lightProgress: Float) {
        if (lightProgress <= 0f) {
            for (i in 0 until 20) {
                meshPositions[i][0] = MESH_POINTS[i][0]
                meshPositions[i][1] = MESH_POINTS[i][1]
            }
        } else {
            meshAnimTime += dt * 0.8f
            for (i in 0 until 20) {
                val d = MESH_SPEEDS[i] * meshAnimTime + i
                meshPositions[i][0] = MESH_POINTS[i][0] +
                    MESH_OFFSETS[i][0] * kotlin.math.cos(d) * lightProgress
                meshPositions[i][1] = MESH_POINTS[i][1] +
                    MESH_OFFSETS[i][1] * kotlin.math.sin(d) * lightProgress
            }
        }
    }

    private fun updateUniforms(postShader: RuntimeShader, lowW: Int, lowH: Int, state: HyperOSBackdropState) {
        val fs = LOW_RES_SCALE
        postShader.setFloatUniform("uResolution", lowW.toFloat(), lowH.toFloat())
        postShader.setFloatUniform("uTime", postTime)
        postShader.setFloatUniform("uRippleMaskProgress", state.rippleProgress)
        postShader.setFloatUniform("uRippleMaskOpacity", state.rippleOpacity)
        postShader.setFloatUniform("uRippleMaskCenter", lowW * 0.5f, lowH * state.waveCenterY)
        postShader.setFloatUniform("uWaveProgress", state.waveProgress)
        postShader.setFloatUniform("uWaveOpacity", state.waveOpacity)
        postShader.setFloatUniform("uWaveCenter", lowW * 0.5f, lowH * state.waveCenterY)

        val half = state.buttonHalf * fs
        postShader.setFloatUniform("uBtnCenter", state.buttonCenterX * fs, state.buttonCenterY * fs)
        postShader.setFloatUniform("uBtnHalfSize", half, half)
        postShader.setFloatUniform("uBtnRadius", state.buttonRadius * fs)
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
    }

    private fun updateLogoUniforms(
        logoShader: RuntimeShader, width: Int, height: Int, bitmap: ImageBitmap, state: HyperOSBackdropState,
    ) {
        val logoWidthRatio = logoShaderWidthRatio(width)
        logoShader.setFloatUniform("uResolution", width.toFloat(), height.toFloat())
        logoShader.setFloatUniform("uBgResolution", bitmap.width.toFloat(), bitmap.height.toFloat())
        logoShader.setFloatUniform(
            "uMainLogoResolution",
            logoBitmap.width.toFloat(),
            logoBitmap.height.toFloat(),
        )
        logoShader.setFloatUniform("uLogoWidthRatio", logoWidthRatio)
        logoShader.setFloatUniform("uLogoCenterRatio", LOGO_CENTER_RATIO)
        logoShader.setFloatUniform("uMainLogoOpacity", state.logoOpacity)
        logoShader.setFloatUniform("uMainLogoScale", state.logoScale)
        logoShader.setFloatUniform("uMainLogoY", state.logoYRef)
        logoShader.setFloatUniform("uRippleMaskProgress", state.rippleProgress)
        logoShader.setFloatUniform("uRippleMaskOpacity", state.rippleOpacity)
        logoShader.setFloatUniform("uRippleMaskCenter", width * 0.5f, height * state.waveCenterY)
    }

    private fun logoShaderWidthRatio(width: Int): Float {
        val isTablet = width.toFloat() / density >= 600f
        return (if (isTablet) 380f else LOGO_WIDTH_DP_PHONE) * density / width
    }

    // =================================================================================
    // 物理（IntelliLightPainter）
    // =================================================================================

    private fun initPhysics() {
        newSpring(springFlame, 0f, 0f, 0.018f, 0.19000006f)
        newSpring(springOn, 0f, 0f, 0.018f, 0.19000006f)
        newSpring(springVolume, 0f, 0f, 0.026999999f, 0.31937504f)
        newSpring(springGlow, 0f, 0f, 0.026999999f, 0.31937504f)
        newSpring(springZoning, 1f, 0f, 0.018f, 0.19000006f)
        newSpring(springEnergy, 0f, 0f, 0.012f, 0.097500026f)
        newSpring(springLightness, 5f, 0f, 0.009f, 0.059099972f)
    }

    private fun newSpring(s: SpringSkia, value: Float, velocity: Float, maxAccel: Float, amount: Float) {
        s.value = value
        s.curVelocity = velocity
        s.maxAcceleration = maxAccel
        s.springAmount = amount
    }

    private fun update(dt: Float) {
        // 固定 60Hz 物理步进，绘制更频繁或重复录制同一帧时不重复推进。
        physicsFrames += 60f * dt
        while (physicsFrames >= 1f) {
            updatePhysics()
            physicsFrames -= 1f
        }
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

    private fun updatePhysics() {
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

    private fun updateSpring(s: SpringSkia, target: Float) {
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

    private companion object {
        // AdmissionAnimator 的 5×4 控制点：双三次补丁的角点与扰动参数，原样取自 ROM。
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

private class SpringSkia {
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

// 注：commonMain 里没有 java.lang.Math（iOS 目标会编译失败），一律用 kotlin.math
private fun linearize(f: Float): Float =
    if (f > 0.04045f) ((f + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat() else f / 12.92f

private fun delinearize(f: Float): Float =
    if (f > 0.0031308f) f.toDouble().pow(0.4166666666666667).toFloat() * 1.055f - 0.055f else f * 12.92f

private fun labF(f: Float): Float =
    // kotlin.math 无 cbrt；Lab 的输入恒为非负，用 pow(1/3) 等价
    if (f > 0.008856f) f.toDouble().pow(1.0 / 3.0).toFloat() else f * 7.787f + 0.13793103f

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
// 光场后处理与字标着色器（基于 Provision 的 GLSL）
// =====================================================================================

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

half calculateRippleMask(float2 xy, float2 center, float2 resolution, half progress, half opacity) {
    float2 rippleScale = float2(1.0, 0.95);
    half dist = half(length((xy - center) * rippleScale));
    float maxRadius = 0.0;
    maxRadius = max(maxRadius, length((float2(0.0, 0.0) - center) * rippleScale));
    maxRadius = max(maxRadius, length((float2(resolution.x, 0.0) - center) * rippleScale));
    maxRadius = max(maxRadius, length((float2(0.0, resolution.y) - center) * rippleScale));
    maxRadius = max(maxRadius, length((resolution - center) * rippleScale));
    // 黑幕过渡带宽度取最远角距离，前沿随 progress 从中心推到屏幕外。
    half width = half(maxRadius);
    half u = mix(-width * 0.5, half(maxRadius), progress);
    half b = 1.0 - smoothstep(0.0, 1.0, (dist - u) / width);
    return b * opacity;
}

half calculateRippleWave(float2 xy, float2 center, float2 resolution, half progress, half opacity) {
    float2 rippleScale = float2(1.0, 0.95);
    half dist = half(length((xy - center) * rippleScale));
    float maxRadius = length((float2(resolution.x, 0.0) - center) * rippleScale);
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
    float2 xy = fragCoord;
    float2 fieldRes = uResolution;
    float2 uv = xy / fieldRes;
    float flippedY = 1.0 - uv.y;

    half4 color = half4(uMeshGradient.eval(fragCoord));
    color.rgb *= color.a;

    half rippleMask = calculateRippleMask(xy, uRippleMaskCenter, fieldRes,
        half(uRippleMaskProgress), half(uRippleMaskOpacity));

    color = mix(half4(0.0, 0.0, 0.0, 1.0), color, rippleMask);

    half wave = calculateRippleWave(xy, uWaveCenter, fieldRes, half(uWaveProgress), half(uWaveOpacity));
    color = blendScreen(half4(half3(wave), wave), color);

    half2 center = half2(fieldRes * 0.5);
    half sdf = boxSdf(half2(xy) - center, center, 0.0) / 100.0;

    float2 noiseUV = float2(uv.x, flippedY);
    float2 noiseCoord = noiseUV * 0.9 + float2(uTime * 0.3, uTime * 0.21);
    half noiseMod = half(smoothstep(0.0, 1.0, fbmNoise(noiseCoord)));

    half innerGlow = drawInnerGlow(sdf, 3.0) * noiseMod;
    innerGlow = mix(innerGlow, 1.0, 1.0 - smoothstep(0.0, 0.02, -sdf));
    innerGlow = mix(1.0, innerGlow, smoothstep(0.0, 0.8, flippedY));
    innerGlow = mix(0.0, innerGlow, smoothstep(0.2, 0.75, luminance(color.rgb)));
    color = mix(color, half4(1.0, 1.0, 1.0, 1.0), innerGlow * smoothstep(0.6, 1.0, rippleMask));

    if (uShadowOpacity > 0.001) {
        half4 shadow = drawSoftShadow(xy, uBtnCenter, uBtnHalfSize, uBtnRadius,
            uDropSpread, uDropBlur, uDropOffset,
            uDropOpacity * uShadowOpacity, half3(uShadowColor), uDropScale, 10.0);
        color = blendNormal(shadow, color);

        half4 caustic = drawSoftShadow(xy, uBtnCenter, uBtnHalfSize, uBtnRadius,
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
        half falloff = 1.0 - smoothstep(0.0, insetWidth, udf);
        half insetAlpha = facing * falloff * tex.a;
        half4 insetColor = half4(half3(insetAlpha), insetAlpha) * half(uMainLogoOpacity);
        result = blendScreen(insetColor, result);
    }

    {
        half2 lightDir = normalize(half2(-0.488, -0.488));
        half facing = clamp(-dot(edgeNormal, lightDir), 0.0, 1.0);
        half falloff = 1.0 - smoothstep(0.0, insetWidth, udf);
        half insetAlpha = facing * falloff * tex.a;
        half4 insetColor = half4(half3(insetAlpha), insetAlpha) * half(uMainLogoOpacity);
        result = blendScreen(insetColor, result);
    }

    return result;
}
"""

/** 供 JVM 冒烟测试用：确认 shader 能被 SkSL 编译器接受。 */
internal val HYPER_OS_SHADER_SOURCES = listOf(
    POST_SHADER,
    LOGO_SHADER,
)
