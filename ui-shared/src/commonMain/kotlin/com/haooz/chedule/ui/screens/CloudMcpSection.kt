package com.haooz.chedule.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.backup.encodeBackupJson
import com.haooz.chedule.data.mcp.CloudMcpBridge
import com.haooz.chedule.data.mcp.CloudMcpConfig
import com.haooz.chedule.data.mcp.CloudMcpStatus
import com.haooz.chedule.data.mcp.CloudMcpUploadPreview
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.i18n.McpStr
import com.haooz.chedule.ui.components.SettingInputRow
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.utils.buildShareScheduleMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.switchpreference.SwitchPreference
import com.haooz.nexioui.theme.NexioTheme
import kotlin.time.Duration.Companion.milliseconds

/** 独立可选扩展；打开页面不会联网或上传，所有外发由明确按钮触发。 */
@Composable
fun CloudMcpSection() {
    val controller = CloudMcpBridge.controller
    if (!controller.supported) return

    val theme = NexioTheme.colorScheme
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var enabled by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<CloudMcpStatus?>(null) }
    var preview by remember { mutableStateOf<CloudMcpUploadPreview?>(null) }
    var uploadConfig by remember { mutableStateOf<CloudMcpConfig?>(null) }
    // 已落盘配置的指纹：内容没变就不重复写 Keystore
    var savedKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(controller) {
        try {
            val saved = controller.load()
            url = saved.url
            token = saved.token
            enabled = saved.enabled
            savedKey = configKey(saved.url, saved.token, saved.enabled)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            message = McpStr.loadFailed()
        } finally {
            loading = false
        }
    }

    // 实时保存：改动静置 SAVE_DEBOUNCE_MS 后写盘。地址/Token 输入到一半不合法时静默跳过，
    // 下一次改动会重试；真正的格式问题在「测试」时给出明确提示。
    LaunchedEffect(url, token, enabled, loading) {
        if (loading) return@LaunchedEffect
        val key = configKey(url, token, enabled)
        if (key == savedKey) return@LaunchedEffect
        delay(SAVE_DEBOUNCE_MS.milliseconds)
        runCatching { controller.save(CloudMcpConfig(url.trim(), token.trim(), enabled)) }
            .onSuccess { savedKey = key }
    }

    fun invalidate() {
        status = null
        preview = null
        uploadConfig = null
        message = null
    }

    fun runAction(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                preview = null
                uploadConfig = null
                // 这些异常都是本机生成的原因说明（地址格式、体积上限、工具缺失、加密失败等），
                // 不含服务器返回正文，直接展示才能让用户知道该改哪里。
                message = e.message?.takeIf { it.isNotBlank() } ?: McpStr.operationFailed()
            } finally {
                busy = false
            }
        }
    }

    Spacer(modifier = Modifier.height(SECTION_GAP))
    SmallTitle(text = McpStr.cloudSection())
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
        SwitchPreference(
            checked = enabled,
            onCheckedChange = { enabled = it; invalidate() },
            title = McpStr.cloudEnable(),
            summary = McpStr.cloudEnableHint(),
            enabled = !loading && !busy,
        )
    }
    Spacer(modifier = Modifier.height(SECTION_GAP))
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingInputRow(
                label = McpStr.cloudAddress(),
                value = url,
                onValueChange = { url = it; invalidate() },
                hint = "https://…/mcp",
                enabled = !loading && !busy,
            )
            SettingInputRow(
                label = McpStr.cloudToken(),
                value = token,
                onValueChange = { token = it; invalidate() },
                hint = McpStr.tokenHint(),
                enabled = !loading && !busy,
                masked = true,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = McpStr.upload(),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = theme.onSurface,
                    )
                    Text(
                        text = McpStr.uploadHint(),
                        style = NexioTheme.textStyles.footnote2,
                        fontSize = 13.sp,
                        color = theme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                FlatTextButton(
                    text = if (busy) McpStr.working() else McpStr.uploadAction(),
                    enabled = enabled && !busy && !loading && url.isNotBlank(),
                    onClick = {
                        val config = CloudMcpConfig(url.trim(), token.trim(), enabled)
                        runAction {
                            val repo = CourseRepository()
                            val name = repo.getCurrentScheduleId()
                            val payload = buildShareScheduleMap(repo, name) ?: error("Empty schedule")
                            uploadConfig = config
                            preview = controller.previewUpload(config, encodeBackupJson(payload))
                        }
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    cornerRadius = 100.dp,
                    minWidth = 72.dp,
                    minHeight = 36.dp,
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                )
            }
            preview?.let { pending ->
                Text(
                    text = McpStr.uploadPreview(
                        pending.recordCount,
                        if (pending.replacesExisting) McpStr.replaces() else "",
                        pending.baseRevision,
                    ),
                    fontSize = 14.sp,
                    color = theme.onSurface,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    FlatTextButton(
                        text = McpStr.cancel(),
                        onClick = { preview = null; uploadConfig = null },
                        enabled = !busy,
                        minWidth = 64.dp,
                        minHeight = 36.dp,
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        cornerRadius = 100.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FlatTextButton(
                        text = McpStr.confirmUpload(),
                        enabled = !busy,
                        onClick = {
                            val config = uploadConfig ?: return@FlatTextButton
                            runAction {
                                status = controller.confirmUpload(config, pending)
                                preview = null
                                uploadConfig = null
                            }
                        },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        cornerRadius = 100.dp,
                        minWidth = 72.dp,
                        minHeight = 36.dp,
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    )
                }
            }
        }
    }

    // 连接测试单独一张卡：左侧状态/完整报错，右侧胶囊按钮（与 AI 功能页一致）
    Spacer(modifier = Modifier.height(SECTION_GAP))
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val current = status
            Text(
                text = when {
                    testing -> McpStr.testing()
                    message != null -> message.orEmpty()
                    current != null -> McpStr.cloudReady(
                        current.revision,
                        if (current.hasSchedule) McpStr.hasSchedule() else McpStr.emptySchedule(),
                    )
                    else -> McpStr.testIdle()
                },
                fontSize = 17.sp,
                color = when {
                    testing -> theme.onSurfaceVariantSummary
                    message != null -> theme.error
                    current != null -> theme.primary
                    else -> theme.onSurfaceVariantSummary
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            )
            FlatTextButton(
                text = McpStr.test(),
                enabled = enabled && !loading && !busy && url.isNotBlank(),
                onClick = {
                    val config = CloudMcpConfig(url.trim(), token.trim(), enabled)
                    runAction {
                        testing = true
                        try {
                            status = controller.inspect(config)
                        } finally {
                            testing = false
                        }
                    }
                },
                colors = ButtonDefaults.textButtonColorsPrimary(),
                cornerRadius = 100.dp,
                minWidth = 72.dp,
                minHeight = 36.dp,
                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            )
        }
    }
}

/** 配置指纹：判断当前输入是否与已落盘内容一致，避免重复写 Keystore。 */
private fun configKey(url: String, token: String, enabled: Boolean): String =
    "$url\u0000$token\u0000$enabled"

/** 卡片之间的间距 */
private val SECTION_GAP = 12.dp

/** 实时保存的防抖时长：输入过程中不写盘，停手后落一次。 */
private const val SAVE_DEBOUNCE_MS = 500L
