package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.campus.CampusCourseSelectionStore
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.campus.CampusSyncTime
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.theme.NexioTheme
import kotlinx.coroutines.launch

/** 选课页：展示功能包 courseSelection 能力的课程记录，支持手动刷新与服务端提示。 */
@Composable
internal fun CampusCourseSelectionScreen(onBack: () -> Unit) {
    var records by remember { mutableStateOf(CampusCourseSelectionStore.load()) }
    var refreshing by remember { mutableStateOf(false) }
    var serverMessage by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun refresh() {
        if (refreshing) return
        refreshing = true
        scope.launch {
            try {
                val fresh = fetchRecordsForCapability("courseSelection")
                CampusCourseSelectionStore.save(fresh)
                CampusSyncTime.markSynced(CampusSyncTime.COURSE_SELECTION)
                records = fresh
                serverMessage = ""
                showToast(CampusStr.courseSelectionUpdated())
            } catch (e: Exception) {
                // 保留功能包 message 的原文（如「现在未到选课时间，无法选课！」），已做凭据脱敏。
                val reason = safeCampusReason(e, emptyList())
                serverMessage = reason
                showToast(reason.ifBlank { briefCampusError(CampusStr.refreshFailed, e) })
            } finally {
                refreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (hasConfiguredRecordsCapability("courseSelection") &&
            CampusSyncTime.isStale(CampusSyncTime.COURSE_SELECTION)
        ) {
            refresh()
        }
    }

    DocumentPageScaffold(
        title = CampusService.CourseSelection.title(),
        onBack = onBack,
        recordKey = listOf(records, refreshing, serverMessage),
        endAction = { alpha, shadow, backdrop ->
            CampusRefreshAction(
                loading = refreshing,
                backdrop = backdrop,
                backdropAlpha = alpha,
                shadowAlpha = shadow,
                contentDescription = CampusStr.refreshCourseSelection(),
                onClick = { refresh() },
            )
        },
    ) { behavior, _ ->
        CampusList(behavior) {
            when {
                records.isEmpty() -> item(key = "empty") {
                    LazyPageEmptyState(
                        CampusService.CourseSelection.icon,
                        serverMessage.ifBlank { CampusStr.packNoData() },
                        CampusService.CourseSelection.emptyHint(),
                    )
                }
                else -> courseSelectionRows(records)
            }
        }
    }
}

private fun LazyListScope.courseSelectionRows(records: List<CampusRecord>) {
    itemsIndexed(records, key = { index, record -> "course:$index:${record.title}" }) { _, record ->
        CourseSelectionRow(record)
    }
}

@Composable
private fun CourseSelectionRow(record: CampusRecord) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    Card(
        onClick = {},
        showIndication = false,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                record.title,
                style = styles.title4,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            record.details.forEach { detail ->
                val split = detail.indexOf(' ')
                if (split > 0) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            detail.substring(0, split),
                            modifier = Modifier.widthIn(max = 96.dp),
                            style = styles.footnote1,
                            color = colors.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            detail.substring(split + 1).trim(),
                            modifier = Modifier.weight(1f),
                            style = styles.body2,
                            color = colors.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Text(
                        detail,
                        style = styles.body2,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
