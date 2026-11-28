package com.haooz.chedule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.haooz.chedule.i18n.CommonStr
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.overlaydialog.overlayDialogBackdrop
import com.haooz.chedule.ui.activities.setting.LocalTabletSettingsPaneChrome
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.LocalNativeDocumentChrome
import com.haooz.chedule.ui.utils.hostVerticalBarEdge
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.ChevronBackward
import com.haooz.nexioui.topappbar.CollapsibleTopAppBar
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topbarmaterial.LocalTopBarMaterial
import com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurTopBar
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.topappbar.rememberSharedScrollBehavior
import com.haooz.nexioui.topbarmaterial.rememberTopBarMaterialState
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.overscroll.LocalOverScrollState
import com.haooz.nexioui.overscroll.OverScrollState

/** 顶部糊带基准高度（不含状态栏）。 */
internal val PageBlurBaseHeight: Dp = 72.dp

/** 默认采样指纹：页面静止不动，只有折叠动画、内容滚动与 [PageRecordOnChange] 上报会改像素。 */
private object StaticPageRecordKey

/**
 * 页内采样失效口：页内异步加载、展开折叠、开关等改变采样像素的状态变好后调用。
 * 滚动与折叠动画由脚手架自动跟踪，页内不必重复上报。
 */
val LocalPageRecordInvalidator = compositionLocalOf<() -> Unit> { {} }

/**
 * 声明这段内容的采样指纹：任一 [keys] 变化就重录采样层。
 * 必须在读得到这些状态的层级声明——键变了本段才会重组，否则报不上来。
 */
@Composable
fun PageRecordOnChange(vararg keys: Any?) {
    val invalidate = LocalPageRecordInvalidator.current
    SideEffect { invalidate() }
}

/** 存在头部组件（搜索框、分段控件）时，顶部糊带的额外高度。 */
internal val HeaderComponentBlurExtra: Dp = 72.dp

/** 标题下方的固定头部内容（分段控件、搜索框等），统一顶到折叠标题之下并随标题让出高度。 */
@Composable
fun PageHeaderContent(
    paddingValues: PaddingValues,
    scrollBehavior: SharedScrollBehavior?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .padding(
                top = paddingValues.calculateTopPadding() +
                    CollapsibleTopAppBarDefaults.CollapsedHeight,
            )
            .collapsibleTopInset(scrollBehavior)
            .fillMaxWidth(),
        content = content,
    )
}

/** 全屏文档页脚手架：折叠大标题顶栏、玻璃返回按钮与内容采样层；内容录制进 [GlassBackdrop] 供顶栏按钮与浮层折射。
 * @param recordKey 采样层结构指纹；默认按静止页处理（只随折叠动画、内容滚动、页内 [PageRecordOnChange] 与重组重录），
 *   传 null 表示每帧重录（确实在逐帧动效的页面）；非空键须覆盖所有改变采样像素的因素。
 * @param mustRecord 调用方的补充录制条件（自动录制已覆盖折叠动画与内容滚动）；与它们一起在绘制期求值。
 * @param pageBlurDp 页面级模糊半径（dp，绘制期取值），0 不模糊；各层独立，不糊掉页内浮层。
 * @param chromeBlocked 浮层是否接管顶栏；为 true 时拦下点击并转给 [onChromeBlockedTap]。
 * @param endAction 顶栏右侧动作，第三参数为采样层。
 * @param overlay 覆盖整页的浮层，绘制在顶栏之上并跟随页面级模糊。
 * @param headerOverlay 标题下方的固定头部内容，与顶栏按钮共用材质状态。
 */
