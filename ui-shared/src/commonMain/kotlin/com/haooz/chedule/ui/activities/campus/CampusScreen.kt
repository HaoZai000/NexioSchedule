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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.haooz.chedule.data.campus.CampusCredits
import com.haooz.chedule.data.backup.NoopScheduleFileController
import com.haooz.chedule.data.backup.ScheduleFileController
import com.haooz.chedule.data.campus.CampusCreditsStore
import com.haooz.chedule.data.campus.CampusGradeStore
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.model.CampusTerm
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.ui.activities.classschedule.rememberAppMinuteClock
import com.haooz.chedule.ui.activities.main.CampusColors
import com.haooz.chedule.ui.activities.main.CampusHomeFrame
import com.haooz.chedule.ui.activities.main.CampusPullState
import com.haooz.chedule.ui.activities.main.CampusReturnHeight
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.nexioui.motion.LocalMorphSourceExclusions
import com.haooz.nexioui.motion.ParallelMorphCoordinator
import com.haooz.nexioui.motion.TransitionLayerSnapshot
import com.haooz.nexioui.motion.freezeSource
import com.haooz.nexioui.motion.morphSourceExclusion
import com.haooz.nexioui.motion.rememberMorphSourceExclusions
import com.haooz.nexioui.motion.rememberParallelMorphCoordinator
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.ChevronForward
import com.haooz.nexioui.icon.extended.ContactsCircle
import com.haooz.nexioui.navigationback.NavigationBackHandlerFor
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.scrolledge.scrollEdge
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import kotlinx.datetime.LocalDate

internal enum class CampusService(
    val title: L10n,
    val icon: ImageVector,
    val emptyHint: L10n,
    val emptyTitle: L10n = CampusStr.unavailable,
) {
    /** 学校登录：入口卡单独渲染在服务网格上方，不在网格里重复出现。 */
    Login(CampusStr.school, NexioIcons.ContactsCircle, CampusStr.loginMethods),
    Exams(CampusStr.exams, CampusIcons.exams, CampusStr.examsHint, CampusStr.empty),
    Grades(CampusStr.grades, CampusIcons.grades, CampusStr.gradesHint),
    Update(CampusStr.update, CampusIcons.update, CampusStr.updateHint),
    Credits(CampusStr.credits, CampusIcons.credits, CampusStr.creditsHint),
    ;

    companion object {
        /** 两列网格里的服务卡片。 */
        val gridEntries = listOf(Exams, Grades, Update, Credits)
    }
}

