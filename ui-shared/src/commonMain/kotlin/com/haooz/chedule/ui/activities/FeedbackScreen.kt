/** 应用内反馈（表单页）- Screen */
package com.haooz.chedule.ui.activities

import com.haooz.nexioui.button.ButtonDefaults
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.platform.AppInfo
import com.haooz.chedule.data.platform.FeedbackClient
import com.haooz.chedule.data.platform.FeedbackKind
import com.haooz.chedule.data.platform.currentDeviceInfo
import com.haooz.chedule.i18n.FeedbackStr
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.uishared.resources.Res
import io.github.alexzhirkevich.compottie.Lottie
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.dynamic.createLottieDynamicProperties
import io.github.alexzhirkevich.compottie.rememberLottieComposition
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.textfield.TextField
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.scrolledge.scrollEdge
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic

/**
 * 表单状态。
 *
 * 提到路由层持有，是因为「提交」按钮画在 [com.haooz.chedule.ui.components.DocumentPageScaffold]
 * 的 `overlay` 里（玻璃节点不能采样自己所在的那层 backdrop），而表单内容在 content 里 ——
 * 两边必须是同一份状态。
 */
@Stable
class FeedbackFormState {

    var kind by mutableStateOf(FeedbackKind.Bug)
    var title by mutableStateOf("")
    var content by mutableStateOf("")
    var email by mutableStateOf("")
    var submitting by mutableStateOf(false)
    var emailError by mutableStateOf(false)

    /** 提交成功后的单号；非空即代表当前处于「成功态」 */
    var submittedId by mutableStateOf<String?>(null)

    val canSubmit: Boolean get() = content.trim().length >= 5 && !submitting

    /** 邮箱留空视为「不填」，只有填了才校验格式 */
    fun validateEmail(): Boolean {
        val value = email.trim()
        emailError = value.isNotEmpty() && !EMAIL_PATTERN.matches(value)
        return !emailError
    }

    suspend fun submit(): Result<String> {
        if (!canSubmit) return Result.failure(IllegalArgumentException(FeedbackStr.submitTooShort()))
        submitting = true
        val result = FeedbackClient.submit(kind = kind, title = title, content = content, email = email)
        submitting = false
        result.onSuccess { id -> submittedId = id.ifBlank { "—" } }
        return result
    }

    /** 清空表单回到可填写状态（成功态点「再写一条」） */
    fun resetForNext() {
        title = ""
        content = ""
        email = ""
        emailError = false
        submittedId = null
    }

    private companion object {
        val EMAIL_PATTERN = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    }
}

@Composable
fun rememberFeedbackFormState(): FeedbackFormState = remember { FeedbackFormState() }

@Composable
fun FeedbackScreen(
    state: FeedbackFormState,
    scrollBehavior: SharedScrollBehavior? = null,
    onOpenHistory: () -> Unit = {},
    onOpenRoadmap: () -> Unit = {},
    /** 顶部被固定层的分段控件占掉的高度（控件在 overlay 里，内容要绕开它） */
    topExtra: Dp = 0.dp,
) {
    val isTablet = isTabletWidth()
    val horizontalPadding = if (isTablet) 20.dp else 16.dp
    val hapticFeedback = LocalHapticFeedback.current

    Scaffold(topBar = {}) { paddingValues ->
        val contentScroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollEdge(contentScroll, scrollBehavior)
                .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
                .collapsibleTopInset(scrollBehavior)
                .then(
                    scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier,
                )
                .verticalScroll(contentScroll)
                .padding(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = paddingValues.calculateTopPadding() +
                        CollapsibleTopAppBarDefaults.CollapsedHeight +
                        pageTopExtra(isTablet, hasSmallTitle = false) +
                        topExtra,
                    bottom = 132.dp,
                ),
        ) {
            if (state.submittedId != null) {
                SubmittedCard(
                    requestId = state.submittedId.orEmpty(),
                    onWriteAnother = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                        state.resetForNext()
                    },
                    onOpenHistory = onOpenHistory,
                    onOpenRoadmap = onOpenRoadmap,
                )
            } else {
                FeedbackForm(state = state, onOpenHistory = onOpenHistory)
            }
        }
    }
}