@Composable
fun DocumentPageScaffold(
    title: String,
    onBack: () -> Unit,
    recordKey: Any? = StaticPageRecordKey,
    mustRecord: (() -> Boolean)? = null,
    pageBlurDp: (() -> Float)? = null,
    chromeBlocked: Boolean = false,
    onChromeBlockedTap: () -> Unit = {},
    endAction: (@Composable (backdropAlpha: Float, shadowAlpha: Float, backdrop: GlassBackdrop) -> Unit)? = null,
    overlay: (@Composable BoxScope.(liquidGlassBackdrop: GlassBackdrop) -> Unit)? = null,
    headerOverlay: (@Composable (backdrop: GlassBackdrop, scrollBehavior: SharedScrollBehavior) -> Unit)? = null,
    content: @Composable (scrollBehavior: SharedScrollBehavior, liquidGlassBackdrop: GlassBackdrop) -> Unit,
) {
    val nativeChrome = LocalNativeDocumentChrome.current
    val nativeBarInset = (nativeChrome?.barInset ?: 0.0).dp
    val showNavigationActions = nativeChrome == null
    val paneChrome = LocalTabletSettingsPaneChrome.current
    // 平板右栏由宿主避让横向 insets，页内再加 safeDrawing 会造成左右不对称。
    val horizontalSafeInsets = if (paneChrome.hostHandlesHorizontalInsets) {
        Modifier
    } else {
        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    }
    val backgroundColor = NexioTheme.colorScheme.surface
    val primaryColor = NexioTheme.colorScheme.primary
    val tintArgb = remember(primaryColor) { primaryColor.toArgb().toLong() }

    SideEffect {
        nativeChrome?.title = title
        nativeChrome?.tintArgb = tintArgb
    }

    val liquidGlassBackdrop = rememberLayerBackdrop()
    // 弹窗采样层统一由 overlayDialogBackdrop 判：分栏宿主提供了整页层就用整页的，
    val pageBackdrop = overlayDialogBackdrop(liquidGlassBackdrop)
    val scrollBehavior = rememberSharedScrollBehavior()
    // 每页独立的 overscroll 作用域：内容与顶栏必须读同一个实例，否则越界回弹无法驱动顶栏材质。
    val pageOverScrollState = remember { OverScrollState() }
    // 折叠动画与内容滚动都会改采样像素：按两个位移量的帧差判断，只在绘制期求值，不触发重组。
    // 滚动位移不只在折叠阶段变化，折叠后继续滚动也必须重录，否则顶栏玻璃停在上一次录制的内容上。
    // 调用方还能追加条件（如列表滚动中）。
    val docMustRecord: () -> Boolean = remember(scrollBehavior, mustRecord) {
        var lastHeightOffset = Float.NaN
        var lastContentOffset = Float.NaN
        {
            val heightOffset = scrollBehavior.state.heightOffset
            val contentOffset = scrollBehavior.state.contentOffset
            val moved = heightOffset != lastHeightOffset || contentOffset != lastContentOffset
            lastHeightOffset = heightOffset
            lastContentOffset = contentOffset
            moved || mustRecord?.invoke() == true
        }
    }
    // 两个模糊图层各自持有一份 RenderEffect 缓存，半径不变时复用同一实例。
    val topBarBlur = rememberPageBlurModifier(pageBlurDp)
    val overlayBlur = rememberPageBlurModifier(pageBlurDp)
    // 页内状态（异步数据、展开态、开关）变化不经过调用方重组，只能在页内用 [PageRecordOnChange] 上报；
    // 这里把上报次数并进指纹，让采样层跟着重录。
    var pageContentVersion by remember { mutableIntStateOf(0) }
    val invalidatePageRecord = remember { { pageContentVersion += 1 } }
    val resolvedRecordKey: Any? = if (recordKey == null) {
        null
    } else {
        remember(recordKey, pageContentVersion) { listOf(recordKey, pageContentVersion) }
    }

    CompositionLocalProvider(
        LocalOverScrollState provides pageOverScrollState,
        LocalPageRecordInvalidator provides invalidatePageRecord,
    ) {
        // 全站统一的材质判据：按钮玻璃与阴影都从这里取值。
        val material = rememberTopBarMaterialState(scrollBehavior)
        Scaffold(
            modifier = Modifier
                .background(backgroundColor)
                .then(horizontalSafeInsets)
                .consumeWindowInsets(PaddingValues(top = nativeBarInset)),
            topBar = {},
        ) { paddingValues ->
            Box(modifier = Modifier.fillMaxSize()) {
                val pageScope = this

                // 采样层只包内容：顶栏按钮与浮层在层外，避免玻璃采样到自身。
                Box(
                    modifier = if (AppMaterialSettings.isNoneTier()) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxSize()
                            .layerBackdrop(
                                liquidGlassBackdrop,
                                recordKey = resolvedRecordKey,
                                mustRecord = docMustRecord,
                            )
                    }
                ) {
                    content(scrollBehavior, pageBackdrop)
                }

                // 顶栏独立成层：页面级模糊糊不到标题，而整页共用一个模糊层又会把页内浮层一起糊掉。
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(topBarBlur)
                ) {
                    ProgressiveBlurTopBar(
                        backdrop = liquidGlassBackdrop,
                        // 有头部组件时加高糊带，先盖住组件再淡出。
                        height = if (headerOverlay == null) {
                            Dp.Unspecified
                        } else {
                            PageBlurBaseHeight +
                                (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() -
                                    nativeBarInset).coerceAtLeast(0.dp) +
                                HeaderComponentBlurExtra
                        },
                        topInsetAdjustment = nativeBarInset,
                        noTopStatusBar = hostVerticalBarEdge(),
                    ) {
                        CollapsibleTopAppBar(
                            title = title,
                            largeTitle = title,
                            // 平板右栏的标题锁定为折叠态。
                            showLargeTitle = if (paneChrome.forceCollapsedTitle) false else null,
                            modifier = Modifier,
                            scrollBehavior = scrollBehavior,
                            materialState = material,
                            contentPadding = {},
                            startAction = if (showNavigationActions && paneChrome.showBackButton) {
                                { backdropAlpha, shadowAlpha ->
                                    IconButton(
                                        onClick = onBack,
                                        backdrop = liquidGlassBackdrop,
                                        icon = NexioIcons.ChevronBackward,
                                        contentDescription = CommonStr.back(),
                                        performHapticFeedback = false,
                                        iconSize = 25.dp,
                                        iconOffset = DpOffset(x = (-2).dp, y = 0.dp),
                                        backdropAlpha = backdropAlpha,
                                        shadowAlpha = shadowAlpha,
                                    )
                                }
                            } else null,
                            endAction = if (showNavigationActions) {
                                endAction?.let { action ->
                                    { backdropAlpha, shadowAlpha ->
                                        action(backdropAlpha, shadowAlpha, liquidGlassBackdrop)
                                    }
                                }
                            } else null,
                        )
                    }

                    // 页面浮层接管顶栏时，拦下糊带内的返回 / 更多，点击交给浮层退出。
                    if (chromeBlocked) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onChromeBlockedTap,
                                )
                        )
                    }
                }

                if (headerOverlay != null) {
                    PageHeaderContent(
                        paddingValues = paddingValues,
                        scrollBehavior = scrollBehavior,
                    ) {
                        // 头部组件与顶栏按钮共用材质状态，保证同一帧出现。
                        CompositionLocalProvider(LocalTopBarMaterial provides material) {
                            headerOverlay(liquidGlassBackdrop, scrollBehavior)
                        }
                    }
                }

                if (overlay != null) {
                    // 浮层叠在整页之上，同样吃页面级模糊，避免糊掉的页面上突兀地留一块清晰区域。
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(overlayBlur)
                    ) {
                        overlay.invoke(pageScope, liquidGlassBackdrop)
                    }
                }
            }
        }
    }
}