@Composable
internal fun CampusScreen(
    viewModel: CourseViewModel,
    pull: CampusPullState,
    filePicker: ScheduleFileController = NoopScheduleFileController,
) {
    val onClose = pull::close
    val items by viewModel.agendaItems.collectAsState()
    val minute = rememberAppMinuteClock().minute.intValue
    val today = todayLocalDate()
    val cacheKey = pull.selectedService
    val cachedGrades = remember(cacheKey) { CampusGradeStore.load() }
    val cachedCredits = remember(cacheKey) { CampusCreditsStore.load() }
    val exams = remember(items, today, minute) { examSchedule(items, today, minute) }
    // 图层由页面持有，避免列表项离开可视区域时释放返回动画的源卡。
    val sources = CampusService.entries.associateWith { service ->
        val layer = rememberGraphicsLayer()
        remember(layer) { CampusSource(service, TransitionLayerSnapshot(layer)) }
    }
    val morphExclusions = rememberMorphSourceExclusions()
    val pageLayer = rememberGraphicsLayer()
    var pageRecordRequest by remember { mutableIntStateOf(0) }
    val pageLastRecorded = remember { intArrayOf(-1) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val windowSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val blurTarget = with(density) { 12.dp.toPx() }

    /** 录一帧首页并冻结成共享背景快照；排除与恢复在同一个 try/finally 里，取消也会恢复源卡。 */
    suspend fun capturePageSnapshot(exclude: Set<Any> = emptySet()): TransitionLayerSnapshot? {
        if (exclude.isNotEmpty()) morphExclusions.excludeSources(exclude)
        try {
            pageRecordRequest++
            while (pageLastRecorded[0] != pageRecordRequest) withFrameNanos { }
            val snapshot = if (pageLayer.size.width > 0 && pageLayer.size.height > 0) {
                TransitionLayerSnapshot(pageLayer)
            } else {
                null
            }
            snapshot?.freezeSource()
            return snapshot
        } finally {
            if (exclude.isNotEmpty()) morphExclusions.restoreSources()
        }
    }

    // 会话列表由 NexioUI 并行协调器管理；这里同步最上层仍存在的服务给外壳做主题/状态栏判定。
    val coordinatorHolder = remember { arrayOfNulls<ParallelMorphCoordinator<CampusPagePayload>>(1) }
    val morph = rememberParallelMorphCoordinator<CampusPagePayload>(
        captureBackdrop = { exclude -> capturePageSnapshot(exclude) },
        onSessionRemoved = { _ ->
            pull.selectedService = coordinatorHolder[0]?.sessions?.lastOrNull()?.payload?.service
        },
    )
    coordinatorHolder[0] = morph
    val hasSessions = morph.hasSessions

    /** 打开一次服务详情：有未退出的全屏会话时忽略；退出中的旧会话不挡新会话并行。 */
    fun openService(service: CampusService) {
        if (morph.hasBlockingSession) return
        val source = sources.getValue(service)
        val bounds = source.bounds
        if (bounds.isEmpty) return
        morph.open(
            sourceIds = setOf(source.sourceId()),
            payload = CampusPagePayload(service, source, bounds),
        )
        pull.selectedService = service
    }

    /** 退出中点击被旧页接住：按共享背景缩放把屏幕坐标换回首页坐标，命中另一入口卡就打开它。 */
    fun clickBackgroundCardAt(tap: Offset) {
        if (rootSize.width <= 0 || rootSize.height <= 0) return
        val scale = morph.backdropScale().coerceIn(0.01f, 1f)
        val centerX = rootSize.width * 0.5f
        val centerY = rootSize.height * 0.5f
        val page = Offset(
            centerX + (tap.x - centerX) / scale,
            centerY + (tap.y - centerY) / scale,
        )
        if (page.x !in 0f..rootSize.width.toFloat() || page.y !in 0f..rootSize.height.toFloat()) return
        val hit = CampusService.entries.firstOrNull { service ->
            val bounds = sources.getValue(service).bounds
            !bounds.isEmpty && bounds.contains(page)
        } ?: return
        openService(hit)
    }

    val pageKey = Triple(exams, today, windowSize)
    NavigationBackHandlerFor(
        enabled = pull.showingCampus && !hasSessions,
        onBackCompleted = onClose,
        onBackCancelled = {},
    )
    // 首页内容/尺寸变化时更新共享底图（不重播形变）；只在有会话挂起时重录。
    LaunchedEffect(pageKey) {
        if (morph.hasSessions) morph.refreshBackdrop()
    }

    CompositionLocalProvider(LocalMorphSourceExclusions provides morphExclusions) {
        Box(Modifier.fillMaxSize().onSizeChanged { rootSize = it }) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (hasSessions) Modifier.clearAndSetSemantics {} else Modifier)
                    .drawWithContent {
                        // 只在被请求时录一帧首页（形变背景用）；共享底图覆盖期间首页整块不画。
                        if (pageLastRecorded[0] != pageRecordRequest) {
                            pageLayer.record { this@drawWithContent.drawContent() }
                            pageLastRecorded[0] = pageRecordRequest
                            drawLayer(pageLayer)
                        } else if (morph.backgroundSnapshot == null) {
                            drawContent()
                        }
                    },
            ) {
                CampusHomeFrame(pull) {
                    DocumentPageScaffold(
                        title = CampusStr.title(),
                        onBack = onClose,
                        recordKey = pageKey,
                        fixedTitleOnly = true,
                    ) { behavior, _ ->
                        CampusList(behavior, Modifier.closeAtEnd(onClose), extraBottom = CampusReturnHeight) {
                            item {
                                CampusEntries(
                                    exams = exams,
                                    today = today,
                                    grades = cachedGrades,
                                    creditRequirements = cachedCredits,
                                    entryModifier = { service -> sources.getValue(service).entryModifier() },
                                    onOpen = { service -> openService(service) },
                                )
                            }
                        }
                    }
                }
            }
            // 首页共享背景：整页快照缩放，露出部分由镜像补齐；缩放/模糊取所有并行会话聚合值。
            CampusMorphBackdrop(morph = morph, blurTargetPx = blurTarget)
            // 服务详情浮层在背景之上：退出中的旧页继续播完，点开的新页在上层并行展开。
            CampusMorphSessionHost(
                morph = morph,
                onClickBackgroundCard = { tap -> clickBackgroundCardAt(tap) },
            ) { service, back ->
                when (service) {
                    CampusService.Login -> CampusLoginScreen(viewModel, onBack = back, filePicker = filePicker)
                    CampusService.Exams -> ExamScheduleScreen(viewModel, exams, today, onBack = back)
                    CampusService.Grades -> CampusGradesScreen(onBack = back)
                    CampusService.Credits -> CampusCreditsScreen(onBack = back)
                    CampusService.Update -> CampusUpdateScreen(viewModel, onBack = back)
                }
            }
        }
    }
}

internal fun CampusSource.sourceId(): String = "campus-entry:${service.name}"

@Composable
internal fun CampusSource.entryModifier(): Modifier =
    morphSourceExclusion(sourceId())
        .onGloballyPositioned {
            bounds = Rect(it.positionInRoot(), it.size.toSize())
        }
        .drawWithContent {
            card.layer.record { this@drawWithContent.drawContent() }
            drawLayer(card.layer)
        }