@Composable
private fun FeedbackForm(
    state: FeedbackFormState,
    onOpenHistory: () -> Unit,
) {
    val theme = NexioTheme.colorScheme

    TextField(
        value = state.title,
        onValueChange = { state.title = it },
        label = FeedbackStr.titleLabel(),
        useLabelAsPlaceholder = true,
        singleLine = true,
        maxLength = FeedbackClient.MAX_TITLE_LENGTH,
    )
    Spacer(modifier = Modifier.height(10.dp))
    TextField(
        value = state.content,
        onValueChange = { state.content = it },
        // 占位符直接给填写结构（3 条），比「具体内容」四个字有用；开始输入即隐藏
        label = FeedbackStr.contentPlaceholder(),
        useLabelAsPlaceholder = true,
        minLines = 6,
        maxLines = 10,
        maxLength = FeedbackClient.MAX_CONTENT_LENGTH,
    )
    Text(
        text = FeedbackStr.contentCounter(state.content.length, FeedbackClient.MAX_CONTENT_LENGTH),
        style = NexioTheme.textStyles.footnote2,
        color = theme.onSurfaceVariantSummary,
        textAlign = TextAlign.End,
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 8.dp, top = 8.dp),
    )

    Spacer(modifier = Modifier.height(12.dp))
    TextField(
        value = state.email,
        onValueChange = {
            state.email = it
            if (state.emailError) state.validateEmail()
        },
        label = if (state.emailError) FeedbackStr.emailInvalid() else FeedbackStr.emailLabel(),
        useLabelAsPlaceholder = true,
        singleLine = true,
        maxLength = FeedbackClient.MAX_EMAIL_LENGTH,
    )

    // 不提交也能看历史：入口常驻，不必先写一条
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.End,
    ) {
        Text(
            text = FeedbackStr.viewMine() + " ›",
            style = NexioTheme.textStyles.footnote1,
            color = theme.primary,
            modifier = Modifier
                .clickable { onOpenHistory() }
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }

    Spacer(modifier = Modifier.height(14.dp))
    Text(
        text = deviceSummary(),
        style = NexioTheme.textStyles.footnote2,
        color = theme.onSurfaceVariantSummary,
        modifier = Modifier.padding(start = 8.dp),
    )
}

@Composable
private fun deviceSummary(): String {
    val info = remember { currentDeviceInfo() }
    // 服务端只存 osVersion 原值，展示时补上平台前缀（Android 的 osVersion 是纯版本号）
    val os = if (info.sdkLevel > 0) "Android " + info.osVersion else info.osVersion
    return listOf("v" + AppInfo.version, os, info.model)
        .filter { it.isNotBlank() && it != "vunknown" }
        .joinToString(" · ")
}

@Composable
private fun SubmittedCard(
    requestId: String,
    onWriteAnother: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenRoadmap: () -> Unit,
) {
    val theme = NexioTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(top = 12.dp, start = 12.dp, end = 12.dp, bottom = 12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 成功打勾动画：Lottie 只播一次，停在末帧
            FeedbackSuccessCheck()
            Text(
                text = FeedbackStr.successTitle(),
                style = NexioTheme.textStyles.title2,
                fontWeight = FontWeight.Medium,
                color = theme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = FeedbackStr.successHint(),
                style = NexioTheme.textStyles.body2,
                color = theme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = FeedbackStr.successBody(requestId),
                style = NexioTheme.textStyles.body2,
                color = theme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlatTextButton(
                    text = FeedbackStr.viewMine(),
                    onClick = onOpenHistory,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
                FlatTextButton(
                    text = FeedbackStr.viewRoadmap(),
                    onClick = onOpenRoadmap,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            FlatTextButton(
                text = FeedbackStr.writeAnother(),
                onClick = onWriteAnother,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * 画布边长：合成是 1500×1500，实心圆只占其中 900
 */
private val SuccessCheckSize = 120.dp

/** Lottie JSON 文本缓存：成功态反复进出不重复读资源。 */
private object FeedbackSuccessLottie {

    private var cached: String? = null

    suspend fun json(): String =
        cached ?: Res.readBytes("files/lottie/feedback_success.json")
            .decodeToString()
            .also { cached = it }
}

/**
 * 反馈成功页顶部的打勾动画，只播一次并停在末帧。
 *
 * 素材已裁掉前 90 帧（原来的紫色 loading 圈）并把绿色统一换成主题蓝；这里再用动态属性把
 * 描边 / 填充接到 [NexioTheme.colorScheme]，深浅色与动态取色都对得上。
 */
@Composable
private fun FeedbackSuccessCheck() {
    val theme = NexioTheme.colorScheme
    val primary = theme.primary
    val onPrimary = theme.onPrimary

    // Lottie 异步解析，先按最终尺寸占位：让它自己撑开会让卡片内容跳一下
    Box(modifier = Modifier.size(SuccessCheckSize), contentAlignment = Alignment.Center) {
        val json by produceState<String?>(initialValue = null) {
            value = runCatching { FeedbackSuccessLottie.json() }.getOrNull()
        }
        val text = json ?: return@Box

        val composition by rememberLottieComposition(LottieCompositionSpec.JsonString(text))
        val dynamicProperties = remember(primary, onPrimary) {
            createLottieDynamicProperties {
                // 除对勾外的所有图层：描边与填充都走主题色
                shapeLayer("**") {
                    stroke("**") { color { primary } }
                    fill("**") { color { primary } }
                }
                // 对勾画在实心圆上，用 onPrimary 保住对比度（精确匹配优先于上面的通配）
                shapeLayer("check contornos") {
                    stroke("**") { color { onPrimary } }
                }
            }
        }
        val painter = rememberLottiePainter(
            composition = composition,
            dynamicProperties = dynamicProperties,
            isPlaying = true,
            restartOnPlay = true,
            iterations = 1,
            // 素材是 60fps：按合成帧率走会在 90/120Hz 屏上卡成 60 帧，关掉后按屏幕刷新率逐帧插值
            useCompositionFrameRate = false,
            // 与引导页的 HyperLottie 一致：图层可能画到合成边界之外，不按边界裁
            clipToCompositionBounds = false,
        )
        Lottie(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
    }
}
