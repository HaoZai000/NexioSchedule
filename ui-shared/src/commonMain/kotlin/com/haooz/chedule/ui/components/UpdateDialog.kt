package com.haooz.chedule.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.NoopUpdateController
import com.haooz.chedule.data.platform.UpdateController
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.isNewerVersion
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.AboutStr
import com.haooz.chedule.ui.components.text.miuix.Text as Text
import com.haooz.nexioui.button.Button
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.theme.NexioTheme
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * 启动时的更新提示：每天检查一次，有新版本就弹一次窗。
 *
 * 弹窗只负责「要不要去更新」：左侧「忽略本次」记住该版本不再打扰，右侧「前往更新」跳到更新页，
 * 下载、进度与安装全部交给更新页底部的悬浮按钮，这里不再带货。
 */
@Composable
/** @param updateController 更新能力；桌面/iOS 用 [NoopUpdateController] */
fun UpdateDialog(
    updateController: UpdateController = NoopUpdateController,
    /** 宿主每次回到前台自增的计数；冷启动与每次恢复前台都跑一次每日检查。 */
    resumeCount: Int = 0,
    liquidGlassBackdrop: com.haooz.softglass.backdrop.GlassBackdrop? = null,
    /**
     * 显隐回传：主界面据此决定要不要挂顶栏/底栏那两层采样层（本弹窗自己管 show，
     * 外面读不到）。晚一帧无所谓——弹窗是淡入的，第一帧采样层还没就位看不出来。
     */
    onShowChanged: ((Boolean) -> Unit)? = null,
    /** 「前往更新」：路由到更新页。 */
    onGoToUpdate: () -> Unit = {},
) {
    val hapticFeedback = LocalHapticFeedback.current

    val updatePrefs = remember { AppStorage.store("update_settings") }
    var showUpdateDialog by remember { mutableStateOf(false) }
    LaunchedEffect(showUpdateDialog) { onShowChanged?.invoke(showUpdateDialog) }
    var updateTagName by remember { mutableStateOf("") }
    var updateBody by remember { mutableStateOf("") }

    fun updateChannel(): String = updatePrefs.getString("update_channel", "stable")

    fun downloadSource(): String {
        val channel = updateChannel()
        return if (channel == "beta") "gitee"
        else (updatePrefs.getString("download_source", "gitee"))
    }

    LaunchedEffect(resumeCount) {
        val autoCheck = updatePrefs.getBoolean("auto_check_update", true)
        val updateReminder = updatePrefs.getBoolean("update_reminder", true)

        if (!autoCheck) return@LaunchedEffect

        val today = todayLocalDate().toString()
        val lastCheckDate = updatePrefs.getString("last_check_date", "")

        if (lastCheckDate != today) {
            val channel = updateChannel()
            val source = downloadSource()
            // 只有拿到确定结果才记录当日已检查；网络/解析失败不写日期，保留旧缓存值，
            // 留给下次启动或回到前台重试，避免一次冷启动抖动压住当天后续弹窗。
            var checkFailed = false
            val (hasUpdate, release) = withContext(ioDispatcher) {
                try {
                    updateController.checkForUpdate(source, channel)
                } catch (e: Exception) {
                    NexioLog.e("UpdateDialog", AboutStr.checkUpdateFailed(), e)
                    checkFailed = true
                    Pair(false, null)
                }
            }
            if (!checkFailed) {
                updatePrefs.edit {
                    // KeyValueEditor 的 putXxx 返回 Unit（不像 Android KTX 的 Editor 可链式），
                    // 因此必须逐条写
                    putString("last_check_date", today)
                    putBoolean("has_update", hasUpdate)
                }

                if (hasUpdate && release != null) {
                    updateController.persistRelease(release)
                    updateController.rememberApkDigest(release.tagName, release.apkSha256, release.apkSize)
                    updateController.cleanOldApks(release.tagName)
                }
            }
        }

        delay(1400.milliseconds)

        val hasUpdate = updatePrefs.getBoolean("has_update", false)
        val tag = updatePrefs.getString("latest_tag", "")
        val body = updatePrefs.getString("latest_body", "")

        val currentVersion = updateController.currentVersion
        val localVersion = currentVersion.removePrefix("v")
        val remoteVersion = tag.removePrefix("v")

        val actuallyHasUpdate = hasUpdate && tag.isNotBlank() && isNewerVersion(remoteVersion, localVersion)
        if (hasUpdate && !actuallyHasUpdate) {
            updatePrefs.edit { putBoolean("has_update", false) }
        }

        // 「忽略本次」记住的是这个版本的 tag：之后进入应用不再为它弹窗，出现更新的版本会重新提示。
        val ignoredTag = updatePrefs.getString("ignored_version", "")
        val ignored = ignoredTag.isNotBlank() && ignoredTag == tag

        // 忽略或关掉提醒只是「不再弹窗」：has_update 保持为真，更新页照样能更新这个版本。
        if (actuallyHasUpdate && updateReminder && !ignored) {
            updateTagName = tag
            updateBody = releaseNotes(body).joinToString("\n")
            delay(800.milliseconds)
            showUpdateDialog = true
        }
    }

    OverlayDialog(
        title = AboutStr.newVersionFound(),
        summary = AboutStr.latestVersionN(updateTagName),
        show = showUpdateDialog,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismissRequest = { showUpdateDialog = false }
    ) {
        UpdatePromptContent(
            updateBody = updateBody,
            onIgnore = {
                // 记住该版本：之后启动不再提示它，出现更新的版本会重新提示。
                val tag = updateTagName
                if (tag.isNotBlank()) {
                    updatePrefs.edit { putString("ignored_version", tag) }
                }
                showUpdateDialog = false
            },
            onGoToUpdate = {
                showUpdateDialog = false
                onGoToUpdate()
            },
        )
    }
}

