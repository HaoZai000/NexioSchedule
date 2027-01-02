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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.campus.CampusSyncTime
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.util.nowLocalDateTime
import com.haooz.chedule.data.util.parseHmMinutes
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
    minute: Int,
    onBack: () -> Unit,
) {
    var editing by remember { mutableStateOf<AgendaItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    val courses by viewModel.courses.collectAsState()
    val courseNames = remember(courses) { courses.associate { it.id to it.name.trim() } }
    val scope = rememberCoroutineScope()
    fun edit(item: AgendaItem?) {
        editing = item
        showEditor = true
    }
    fun refresh() {
        if (refreshing) return
        refreshing = true
        scope.launch {
            try {
                val count = syncExamsFromPacks(viewModel)
                if (count > 0) {
                    CampusSyncTime.markSynced(CampusSyncTime.EXAMS)
                    showToast(CampusStr.examsUpdated())
                } else {
                    showToast(CampusStr.examsKept())
                }
            } catch (e: Exception) {
                showToast(briefCampusError(CampusStr.refreshFailed, e))
            } finally {
                refreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (CampusSyncTime.isStale(CampusSyncTime.EXAMS) && hasConfiguredRecordsCapability("exams")) {
            refresh()
        }
    }

    DocumentPageScaffold(
        title = CampusStr.exams(),
        onBack = onBack,
        recordKey = Triple(exams, today, courseNames),
        endAction = { alpha, shadow, backdrop ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CampusRefreshAction(
                    loading = refreshing,
                    backdrop = backdrop,
                    backdropAlpha = alpha,
                    shadowAlpha = shadow,
                    contentDescription = CampusStr.refreshExams(),
                    onClick = ::refresh,
                )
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
                examCourses = courses,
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
            if (exams.isEmpty()) {
                campusEmptyState(CampusService.Exams)
            } else {
                examSections(sections, today, minute, courseNames, onEdit = ::edit)
            }
        }
    }
}

internal fun LazyListScope.examSections(
    sections: List<CampusSection<ExamSlot>>,
    today: LocalDate,
    minute: Int = nowLocalDateTime().let { it.hour * 60 + it.minute },
    courseNames: Map<String, String> = emptyMap(),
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
                val course = slot.item.exam?.linkedCourse
                val courseName = course?.let { courseNames[it.id] ?: it.name }
                ExamRow(slot, today, minute, courseName) { onEdit(slot.item) }
            }
        }
    }
}

internal fun examCountdownLabel(slot: ExamSlot, today: LocalDate, minute: Int): String? {
    if (slot.status != ExamStatus.Upcoming) return null
    val start = parseHmMinutes(slot.item.startTime) ?: return null
    val dayDelta = slot.date.toEpochDays() - today.toEpochDays()
    val remaining = dayDelta * 1440L + start - minute
    if (remaining <= 0L) return null
    return when {
        remaining > 1440L -> CampusStr.examCountdownDays((remaining / 1440L).toInt())
        remaining >= 60L -> CampusStr.examCountdownHours((remaining / 60L).toInt())
        else -> CampusStr.examCountdownMinutes(remaining.toInt())
    }
}

@Composable
private fun ExamRow(slot: ExamSlot, today: LocalDate, minute: Int, courseName: String?, onClick: () -> Unit) {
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
                if (!courseName.isNullOrBlank() && courseName != item.title) {
                    Text("${CampusStr.linkedCourse()} · $courseName", style = styles.body2, color = secondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val seat = item.exam?.seat.orEmpty()
                val place = listOfNotNull(item.location.takeIf { it.isNotBlank() },
                    seat.takeIf { it.isNotBlank() }?.let { CampusStr.examCardSeat(it) })
                val summary = item.exam?.summary.orEmpty().takeIf { it.isNotBlank() } ?: place.joinToString("  |  ")
                if (summary.isNotBlank()) {
                    Text(summary, style = styles.body2, color = secondary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (item.note.isNotBlank()) {
                    Text(item.note, style = styles.body2, color = colors.primary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            val statusText = when (slot.status) {
                ExamStatus.Ongoing -> CampusStr.examInProgress()
                ExamStatus.Ended -> TodayStr.ended()
                ExamStatus.Upcoming -> examCountdownLabel(slot, today, minute).orEmpty()
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (statusText.isNotBlank()) {
                    val countdown = Regex("""^(\d+)(.*)$""").find(statusText)
                    val statusColor = if (slot.status == ExamStatus.Ended) {
                        colors.onSurfaceVariantActions
                    } else {
                        colors.primary
                    }
                    val styled = buildAnnotatedString {
                        if (countdown != null) {
                            withStyle(SpanStyle(color = colors.primary, fontSize = 20.sp, fontWeight = FontWeight.Medium)) {
                                append(countdown.groupValues[1])
                            }
                            withStyle(
                                SpanStyle(
                                    color = colors.onSurfaceVariantActions,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            ) {
                                append(countdown.groupValues[2])
                            }
                        } else {
                            withStyle(SpanStyle(fontSize = 17.sp)) {
                                append(statusText)
                            }
                        }
                    }
                    Text(
                        text = styled,
                        style = styles.title3,
                        fontWeight = FontWeight.Medium,
                        color = statusColor,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                Icon(
                    NexioIcons.ChevronForward,
                    CampusStr.editExam(),
                    Modifier.size(18.dp),
                    tint = secondary,
                )
            }
        }
    }
}
