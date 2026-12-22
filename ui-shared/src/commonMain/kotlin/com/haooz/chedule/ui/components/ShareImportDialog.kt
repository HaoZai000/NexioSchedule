package com.haooz.chedule.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.haooz.chedule.data.backup.parseFullScheduleJson
import com.haooz.chedule.data.caldav.parseIcsFile
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.i18n.BackupStr
import com.haooz.chedule.i18n.ImportStr
import com.haooz.chedule.ui.screens.applyScheduleData
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.chedule.viewmodel.ScheduleViewModel
import com.haooz.chedule.viewmodel.SettingsViewModel


/**
 * 宿主投递进来的外部分享请求：仅由宿主将 ACTION_VIEW / ACTION_SEND 转为本类型，其它 action 丢弃。
 * [version] 单调递增，作为同一 uri 再次分享时触发重新处理的 key。
 */
class SharedFileIntent(
    val uri: String,
    val version: Int,
)

/**
 * 分享导入课表的状态与弹窗：监听 [shareIntent]，解析 JSON / ICS 后弹确认框让用户改名导入。
 *
 * @param shareIntent 待处理的分享请求；null 表示无。
 * @param onShareIntentConsumed 请求已取走，宿主据此清掉 pending 状态。
 * @param readSharedFileText 读取 uri 全部文本；返回 null 表示读失败，宿主已提示，页面不重复报错。
 */
@Composable
fun ShareImportDialog(
    shareIntent: SharedFileIntent? = null,
    onShareIntentConsumed: () -> Unit = {},
    readSharedFileText: (String) -> String? = { null },
    courseViewModel: CourseViewModel,
    scheduleViewModel: ScheduleViewModel,
    settingsViewModel: SettingsViewModel,
    liquidGlassBackdrop: com.haooz.softglass.backdrop.GlassBackdrop? = null,
) {
    var showShareImportDialog by remember { mutableStateOf(false) }
    var shareImportData by remember { mutableStateOf<Map<String, Any>?>(null) }
    var shareImportScheduleName by remember { mutableStateOf("") }
    val existingScheduleNames by scheduleViewModel.scheduleNames.collectAsState()

    LaunchedEffect(shareIntent?.version) {
        val payload = shareIntent ?: return@LaunchedEffect
        // 先标记已取走，再读取文件内容。
        onShareIntentConsumed()

        val text = readSharedFileText(payload.uri) ?: return@LaunchedEffect
        if (text.isBlank()) return@LaunchedEffect

        try {
            // 取最后一段路径作文件名（对应 lastPathSegment）。
            val fileName = payload.uri.substringAfterLast('/').lowercase()
            val isIcs = fileName.endsWith(".ics")

            val (success, message, data) = if (isIcs) {
                parseIcsFile(text, emptyMessage = ImportStr.icsNoEvents())
            } else {
                parseFullScheduleJson(text)
            }

            if (success && data != null) {
                val scheduleName =
                    if (isIcs) BackupStr.icsImportedScheduleName() else (data["schedule_name"] as? String) ?: BackupStr.importedScheduleName()
                shareImportData = data
                shareImportScheduleName = scheduleName
                showShareImportDialog = true
            } else {
                showToast(message)
            }
        } catch (e: Exception) {
            showToast(ImportStr.importFailedReason(e.message))
        }
    }

    // 撞名时弹窗自己改成「覆盖」口径（见 ScheduleImportConfirmDialog 的注释）
    ScheduleImportConfirmDialog(
        show = showShareImportDialog,
        scheduleName = shareImportScheduleName,
        onScheduleNameChange = { shareImportScheduleName = it },
        existingNames = existingScheduleNames,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismiss = {
            showShareImportDialog = false
            shareImportData = null
        },
        onConfirm = { scheduleName, overwrite ->
            val data = shareImportData
            if (data != null) {
                val (_, importMessage) = applyScheduleData(
                    viewModel = courseViewModel,
                    scheduleViewModel = scheduleViewModel,
                    settingsViewModel = settingsViewModel,
                    scheduleName = scheduleName,
                    data = data,
                    overwriteExisting = overwrite,
                )
                showToast(importMessage, longDuration = true)
            }
            showShareImportDialog = false
            shareImportData = null
        }
    )
}
