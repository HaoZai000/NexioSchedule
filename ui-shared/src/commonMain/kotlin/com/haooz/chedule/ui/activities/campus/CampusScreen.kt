package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.haooz.chedule.data.model.CampusTerm
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.ui.activities.classschedule.rememberAppMinuteClock
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.utils.TransitionLayerSnapshot
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.ChevronForward
import com.haooz.nexioui.icon.extended.ContactsCircle
import com.haooz.nexioui.icon.extended.Layers
import com.haooz.nexioui.icon.extended.Months
import com.haooz.nexioui.icon.extended.Tasks
import com.haooz.nexioui.icon.extended.Update
import com.haooz.nexioui.navigationback.NavigationBackHandlerFor
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.scrolledge.scrollEdge
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.softglass.shape.continuousBorder
import com.haooz.softglass.shape.continuousSurface
import kotlinx.datetime.LocalDate

internal enum class CampusService(
    val title: L10n,
    val icon: ImageVector,
    val emptyHint: L10n,
    val emptyTitle: L10n = CampusStr.unavailable,
) {
    Exams(CampusStr.exams, NexioIcons.Months, CampusStr.examsHint, CampusStr.empty),
    Grades(CampusStr.grades, NexioIcons.Tasks, CampusStr.gradesHint),
    Update(CampusStr.update, NexioIcons.Update, CampusStr.updateHint),
    Credits(CampusStr.credits, NexioIcons.Layers, CampusStr.creditsHint),
}

@Composable
internal fun CampusScreen(viewModel: CourseViewModel, onClose: () -> Unit) {
    val items by viewModel.agendaItems.collectAsState()
    val minute = rememberAppMinuteClock().minute.intValue
    val today = todayLocalDate()
    val exams = remember(items, today, minute) { examSchedule(items, today, minute) }
    var selected by remember { mutableStateOf<CampusSource?>(null) }
    // 图层由页面持有，避免列表项离开可视区域时释放返回动画的源卡。
    val sources = CampusService.entries.associateWith { service ->
        val layer = rememberGraphicsLayer()
        remember(layer) { CampusSource(service, TransitionLayerSnapshot(layer)) }
    }
    NavigationBackHandlerFor(enabled = selected == null, onBackCompleted = onClose, onBackCancelled = {})
    val pageKey = Triple(exams, selected?.service, today)
    Box(Modifier.fillMaxSize()) {
        CampusPageTransition(
            source = selected,
            pageKey = pageKey,
            onClosed = { selected = null },
            home = {
                DocumentPageScaffold(title = CampusStr.title(), onBack = onClose, recordKey = pageKey) { behavior, _ ->
                    CampusList(behavior, Modifier.closeAtEnd(onClose)) {
                        item {
                            CampusEntries(
                                exams = exams,
                                today = today,
                                entryModifier = { service -> sources.getValue(service).entryModifier(selected) },
                                onOpen = { service ->
                                    val source = sources.getValue(service)
                                    if (selected == null && !source.bounds.isEmpty) selected = source
                                },
                            )
                        }
                        item {
                            Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Text(CampusStr.close(), style = NexioTheme.textStyles.footnote1,
                                    color = NexioTheme.colorScheme.onSurfaceVariantSummary)
                            }
                        }
                    }
                }
            },
        ) { service, back ->
            when (service) {
                CampusService.Exams -> ExamScheduleScreen(viewModel, exams, today, onBack = back)
                CampusService.Grades, CampusService.Update, CampusService.Credits -> {
                    DocumentPageScaffold(title = service.title(), onBack = back) { behavior, _ ->
                        CampusList(behavior) { campusEmptyState(service) }
                    }
                }
            }
        }
    }
}

internal fun CampusSource.entryModifier(selected: CampusSource?): Modifier =
    Modifier.onGloballyPositioned {
        bounds = Rect(it.positionInRoot(), it.size.toSize())
    }.drawWithContent {
        card.layer.record { this@drawWithContent.drawContent() }
        if (this@entryModifier !== selected) drawLayer(card.layer)
    }