internal fun LazyListScope.campusEmptyState(service: CampusService) {
    item(key = "empty") {
        LazyPageEmptyState(service.icon, service.emptyTitle(), service.emptyHint())
    }
}

@Composable
internal fun CampusEntries(
    exams: List<ExamSlot>,
    today: LocalDate,
    grades: List<CampusRecord> = emptyList(),
    creditRequirements: List<CampusRecord> = emptyList(),
    entryModifier: @Composable (CampusService) -> Modifier,
    onOpen: (CampusService) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SchoolEntry(entryModifier(CampusService.Login), onClick = { onOpen(CampusService.Login) })
        // 按列独立排版，考试预览变高时只推开它下方的课表更新。
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) { column ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (index in column until CampusService.gridEntries.size step 2) {
                        val service = CampusService.gridEntries[index]
                        ServiceEntry(service, entryModifier(service), onClick = { onOpen(service) }) {
                            when (service) {
                                CampusService.Exams -> ExamPreview(exams, today)
                                CampusService.Grades -> GradePreview(grades, today)
                                CampusService.Credits -> CreditPreview(creditRequirements, grades)
                                else -> Text(CampusStr.preview(), style = NexioTheme.textStyles.footnote1,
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
private fun SchoolEntry(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = NexioTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        showIndication = true,
        cornerRadius = CampusEntryRadius,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(NexioIcons.ContactsCircle, null, Modifier.size(28.dp), tint = colors.primary)
            Text(CampusStr.school(), Modifier.weight(1f), style = NexioTheme.textStyles.headline1,
                fontWeight = FontWeight.SemiBold, color = colors.onSurface)
            Text(CampusStr.loginMethods(), style = NexioTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(NexioIcons.ChevronForward, null, Modifier.size(18.dp), tint = colors.onSurfaceVariantSummary)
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
private fun GradePreview(records: List<CampusRecord>, today: LocalDate) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val latest = remember(records, today) { gradeSections(records, today).firstOrNull() }
    if (latest == null) {
        Text(CampusStr.gradesHint(), style = styles.footnote1, color = colors.onSurfaceVariantSummary)
        return
    }
    val scores = remember(latest) {
        latest.records.mapNotNull { CampusCredits.scoreOf(it).trim().toDoubleOrNull() }
    }
    Text(latest.label, style = styles.body2, color = colors.onSurface, maxLines = 1,
        overflow = TextOverflow.Ellipsis)
    val summary = buildString {
        append(CampusStr.gradesCount(latest.records.size))
        if (scores.isNotEmpty()) {
            append(" · ")
            append(CampusStr.gradesAverage(CampusCredits.formatCredit(scores.average())))
        }
    }
    Text(summary, Modifier.padding(top = 4.dp), style = styles.footnote1,
        color = colors.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun CreditPreview(requirements: List<CampusRecord>, grades: List<CampusRecord>) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val progress = remember(requirements, grades) { CampusCredits.requirements(requirements, grades) }
    if (progress.isEmpty()) {
        if (grades.isEmpty()) {
            Text(CampusStr.creditsHint(), style = styles.footnote1, color = colors.onSurfaceVariantSummary)
        } else {
            val summary = remember(grades) { CampusCredits.summarize(grades) }
            Text(
                CampusStr.creditsEarnedOfTotal(
                    CampusCredits.formatCredit(summary.earned),
                    CampusCredits.formatCredit(summary.total),
                ),
                style = styles.body2,
                color = colors.onSurface,
            )
        }
        return
    }
    val primary = remember(progress) { CampusCredits.primary(progress) }
    val primaryGroup = primary.firstOrNull()?.group.orEmpty()
    val publicElective = progress.filter { it.group == "公选课学分要求" }
    fun earned(items: List<CampusCredits.RequirementProgress>) =
        CampusCredits.formatCredit(items.sumOf { it.earned })
    fun required(items: List<CampusCredits.RequirementProgress>) =
        CampusCredits.formatCredit(items.sumOf { it.required })
    when {
        primaryGroup == "毕业学分要求" -> {
            Text(
                CampusStr.creditPreviewGraduation(earned(primary), required(primary)),
                style = styles.body2,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (publicElective.isNotEmpty() && publicElective.first().group != primaryGroup) {
                Text(
                    CampusStr.creditPreviewPublic(earned(publicElective), required(publicElective)),
                    Modifier.padding(top = 4.dp),
                    style = styles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        primaryGroup == "公选课学分要求" -> Text(
            CampusStr.creditPreviewPublic(earned(primary), required(primary)),
            style = styles.body2,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        // 非标准分组名（其他学校自定义学分要求）直接按包内分组文案展示第一组
        else -> Text(
            CampusStr.creditPreviewGroup(creditGroupLabel(primaryGroup), earned(primary), required(primary)),
            style = styles.body2,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun CampusList(
    behavior: SharedScrollBehavior,
    modifier: Modifier = Modifier,
    extraBottom: Dp = 0.dp,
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
                bottom = padding.calculateBottomPadding() + 32.dp + extraBottom,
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