/** 弹窗正文：说明 + 「忽略本次 / 前往更新」两个按钮。 */
@Composable
internal fun UpdatePromptContent(
    updateBody: String,
    onIgnore: () -> Unit,
    onGoToUpdate: () -> Unit,
) {
    val hapticFeedback = LocalHapticFeedback.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (updateBody.isNotBlank()) {
            Text(
                text = updateBody,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = NexioTheme.colorScheme.onSurfaceVariantActions,
                modifier = Modifier
                    .heightIn(max = 200.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(4.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlatTextButton(
                text = AboutStr.ignoreThisVersion(),
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    onIgnore()
                },
                modifier = Modifier.weight(1f)
            )
            Button(
                modifier = Modifier.weight(1f),
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    onGoToUpdate()
                },
                colors = ButtonDefaults.buttonColorsPrimary()
            ) {
                Text(
                    text = AboutStr.goToUpdate(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Release 正文拆行：Gitee 的 body 是纯文本、行间用 `\r\n` 分隔，GitHub 常见 Markdown 列表。
 *
 * 两种格式都收：先按任意换行拆，再逐行去掉列表符号 / 粗体 / 行内代码，丢掉空行与「更新日志」这类小标题。
 */
internal fun releaseNotes(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    val bullet = Regex("^([-*•·]|\\d+[.、)])\\s*")
    return raw
        .replace("\r\n", "\n")
        .replace("\r", "\n")
        .replace("<br>", "\n", ignoreCase = true)
        .lineSequence()
        .map { line ->
            line.trim()
                .trimStart('#')
                .trim()
                .replace(bullet, "")
                .replace("**", "")
                .replace("`", "")
                .trim()
        }
        .filter { it.isNotEmpty() }
        .filterNot { line ->
            // 小标题不是条目：更新日志 / 更新说明 / Changelog / Release Notes
            val bare = line.lowercase()
            bare == "更新日志" || bare == "更新说明" || bare == "更新内容" ||
                bare == "changelog" || bare == "release notes"
        }
        .toList()
}
