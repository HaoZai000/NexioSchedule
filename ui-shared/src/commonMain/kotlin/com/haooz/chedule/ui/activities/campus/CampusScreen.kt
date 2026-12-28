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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalUriHandler
import com.haooz.chedule.data.campus.CampusExtension
import com.haooz.chedule.data.campus.ExtensionAction
import com.haooz.chedule.data.platform.showToast
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.haooz.chedule.data.campus.CampusCredits
import com.haooz.chedule.data.backup.NoopScheduleFileController
import com.haooz.chedule.data.backup.ScheduleFileController
import com.haooz.chedule.data.campus.CampusCourseSelectionStore
import com.haooz.chedule.data.campus.CampusCreditsStore
import com.haooz.chedule.data.campus.CampusFieldKind
import com.haooz.chedule.data.campus.CampusGradeStore
import com.haooz.chedule.data.campus.CampusPackRepository
import com.haooz.chedule.data.campus.CampusPackStore
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.campus.CampusUpdateStore
import com.haooz.chedule.data.model.CampusTerm
import com.haooz.chedule.data.platform.DisplayLang
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.util.localDateTimeAt
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.ui.activities.classschedule.rememberAppMinuteClock
import com.haooz.chedule.ui.activities.main.CampusHomeFrame
import com.haooz.chedule.ui.activities.main.CampusPullState
import com.haooz.chedule.ui.activities.main.CampusReturnHeight
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.nexioui.motion.ParallelMorphCoordinator
import com.haooz.nexioui.motion.TransitionLayerSnapshot
import com.haooz.nexioui.motion.morphSourceExclusion
import com.haooz.nexioui.motion.rememberParallelMorphCoordinator
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.nexioui.motion.MORPH_BACKGROUND_DIM_LIGHT_CARD
import com.haooz.nexioui.motion.morphDimAlpha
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.PathParser
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.util.parseHmMinutes
import com.haooz.chedule.i18n.ChromeStr
import kotlinx.datetime.number
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import com.haooz.nexioui.icon.extended.Refresh
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.softglass.backdrop.GlassBackdrop
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.concurrent.Volatile
import kotlin.math.ceil
import kotlin.math.floor
import com.haooz.nexioui.motion.LiveMirroredMorphBackdrop
import com.haooz.chedule.ui.activities.main.rememberCampusColors

