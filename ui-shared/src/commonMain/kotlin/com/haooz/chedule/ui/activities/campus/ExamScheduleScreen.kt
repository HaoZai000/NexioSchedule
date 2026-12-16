package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.campus.CampusSyncTime
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.TodayStr
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.screens.AddCourseDialog
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.divider.HorizontalDivider
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Add
import com.haooz.nexioui.icon.extended.ChevronForward
import com.haooz.nexioui.icon.extended.Refresh
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.shape.continuousBorder
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

@Composable
internal fun ExamScheduleScreen(
    viewModel: CourseViewModel,
    exams: List<ExamSlot>,
    today: LocalDate,
    onBack: () -> Unit,
) {
    var editing by remember { mutableStateOf<AgendaItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var refreshError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun edit(item: AgendaItem?) {
        editing = item
        showEditor = true
    }
    fun refresh() {
        if (refreshing) return
        refreshing = true
        refreshError = null
        scope.launch {
            try {
                syncExamsFromPacks(viewModel)
                CampusSyncTime.markSynced(CampusSyncTime.EXAMS)
            } catch (e: Exception) {
                refreshError = CampusStr.refreshFailed(e.message ?: e.toString())
            } finally {
                refreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (CampusSyncTime.isStale(CampusSyncTime.EXAMS) && configuredRecordsPacks("exams").isNotEmpty()) {
            refresh()
        }
    }

    DocumentPageScaffold(
        title = CampusStr.exams(),
        onBack = onBack,
        recordKey = Triple(exams, today, refreshError),
        endAction = { alpha, shadow, backdrop ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (refreshing) {
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                } else {
                    IconButton(
                        onClick = ::refresh,
                        backdrop = backdrop,
                        icon = NexioIcons.Normal.Refresh,
                        contentDescription = CampusStr.refreshExams(),
                        backdropAlpha = alpha,
                        shadowAlpha = shadow,
                    )
                }
                IconButton(
                    onClick = { edit(null) },
                    backdrop = backdrop,
                    icon = NexioIcons.Add,
                    contentDescription = CampusStr.addExam(),
                    backdropAlpha = alpha,
                    shadowAlpha = shadow,
                )
            }
        },
        overlay = { backdrop ->
            AddCourseDialog(
                show = showEditor,
                course = null,
                selectedDay = 0,
                liquidGlassBackdrop = backdrop,
                editingAgenda = editing,
                newExam = editing == null,
                onDismiss = { showEditor = false },
                onConfirm = {},
                onDelete = {},
                onAgendaConfirm = viewModel::upsertAgenda,
                onAgendaDelete = viewModel::deleteAgenda,
            )
        },
    ) { behavior, _ ->
        val sections = remember(exams, today) { campusSections(exams, today, ExamSlot::date) }
        CampusList(behavior) {
            refreshError?.let { message ->
                item(key = "refresh-error") {
                    Card(
                        onClick = {},
                        showIndication = false,
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(16.dp),
                    ) {
                        Text(message, style = NexioTheme.textStyles.body2,
                            color = NexioTheme.colorScheme.error)
                    }
                }
            }
            if (exams.isEmpty()) {
                campusEmptyState(CampusService.Exams)
            } else {
                examSections(sections, today, onEdit = ::edit)
            }
        }
    }
}

internal fun LazyListScope.examSections(
    sections: List<CampusSection<ExamSlot>>,
    today: LocalDate,
    onEdit: (AgendaItem) -> Unit,
) {
    sections.forEachIndexed { termIndex, section ->
        itemsIndexed(section.records, key = { _, slot -> "exam:${slot.item.id}" }) { index, slot ->
            val showTitle = index == 0 || (section.isCurrent && section.records[index - 1].status != slot.status)
            // 标题和首张卡共用一个列表项，避免叠加列表的 12dp 间距。
            Column {
                if (termIndex > 0 && index == 0) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp))
                }
                if (showTitle) {
                    val title = section.heading ?: when (slot.status) {
                        ExamStatus.Ongoing -> null
                        ExamStatus.Upcoming -> CampusStr.upcoming()
                        ExamStatus.Ended -> TodayStr.ended()
                    }
                    if (title != null) SmallTitle(text = title)
                }
                ExamRow(slot, today) { onEdit(slot.item) }
            }
        }
    }
}

@Composable
private fun ExamRow(slot: ExamSlot, today: LocalDate, onClick: () -> Unit) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val item = slot.item
    val secondary = colors.onSurfaceVariantSummary
    val accent = if (slot.status == ExamStatus.Ended) secondary else colors.primary
    val highlight = if (slot.status == ExamStatus.Ongoing) {
        Modifier.continuousBorder(width = 2.dp, color = colors.primary, cornerRadius = CardDefaults.CornerRadius)
            .semantics { stateDescription = CampusStr.ongoing() }
    } else Modifier
    Card(
        onClick = onClick,
        showIndication = true,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
    ) {
        // continuousBorder 画在内容背后，放在卡片底色之上、内边距之外。
        Row(
            modifier = highlight.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${slot.dateLabel(today)}  |  ${slot.timeRange}", style = styles.body2,
                    color = accent, fontWeight = FontWeight.Medium)
                Text(item.title, style = styles.title4, color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val seat = item.exam?.seat.orEmpty()
                val place = listOfNotNull(item.location.takeIf { it.isNotBlank() },
                    seat.takeIf { it.isNotBlank() }?.let { CampusStr.examCardSeat(it) })
                if (place.isNotEmpty()) {
                    Text(place.joinToString("  |  "), style = styles.body2, color = secondary)
                }
                if (item.note.isNotBlank()) {
                    Text(item.note, style = styles.body2, color = secondary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(NexioIcons.ChevronForward, CampusStr.editExam(), Modifier.size(18.dp), tint = secondary)
        }
    }
}