/**
 * 页面级模糊修饰符：整块内容渲染进独立图层后整体模糊。
 *
 * 半径绘制期读取、动画期逐帧生效但不重组；半径不变时复用同一 [BlurEffect]。
 */
@Composable
private fun rememberPageBlurModifier(blurDp: (() -> Float)?): Modifier {
    if (blurDp == null) return Modifier
    val supported = remember { isRenderEffectSupported() }
    val cache = remember { BlurEffectCache() }
    val currentBlurDp = rememberUpdatedState(blurDp)
    return remember(cache) {
        Modifier.graphicsLayer {
            val blurDpValue = currentBlurDp.value?.invoke() ?: 0f
            val radiusPx = if (supported && blurDpValue > 0.01f) blurDpValue.dp.toPx() else 0f
            val effect = cache.get(radiusPx)
            if (renderEffect !== effect) renderEffect = effect
        }
    }
}

/** 按半径缓存 [BlurEffect]：半径未变化时返回同一实例，避免重复设置图层效果。 */
private class BlurEffectCache {
    private var radiusPx = Float.NaN
    private var effect: BlurEffect? = null

    fun get(radiusPx: Float): BlurEffect? {
        if (radiusPx != this.radiusPx) {
            this.radiusPx = radiusPx
            effect = if (radiusPx > 0f) {
                BlurEffect(null, radiusPx, radiusPx, TileMode.Clamp)
            } else {
                null
            }
        }
        return effect
    }
}