internal enum class CampusService(
    val title: L10n,
    val icon: ImageVector,
    val emptyHint: L10n,
    val emptyTitle: L10n = CampusStr.unavailable,
    /** 图标颜色：深浅模式共用同一套高饱和色。 */
    val accent: Color,
) {
    /** 学校登录：入口卡单独渲染在服务网格上方，不在网格里重复出现。 */
    Login(
        CampusStr.school, NexioIcons.ContactsCircle, CampusStr.loginMethods,
        accent = Color(0xFF4F95FF)
    ),
    Exams(
        CampusStr.exams, CampusIcons.exams, CampusStr.examsHint, CampusStr.empty,
        accent = Color(0xFFFF8E52)
    ),
    Grades(
        CampusStr.grades, CampusIcons.grades, CampusStr.gradesHint,
        accent = Color(0xFF2CD68F)
    ),
    Update(
        CampusStr.update, CampusIcons.update, CampusStr.updateHint,
        accent = Color(0xFFF5BC33)
    ),
    Credits(
        CampusStr.credits, CampusIcons.credits, CampusStr.creditsHint,
        accent = Color(0xFF9E87FF)
    ),
    CourseSelection(
        CampusStr.courseSelection, CampusIcons.courseSelection, CampusStr.courseSelectionHint,
        accent = Color(0xFFF26D9B)
    ),
    Rooms(CampusStr.rooms, CampusIcons.rooms, CampusStr.extraSearch, accent = Color(0xFF259994)),
    Utilities(CampusStr.utilities, CampusIcons.power, CampusStr.utilities, accent = Color(0xFF4988DB)),
    ;

    companion object {
        /** 两列网格里的服务卡片。 */
        val gridEntries = listOf(Exams, Grades, Update, Credits, CourseSelection)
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
    // 首帧先用后台预热/上一次的快照，详情开合时也在 IO 线程刷新，不再同步读盘卡住下拉。
    val initialSnapshot = remember { cachedCampusHomeSnapshot() ?: CampusHomeSnapshot() }
    val snapshot by produceState(initialValue = initialSnapshot, key1 = cacheKey) {
        value = refreshCampusHomeSnapshot()
    }
    val cachedGrades = snapshot.grades
    val cachedCredits = snapshot.creditRequirements
    val cachedCourseSelection = snapshot.courseSelection
    val cachedUpdatedAt = snapshot.lastUpdatedAt
    val schoolSummary = snapshot.school
    val extension = snapshot.extension
    val exams = remember(items, today, minute) { examSchedule(items, today, minute) }
    // 图层由页面持有，避免列表项离开可视区域时释放返回动画的源卡。
    val sources = CampusService.entries.associateWith { service ->
        val layer = rememberGraphicsLayer()
        remember(layer) { CampusSource(service, TransitionLayerSnapshot(layer)) }
    }
    val windowSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val blurTarget = with(density) { 12.dp.toPx() }

    // 会话列表由 NexioUI 并行协调器管理；背景不再是快照，首页实时绘制、直接吃缩放与模糊。
    val coordinatorHolder =
        remember { arrayOfNulls<ParallelMorphCoordinator<CampusPagePayload>>(1) }
    val morph = rememberParallelMorphCoordinator<CampusPagePayload>(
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

    val pageKey = listOf(exams, today, windowSize, cachedUpdatedAt, schoolSummary)
    NavigationBackHandlerFor(
        enabled = pull.showingCampus && !hasSessions,
        onBackCompleted = onClose,
        onBackCancelled = {},
    )
    val campusDimDark = isAppDarkTheme()
    Box(Modifier.fillMaxSize()) {
            // 实时首页：缩放 + 四周镜像 + 整屏模糊，进度只在绘制期读，不触发组合重组
            LiveMirroredMorphBackdrop(
                shrink = { morph.backdropScale() },
                blurRadiusPx = { morph.backdropBlur() * blurTarget },
                backgroundColor = rememberCampusColors().colorScheme.surface,
                dimAlpha = {
                    morph.backdropDim().morphDimAlpha(
                        campusDimDark,
                        MORPH_BACKGROUND_DIM_LIGHT_CARD,
                    )
                },
                dimColor = if (campusDimDark) Color(0xFF2C2C2C) else Color.Black,
            ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (hasSessions) Modifier.clearAndSetSemantics {} else Modifier),
            ) {
                CampusHomeFrame(pull) {
                    DocumentPageScaffold(
                        title = CampusStr.title(),
                        onBack = onClose,
                        recordKey = pageKey,
                        fixedTitleOnly = true,
                    ) { behavior, _ ->
                        CampusList(
                            behavior,
                            Modifier.closeAtEnd(onClose),
                            extraBottom = CampusReturnHeight
                        ) {
                            item {
                                CampusEntries(
                                    exams = exams,
                                    today = today,
                                    grades = cachedGrades,
                                    creditRequirements = cachedCredits,
                                    courseSelection = cachedCourseSelection,
                                    lastUpdatedAt = cachedUpdatedAt,
                                    school = schoolSummary,
                                    extension = extension,
                                    entryModifier = { service ->
                                        sources.getValue(service).entryModifier()
                                    },
                                    onOpen = { service -> openService(service) },
                                )
                            }
                        }
                    }
                }
            }
            }
            // 服务详情浮层在背景之上：退出中的旧页继续播完，点开的新页在上层并行展开。
            CampusMorphSessionHost(morph = morph) { service, back ->
                when (service) {
                    CampusService.Login -> CampusLoginScreen(onBack = back, filePicker = filePicker)
                    CampusService.Exams -> ExamScheduleScreen(
                        viewModel,
                        exams,
                        today,
                        minute,
                        onBack = back
                    )

                    CampusService.Grades -> CampusGradesScreen(onBack = back)
                    CampusService.Credits -> CampusCreditsScreen(onBack = back)
                    CampusService.CourseSelection -> CampusCourseSelectionScreen(onBack = back)
                    CampusService.Update -> CampusUpdateScreen(viewModel, onBack = back)
                    CampusService.Rooms, CampusService.Utilities ->
                        ExtensionScreen(service, extension, back)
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

internal data class CampusHomeSnapshot(
    val grades: List<CampusRecord> = emptyList(),
    val creditRequirements: List<CampusRecord> = emptyList(),
    val courseSelection: List<CampusRecord> = emptyList(),
    val lastUpdatedAt: Long = 0L,
    val school: SchoolSummary = SchoolSummary(),
    val extension: CampusExtension? = null,
)

private val campusHomeSnapshotLock = Mutex()

@Volatile
private var campusHomeSnapshot: CampusHomeSnapshot? = null

@Volatile
private var campusHomeSnapshotSource: String? = null

private fun cachedCampusHomeSnapshot(): CampusHomeSnapshot? =
    campusHomeSnapshot.takeIf { campusHomeSnapshotSource == CampusPackStore.activeSource() }

private fun buildCampusHomeSnapshot(): CampusHomeSnapshot {
    val repo = CampusPackRepository.shared
    val update = CampusUpdateStore.load()
    val lastUpdatedAt =
        if (CampusUpdateStore.isBoundTo(CampusPackStore.activeSource(), update.targetScheduleId)) {
            update.lastUpdatedAt
        } else 0L
    val school = loadSchoolSummary()
    val extension = if (!school.configured) null else {
        repo.selectedPackId()?.let { repo.installedPack(it) }?.let { repo.extension(it) }
    }
    return CampusHomeSnapshot(
        grades = CampusGradeStore.load(),
        creditRequirements = CampusCreditsStore.load(),
        courseSelection = CampusCourseSelectionStore.load(),
        lastUpdatedAt = lastUpdatedAt,
        school = school,
        extension = extension,
    )
}

private suspend fun refreshCampusHomeSnapshot(): CampusHomeSnapshot =
    campusHomeSnapshotLock.withLock {
        val (source, snapshot) = withContext(ioDispatcher) {
            val source = CampusPackStore.activeSource()
            source to buildCampusHomeSnapshot()
        }
        campusHomeSnapshotSource = source
        campusHomeSnapshot = snapshot
        snapshot
    }

/** 首页内容在后台预热，用户首次下拉时可以直接命中内存快照。 */
@Composable
internal fun CampusHomePreloader() {
    LaunchedEffect(Unit) {
        if (cachedCampusHomeSnapshot() == null) refreshCampusHomeSnapshot()
    }
}

internal data class SchoolSummary(
    val packName: String = "",
    val account: String = "",
    val configured: Boolean = false,
)

/** 学校登录卡的外显：优先当前选中的功能包，其次已配置、已安装的第一个。 */
internal fun loadSchoolSummary(): SchoolSummary {
    val repository = CampusPackRepository.shared
    val id = repository.selectedPackId() ?: return SchoolSummary()
    if (repository.isDebugPack(id)) return SchoolSummary()
    val pack = repository.installedPack(id) ?: return SchoolSummary()
    val stored = CampusPackStore.get(pack.id)
    val field = pack.fields.firstOrNull {
        it.required && it.kind == CampusFieldKind.TEXT && stored[it.key].orEmpty().isNotBlank()
    }
        ?: pack.fields.firstOrNull {
            it.kind == CampusFieldKind.TEXT && stored[it.key].orEmpty().isNotBlank()
        }
    val account = field?.let {
        val label = it.label.resolve(DisplayLang.tag)
        val value = stored[it.key].orEmpty().trim()
        if (label.isBlank()) value else "$label $value"
    }.orEmpty()
    return SchoolSummary(
        packName = pack.name.resolve(DisplayLang.tag).ifBlank { pack.id },
        account = account,
        configured = CampusPackStore.isConfigured(pack, stored),
    )
}

@Composable
internal fun CampusEntries(
    exams: List<ExamSlot>,
    today: LocalDate,
    grades: List<CampusRecord> = emptyList(),
    creditRequirements: List<CampusRecord> = emptyList(),
    courseSelection: List<CampusRecord> = emptyList(),
    lastUpdatedAt: Long = 0L,
    school: SchoolSummary = SchoolSummary(),
    extension: CampusExtension? = null,
    entryModifier: @Composable (CampusService) -> Modifier,
    onOpen: (CampusService) -> Unit,
) {
    val extra = extension?.actions.orEmpty().groupBy { it.service() }
    val ready = remember(extension) {
        extension?.profiles.orEmpty().filterValues { it.saved() != null }.keys
    }
    val entries = CampusService.gridEntries + listOf(CampusService.Rooms, CampusService.Utilities).filter { it in extra }
    val handler = LocalUriHandler.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SchoolEntry(
            school,
            entryModifier(CampusService.Login),
            onClick = { onOpen(CampusService.Login) })
        // 按列独立排版，考试预览变高时只推开它下方的课表更新。
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) { column ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (index in column until entries.size step 2) {
                        val service = entries[index]
                        val enabled = extra[service].orEmpty().any { it.auth == null || it.auth in ready }
                        ServiceEntry(
                            service,
                            entryModifier(service),
                            onClick = {
                                val action = extra[service]?.singleOrNull()
                                when {
                                    action?.url != null -> openOfficial(handler, checkNotNull(action.url))
                                    service in extra && !enabled -> onOpen(CampusService.Login)
                                    else -> onOpen(service)
                                }
                            }) {
                            when (service) {
                                CampusService.Exams -> ExamPreview(exams, today)
                                CampusService.Grades -> GradePreview(grades, today)
                                CampusService.Credits -> CreditPreview(creditRequirements, grades)
                                CampusService.CourseSelection -> CourseSelectionPreview(courseSelection)
                                CampusService.Update -> UpdatePreview(lastUpdatedAt)
                                else -> Text(
                                    extensionPreview(extra[service].orEmpty(), enabled), style = NexioTheme.textStyles.footnote1,
                                    color = NexioTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchoolEntry(
    summary: SchoolSummary,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(start = 14.dp, end = 18.dp, top = 16.dp, bottom = 16.dp),
        showIndication = true,
        cornerRadius = CampusEntryRadius,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(NexioIcons.ContactsCircle, null, Modifier.size(40.dp), tint = CampusService.Login.accent)
            Column(Modifier.weight(1f)) {
                val loggedIn = summary.configured && summary.packName.isNotBlank()
                Text(
                    if (loggedIn) summary.packName else CampusStr.school(),
                    style = styles.headline1,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                val detail = when {
                    summary.packName.isBlank() -> CampusStr.loginMethods()
                    !summary.configured -> CampusStr.packNotConfigured()
                    summary.account.isNotBlank() -> summary.account
                    else -> CampusStr.packConfigured()
                }
                Text(
                    detail,
                    style = styles.body2,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                NexioIcons.ChevronForward,
                null,
                Modifier.size(18.dp),
                tint = colors.onSurfaceVariantSummary
            )
        }
    }
}

@Composable
private fun CourseSelectionPreview(records: List<CampusRecord>) {
    val styles = NexioTheme.textStyles
    if (records.isEmpty()) {
        Text(
            CampusStr.courseSelectionHint(),
            style = styles.footnote1,
            color = NexioTheme.colorScheme.onSurfaceVariantSummary
        )
        return
    }
    Text(
        CampusStr.courseSelectionCount(records.size),
        style = styles.body2,
        color = NexioTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    Text(
        records.take(2).joinToString(" · ") { it.title },
        style = styles.footnote1,
        color = NexioTheme.colorScheme.onSurfaceVariantSummary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun UpdatePreview(lastUpdatedAt: Long) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    if (lastUpdatedAt <= 0L) {
        Text(CampusStr.updateNever(), style = styles.body2, color = colors.onSurfaceVariantSummary)
        return
    }
    Text(
        text = CampusStr.updateLastAt(campusTimestamp(lastUpdatedAt)),
        style = styles.body2,
        color = colors.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

internal fun campusTimestamp(epochMillis: Long): String {
    if (epochMillis <= 0L) return ""
    val time = localDateTimeAt(epochMillis)
    fun Int.pad2() = toString().padStart(2, '0')
    return "${time.year}-${time.month.number.pad2()}-${time.day.pad2()} " +
            "${time.hour.pad2()}:${time.minute.pad2()}"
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
        Row(
            Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(service.icon, null, Modifier.size(26.dp), tint = service.accent)
            Icon(
                NexioIcons.ChevronForward,
                null,
                Modifier.size(18.dp),
                tint = colors.onSurfaceVariantSummary
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            service.title(),
            style = NexioTheme.textStyles.headline1,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface
        )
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
        Text(
            if (exams.isEmpty()) CampusStr.addFirst() else CampusStr.allEnded(),
            style = styles.footnote1, color = colors.onSurfaceVariantSummary
        )
        return
    }
    val ongoing = next.status == ExamStatus.Ongoing
    val title = buildAnnotatedString {
        if (ongoing) append(CampusStr.now() + " ")
        withStyle(SpanStyle(color = colors.primary)) { append(next.item.title) }
    }
    Text(
        title,
        style = styles.body2,
        color = colors.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
    val term = CampusTerm.of(next.date)
    if (term != CampusTerm.of(today)) {
        Text(
            term.label(), Modifier.padding(top = 4.dp), style = styles.footnote1,
            color = colors.onSurfaceVariantSummary
        )
    }
    val time = if (ongoing) next.timeRange else "${next.dateLabel(today)}\n${next.timeRange}"
    Text(
        time, Modifier.padding(top = 4.dp), style = styles.footnote1,
        color = colors.onSurfaceVariantSummary
    )
    if (next.item.location.isNotBlank()) {
        Text(
            next.item.location, style = styles.footnote1, color = colors.onSurfaceVariantSummary,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GradePreview(records: List<CampusRecord>, today: LocalDate) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val latest = remember(records, today) { gradeSections(records, today).firstOrNull() }
    if (latest == null) {
        Text(
            CampusStr.gradesHint(),
            style = styles.footnote1,
            color = colors.onSurfaceVariantSummary
        )
        return
    }
    val scores = remember(latest) {
        latest.records.mapNotNull { CampusCredits.scoreOf(it).trim().toDoubleOrNull() }
    }
    Text(
        latest.label, style = styles.body2, color = colors.onSurface, maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
    val summary = buildString {
        append(CampusStr.gradesCount(latest.records.size))
        if (scores.isNotEmpty()) {
            append(" · ")
            append(CampusStr.gradesAverage(CampusCredits.formatCredit(scores.average())))
        }
    }
    Text(
        summary, Modifier.padding(top = 4.dp), style = styles.footnote1,
        color = colors.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun CreditPreview(requirements: List<CampusRecord>, grades: List<CampusRecord>) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val progress =
        remember(requirements, grades) { CampusCredits.requirements(requirements, grades) }
    if (progress.isEmpty()) {
        if (grades.isEmpty()) {
            Text(
                CampusStr.creditsHint(),
                style = styles.footnote1,
                color = colors.onSurfaceVariantSummary
            )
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
            CampusStr.creditPreviewGroup(
                creditGroupLabel(primaryGroup),
                earned(primary),
                required(primary)
            ),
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

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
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

/** 入口和空态共用同一组轮廓，着色由各自的 Icon 提供。 */
internal object CampusIcons {
    val rooms = outline("Classroom", "M3 21 H21 M5 21 V4 H19 V21 M10 21 V14 H14 V21 M9 8 H10 M14 8 H15")
    val power = outline("Electricity", "M13 2 L4 14 H11 L10 22 L20 9 H13 Z")
    val exams = outline(
        "ExamTicket",
        "M5 4.5 H19 Q22 4.5 22 7.5 V9.5 C18.8 9.9 18.8 14.1 22 14.5 V16.5 " +
                "Q22 19.5 19 19.5 H5 Q2 19.5 2 16.5 V14.5 C5.2 14.1 5.2 9.9 2 9.5 V7.5 Q2 4.5 5 4.5 Z " +
                "M16.4 12 A4.4 4.4 0 1 1 7.6 12 A4.4 4.4 0 1 1 16.4 12 Z M12 9.7 V12 L13.6 13",
    )

    val grades = outline(
        "GradeLookup",
        "M18.2 10.5 A7.7 7.7 0 1 1 2.8 10.5 A7.7 7.7 0 1 1 18.2 10.5 Z " +
                "M16 16 L21.2 21.2 M7.2 13.4 V11.3 M10.5 13.4 V7.6 M13.8 13.4 V9.4",
    )

    val update = outline(
        "TimetableUpdate",
        "M10.3 20.5 H6.5 Q3 20.5 3 17 V8 Q3 4.5 6.5 4.5 H17.5 Q21 4.5 21 8 V10 " +
                "M7.5 2.5 V6.5 M16.5 2.5 V6.5 M3 9.5 H21 M6.7 13 H9.6 M6.7 16.7 H8.3 " +
                "M21.4 15.8 A4.4 4.4 0 1 0 21.2 19 M21.4 12.9 V15.8 H18.5",
    )

    val credits = outline(
        "ElectiveCredits",
        "M2.5 9 Q1.5 8.5 2.5 8 L11 3.9 Q12 3.4 13 3.9 L21.5 8 Q22.5 8.5 21.5 9 " +
                "L13 13.1 Q12 13.6 11 13.1 Z M5.5 10.6 V15.8 C5.5 19.8 18.5 19.8 18.5 15.8 V10.6 " +
                "M21.5 8.6 V16.2 M21.5 18.8 V19.8",
    )

    val courseSelection = outline(
        "CourseSelection",
        "M4 4.5 H16 Q19 4.5 19 7.5 V18 Q19 20.5 16 20.5 H6 Q4 20.5 4 18.5 Z " +
                "M7 8.5 H15 M7 12 H12 M7 15.5 H10 M17.5 13.5 H21.5 M19.5 11.5 V15.5",
    )

    private fun outline(name: String, path: String): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = PathParser().parsePathString(path).toNodes(),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()
}

internal fun CampusTerm.label(): String = CampusStr.academicTerm(startYear, startYear + 1, number)

internal data class CampusSection<T>(
    val term: CampusTerm,
    val isCurrent: Boolean,
    val records: List<T>
) {
    val heading: String? get() = if (isCurrent) null else term.label()
}

/** 先展示本学期和后续安排，再从近到远回看历史。组内保留各功能自己的排序。 */
internal fun <T> campusSections(
    records: List<T>,
    today: LocalDate,
    dateOf: (T) -> LocalDate,
): List<CampusSection<T>> {
    val current = CampusTerm.of(today)
    val grouped = records.groupBy { CampusTerm.of(dateOf(it)) }
    val (history, upcoming) = grouped.keys.partition { it < current }
    return (upcoming.sorted() + history.sortedDescending()).map { term ->
        CampusSection(term, term == current, grouped.getValue(term))
    }
}

internal enum class ExamStatus { Ongoing, Upcoming, Ended }

internal data class ExamSlot(val item: AgendaItem, val date: LocalDate, val status: ExamStatus) {
    val timeRange: String get() = "${item.startTime}–${item.endTime}"

    fun dateLabel(today: LocalDate): String =
        ChromeStr.dayTitle(
            date.year,
            date.month.number,
            date.day,
            date.dayOfWeek.ordinal + 1,
            today.year
        )
}

internal fun examSchedule(items: List<AgendaItem>, today: LocalDate, minute: Int): List<ExamSlot> {
    val slots = items.mapNotNull { item ->
        if (item.exam == null) return@mapNotNull null
        val date = item.anchorDate() ?: return@mapNotNull null
        val start = parseHmMinutes(item.startTime) ?: return@mapNotNull null
        val end = parseHmMinutes(item.endTime) ?: return@mapNotNull null
        val status = when {
            date < today || (date == today && minute >= end) -> ExamStatus.Ended
            date > today || minute < start -> ExamStatus.Upcoming
            else -> ExamStatus.Ongoing
        }
        ExamSlot(item, date, status)
    }
    // 下一场离现在最近；已结束的考试则从最近一场往回查。
    val byStart = compareBy<ExamSlot>({ it.date }, { parseHmMinutes(it.item.startTime) })
    return slots.sortedWith(compareBy<ExamSlot> { it.status }.thenComparator { a, b ->
        if (a.status == ExamStatus.Ended) byStart.compare(b, a) else byStart.compare(a, b)
    })
}

@Composable
internal fun CampusRefreshAction(
    loading: Boolean,
    backdrop: GlassBackdrop,
    backdropAlpha: Float,
    shadowAlpha: Float,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 26.dp,
) {
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(loading) {
        if (loading) {
            while (isActive) {
                val start = rotation.value
                val target = (floor(start / 360f) + 1f) * 360f
                rotation.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 700, easing = LinearEasing),
                )
            }
        } else {
            val current = rotation.value
            if (current % 360f != 0f) {
                val target = ceil(current / 360f) * 360f
                rotation.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                )
            }
            if (rotation.value != 0f) rotation.snapTo(0f)
        }
    }
    val tint =
        if (NexioTheme.isDark) Color.White.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.85f)
    IconButton(
        onClick = { if (!loading) onClick() },
        backdrop = backdrop,
        contentDescription = contentDescription,
        modifier = modifier,
        backdropAlpha = backdropAlpha,
        shadowAlpha = shadowAlpha,
    ) {
        Icon(
            imageVector = NexioIcons.Normal.Refresh,
            contentDescription = null,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer { rotationZ = rotation.value },
            tint = tint,
        )
    }
}


internal fun ExtensionAction.service(): CampusService = when (id) {
    "classrooms" -> CampusService.Rooms
    "water", "electricity", "utilities" -> CampusService.Utilities
    else -> error("Unknown extension service")
}

private fun extensionPreview(actions: List<ExtensionAction>, enabled: Boolean): String {
    val item = actions.singleOrNull()
    return when {
        item?.app != null -> checkNotNull(item.app).name.resolve()
        item?.url != null -> item.url.orEmpty().substringAfter("://").substringBefore('/').substringBefore('?')
        !enabled -> CampusStr.extraSetup()
        else -> actions.joinToString(" · ") { it.title.resolve() }
    }
}

internal fun openOfficial(handler: androidx.compose.ui.platform.UriHandler, url: String) {
    try {
        handler.openUri(url)
    } catch (_: Exception) {
        showToast(CampusStr.unavailable())
    }
}

/** 只能唤起目标应用的普通桌面入口，不接受组件、Intent URI、参数或凭据。 */
val LocalSchoolAppLauncher = staticCompositionLocalOf<((String) -> Boolean)?> { null }

@Composable
private fun ExtensionScreen(service: CampusService, extension: CampusExtension?, back: () -> Unit) {
    val actions = extension?.actions.orEmpty().filter { it.service() == service }
    if (service == CampusService.Utilities && extension != null &&
        actions.isNotEmpty() && actions.all { it.auth != null }
    ) {
        UtilitiesScreen(extension, actions, onBack = back)
        return
    }
    var selected by remember(extension, service) { mutableStateOf(actions.singleOrNull()) }
    val handler = LocalUriHandler.current
    val action = selected
    val app = action?.app
    val launchSchoolApp = LocalSchoolAppLauncher.current
    val profile = action?.let { extension?.profileFor(it.id) }
    val form = if (profile?.needsSetup == true) key(profile) {
        rememberCampusLoginForm(profile.pack, false) { profile.saved().orEmpty() }
    } else null
    val values = remember(profile, form?.stored) { profile?.saved() }
    DocumentPageScaffold(
        title = action?.title?.resolve() ?: service.title(),
        onBack = { if (actions.size > 1 && action != null) selected = null else back() },
    ) { behavior, backdrop ->
        val pack = profile?.pack
        val spec = pack?.recordsCapabilities()?.find { it.id == action.id }
        when {
            app != null -> CampusList(behavior) {
                item {
                    val name = app.name.resolve()
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(app.guide.resolve(), style = NexioTheme.textStyles.body2)
                        if (launchSchoolApp != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                insideMargin = PaddingValues(16.dp),
                                onClick = {
                                    if (!launchSchoolApp(app.packageName)) showToast(CampusStr.appMissing(name))
                                },
                            ) {
                                Text(CampusStr.openSchoolApp(name), style = NexioTheme.textStyles.title4)
                                Text(app.packageName, style = NexioTheme.textStyles.footnote1)
                            }
                        } else Text(CampusStr.useSchoolApp(name))
                        app.webAlternative?.let { page ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                insideMargin = PaddingValues(16.dp),
                                onClick = { openOfficial(handler, page) },
                            ) { Text(checkNotNull(app.webTitle).resolve(), style = NexioTheme.textStyles.title4) }
                        }
                    }
                }
            }
            profile != null && values == null -> CampusList(behavior) {
                item(key = profile.storageId) { ExtensionProfilePanel(profile, form) }
            }
            extension == null || actions.isEmpty() -> CampusList(behavior) {
                item { Text(CampusStr.extraSetup()) }
            }
            spec != null && values != null -> key(profile, action.id) {
                val creds = remember(profile, values) { profile.credentials(values) }
                PackRecordsView(behavior, pack, spec, creds, backdrop)
            }
            else -> CampusList(behavior) {
                actions.forEach { item ->
                    item(key = item.id) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val url = item.url
                                if (url == null) selected = item else openOfficial(handler, url)
                            },
                            insideMargin = PaddingValues(18.dp),
                        ) {
                            Text(item.title.resolve(), style = NexioTheme.textStyles.title4)
                            val target = extension.profileFor(item.id)
                            if (target != null && remember(target) { target.saved() == null }) {
                                Text(CampusStr.extraSetup(), style = NexioTheme.textStyles.footnote1)
                            }
                        }
                    }
                }
            }
        }
    }
}
