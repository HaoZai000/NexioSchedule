package com.haooz.chedule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.haooz.chedule.i18n.BackupStr
import com.haooz.chedule.ui.components.text.miuix.Text
import com.haooz.nexioui.button.Button
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.progressindicator.LinearProgressIndicator
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.GlassBackdrop

/**
 * 「导出到手环」的进度快照。
 *
 * 导出是「打包 → 建链 → 一串分包」的异步过程，中间没有能精确映射成百分比的总量，
 * 所以 [fraction] 允许为 null（不确定态进度条）；只有分包阶段才有真实比例。
 *
 * 跨模块边界用：androidApp 的 WearableScheduleSync 产生，ui-shared 的导出页消费。
 */
data class WearableExportProgress(
    /** 0f–1f；null 表示进行中但无法估算（打包、建链、等响应） */
    val fraction: Float? = null,
    /** 给用户看的一行说明，由平台侧按当前语言生成 */
    val message: String = "",
    val stage: Stage = Stage.Running,
    /** 失败时附带的诊断日志（节点、包体字节、SDK 回调、最近的 trace） */
    val errorLog: String = "",
) {
    enum class Stage {
        /** 正在发送 */
        Running,

        /**
         * 已排队：手环没连上，等它连上后自动补推，不需要用户做什么
         *
         * 注意：这条分支只在**自动同步**里走。用户手动导出时排了队，
         * 重连后进的是 [AwaitingConfirm]，不擅自发送。
         */
        Pending,

        /**
         * 手环重连了，但这次推送是用户手动发起的：先问一句再发。
         *
         * 以前这里是无条件自动补推 —— 弹窗关掉后用户看不到进度，
         * 也可能早就不想发了。等用户点「继续发送」才真正开始发。
         */
        AwaitingConfirm,

        /** 发送成功 */
        Done,

        /** 失败，需要用户处理 */
        Failed,
    }
}

/**
 * 导出到手环的进度弹窗：进度条 + 说明；失败时把错误日志直接摊在弹窗里。
 *
 * 替代原来的 Toast —— Toast 一闪就没了，真出现「手环没收到」时用户手里什么都没有，
 * 想反馈也说不清卡在哪一步。弹窗在失败时停住，日志可滚动可读。
 *
 * @param progress 当前进度；null 时不显示
 * @param scheduleName 正在导出的课表名，作为摘要显示
 * @param onDismiss 关闭弹窗（发送途中忽略，其余状态生效）
 */
@Composable
fun WearableExportDialog(
    progress: WearableExportProgress?,
    scheduleName: String,
    liquidGlassBackdrop: GlassBackdrop? = null,
    /** 把错误日志写进系统剪切板；null 表示该端没注入，灰框不显示「点按复制」也不可点 */
    onCopyLog: ((String) -> Unit)? = null,
    /** 手环重连后用户点了「继续发送」；null 表示该端没注入，这时不给确认按钮 */
    onConfirmSend: (() -> Unit)? = null,
    /** 手环重连后用户点了「取消」，放弃这次排队 */
    onCancelSend: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val stage = progress?.stage

    // 结束态（成功 / 排队 / 失败）一律停住等用户确认，不再定时自动消失 ——
    // 一闪就没的话，用户既看不清结果，也没机会把错误日志读完。
    OverlayDialog(
        show = progress != null,
        title = BackupStr.exportToWearable(),
        summary = scheduleName.ifBlank { null },
        liquidGlassBackdrop = liquidGlassBackdrop,
        // 发送途中不给关：关掉了也停不下来，只会让人以为没发。
        // 等确认态同理 —— 点了「关闭」等于偷偷放弃，用户会以为还在等。
        onDismissRequest = {
            if (stage != WearableExportProgress.Stage.Running &&
                stage != WearableExportProgress.Stage.AwaitingConfirm
            ) {
                onDismiss()
            }
        },
    ) {
        val state = progress ?: return@OverlayDialog
        val running = state.stage == WearableExportProgress.Stage.Running
        val awaiting = state.stage == WearableExportProgress.Stage.AwaitingConfirm
        val done = state.stage == WearableExportProgress.Stage.Done
        val failed = state.stage == WearableExportProgress.Stage.Failed

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (running || done) {
                val barValue = if (done) 1f else state.fraction
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    progress = barValue,
                )
                val percent = barValue?.let { (it.coerceIn(0f, 1f) * 100f).toInt() }
                if (percent != null && running) {
                    Text(
                        text = BackupStr.wearableExportPercentN(percent),
                        fontSize = 13.sp,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                    )
                }
            }

            if (state.message.isNotBlank()) {
                Text(
                    text = state.message,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = NexioTheme.colorScheme.onSurfaceVariantActions,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (failed && state.errorLog.isNotBlank()) {
                // 复制反馈：点完在标题同一行右侧显示「日志已复制」，2 秒后复原成「点按复制」
                var copied by remember(state.errorLog) { mutableStateOf(false) }
                LaunchedEffect(copied) {
                    if (copied) {
                        delay(2000)
                        copied = false
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = BackupStr.wearableExportLogTitle(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                    )
                    if (onCopyLog != null) {
                        val copy = onCopyLog
                        Text(
                            text = if (copied) {
                                BackupStr.wearableExportLogCopied()
                            } else {
                                BackupStr.wearableExportLogTapToCopy()
                            },
                            fontSize = 12.sp,
                            color = if (copied) {
                                NexioTheme.colorScheme.primary
                            } else {
                                NexioTheme.colorScheme.onSurfaceVariantActions
                            },
                            modifier = Modifier.clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                copy(state.errorLog)
                                copied = true
                            },
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .background(overlayCardColor(), RoundedCornerShape(12.dp))
                        // 日志是用户唯一能带走的东西：整段点一下就复制
                        .then(
                            if (onCopyLog == null) {
                                Modifier
                            } else {
                                Modifier.clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onCopyLog(state.errorLog)
                                    copied = true
                                }
                            }
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = state.errorLog,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // 重连确认：两个按钮都得给，不能只留一个「关闭」——
            // 用户需要明确选择「继续发」还是「不发了」，而不是靠关窗口猜。
            if (awaiting && onConfirmSend != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onCancelSend?.invoke()
                        },
                        colors = ButtonDefaults.buttonColors(),
                    ) {
                        Text(
                            text = BackupStr.wearableExportCancel(),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onConfirmSend.invoke()
                        },
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text(
                            text = BackupStr.wearableExportContinue(),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            color = Color.White,
                        )
                    }
                }
            }

            // 只要不在发送中，就给一个明确的收尾按钮：成功是「完成」，其余是「关闭」。
            // 确认态没注入回调时也走这里，否则弹窗就成了关不掉的黑洞。
            if (!running && (!awaiting || onConfirmSend == null)) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text(
                            text = if (done) BackupStr.wearableExportConfirm() else BackupStr.wearableExportClose(),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}