internal fun LazyListScope.campusEmptyState(service: CampusService) {
    item(key = "empty") {
        val colors = NexioTheme.colorScheme
        val topSpace = Modifier.fillParentMaxHeight(0.16f)
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(topSpace)
            CampusEmptyIllustration(service.icon)
            Text(
                text = service.emptyTitle(),
                modifier = Modifier.padding(top = 20.dp),
                style = NexioTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = service.emptyHint(),
                modifier = Modifier.widthIn(max = 320.dp).padding(top = 8.dp),
                style = NexioTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CampusEmptyIllustration(icon: ImageVector) {
    val colors = NexioTheme.colorScheme
    val paper = Modifier.size(width = 64.dp, height = 78.dp)
    Box(Modifier.size(width = 96.dp, height = 92.dp), contentAlignment = Alignment.Center) {
        Box(paper.offset(x = (-8).dp, y = (-2).dp).rotate(-12f)
            .continuousSurface(color = colors.primary.copy(alpha = 0.14f), cornerRadius = 12.dp))
        Column(
            modifier = paper.offset(x = 5.dp, y = 3.dp)
                .continuousSurface(color = colors.surfaceContainer, cornerRadius = 12.dp)
                .continuousBorder(width = 1.dp, color = colors.primary.copy(alpha = 0.24f), cornerRadius = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, null, Modifier.size(30.dp), tint = colors.primary)
            Spacer(Modifier.height(10.dp))
            Spacer(Modifier.size(34.dp, 3.dp).continuousSurface(colors.primary.copy(alpha = 0.24f), 1.5.dp))
            Spacer(Modifier.height(5.dp))
            Spacer(Modifier.size(22.dp, 3.dp).continuousSurface(colors.primary.copy(alpha = 0.16f), 1.5.dp))
        }
    }
}

@Composable
internal fun CampusEntries(
    exams: List<ExamSlot>,
    today: LocalDate,
    entryModifier: (CampusService) -> Modifier,
    onOpen: (CampusService) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SchoolEntry()
        // 按列独立排版，考试预览变高时只推开它下方的课表更新。
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) { column ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (index in column until CampusService.entries.size step 2) {
                        val service = CampusService.entries[index]
                        ServiceEntry(service, entryModifier(service), onClick = { onOpen(service) }) {
                            if (service == CampusService.Exams) {
                                ExamPreview(exams, today)
                            } else {
                                Text(CampusStr.preview(), style = NexioTheme.textStyles.footnote1,
                                    color = NexioTheme.colorScheme.onSurfaceVariantSummary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchoolEntry() {
    val colors = NexioTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { disabled() },
        insideMargin = PaddingValues(18.dp),
        cornerRadius = CampusEntryRadius,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(NexioIcons.ContactsCircle, null, Modifier.size(28.dp), tint = colors.onSurfaceVariantSummary)
            Text(CampusStr.school(), Modifier.weight(1f), style = NexioTheme.textStyles.headline1,
                fontWeight = FontWeight.SemiBold, color = colors.onSurface)
            Text(CampusStr.unavailable(), style = NexioTheme.textStyles.footnote1, color = colors.onSurfaceVariantSummary)
        }
    }
}

@Composable
private fun ServiceEntry(
    service: CampusService,
    modifier: Modifier,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    val colors = NexioTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        showIndication = true,
        cornerRadius = CampusEntryRadius,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Icon(service.icon, null, Modifier.size(26.dp), tint = colors.primary)
            Icon(NexioIcons.ChevronForward, null, Modifier.size(18.dp), tint = colors.onSurfaceVariantSummary)
        }
        Spacer(Modifier.height(14.dp))
        Text(service.title(), style = NexioTheme.textStyles.headline1, fontWeight = FontWeight.SemiBold,
            color = colors.onSurface)
        Spacer(Modifier.height(4.dp))
        preview()
    }
}

@Composable
private fun ExamPreview(exams: List<ExamSlot>, today: LocalDate) {
    val next = exams.firstOrNull()?.takeUnless { it.status == ExamStatus.Ended }
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    if (next == null) {
        Text(if (exams.isEmpty()) CampusStr.addFirst() else CampusStr.allEnded(),
            style = styles.footnote1, color = colors.onSurfaceVariantSummary)
        return
    }
    val ongoing = next.status == ExamStatus.Ongoing
    val title = buildAnnotatedString {
        if (ongoing) append(CampusStr.now() + " ")
        withStyle(SpanStyle(color = colors.primary)) { append(next.item.title) }
    }
    Text(title, style = styles.body2, color = colors.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
    val term = CampusTerm.of(next.date)
    if (term != CampusTerm.of(today)) {
        Text(term.label(), Modifier.padding(top = 4.dp), style = styles.footnote1,
            color = colors.onSurfaceVariantSummary)
    }
    val time = if (ongoing) next.timeRange else "${next.dateLabel(today)}\n${next.timeRange}"
    Text(time, Modifier.padding(top = 4.dp), style = styles.footnote1,
        color = colors.onSurfaceVariantSummary)
    if (next.item.location.isNotBlank()) {
        Text(next.item.location, style = styles.footnote1, color = colors.onSurfaceVariantSummary,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun CampusList(
    behavior: SharedScrollBehavior,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    val tablet = isTabletWidth()
    val state = rememberLazyListState()
    Scaffold(topBar = {}) { padding ->
        val side = if (tablet) 20.dp else 16.dp
        LazyColumn(
            state = state,
            modifier = modifier.fillMaxSize().scrollEdge(state, behavior)
                .collapsibleTopInset(behavior).nestedScroll(behavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                start = side, end = side,
                top = padding.calculateTopPadding() + CollapsibleTopAppBarDefaults.CollapsedHeight +
                    pageTopExtra(tablet, hasSmallTitle = false),
                bottom = padding.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

// 小屏先让列表滚到底；只有手指继续上推的距离计入收起手势。
@Composable
private fun Modifier.closeAtEnd(onClose: () -> Unit): Modifier {
    val close by rememberUpdatedState(onClose)
    val threshold = with(LocalDensity.current) { 64.dp.toPx() }
    return nestedScroll(remember(threshold) {
        object : NestedScrollConnection {
            var distance = 0f
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0) distance = 0f
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0) distance -= available.y
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (distance >= threshold) close()
                distance = 0f
                return Velocity.Zero
            }
        }
    })
}
