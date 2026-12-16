package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.campus.CampusExamSync
import com.haooz.chedule.data.campus.CampusFieldKind
import com.haooz.chedule.data.campus.CampusPack
import com.haooz.chedule.data.campus.CampusPackCategory
import com.haooz.chedule.data.campus.CampusPackField
import com.haooz.chedule.data.campus.CampusPackRepository
import com.haooz.chedule.data.campus.CampusPackRuntime
import com.haooz.chedule.data.campus.CampusPackStore
import com.haooz.chedule.data.campus.CampusPackSummary
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.campus.CampusRecordsSpec
import com.haooz.chedule.data.campus.CampusTimetableSpec
import com.haooz.chedule.data.platform.DisplayLang
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Close
import com.haooz.nexioui.icon.extended.Update
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.navigationback.NavigationBackHandlerFor
import com.haooz.nexioui.progressindicator.CircularProgressIndicator
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.scrolledge.scrollEdge
import com.haooz.nexioui.searchbar.InputField
import com.haooz.nexioui.searchbar.SearchBar
import com.haooz.nexioui.surface.Surface
import com.haooz.nexioui.textfield.TextField
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 校园登录方式页：版式与「教务导入」一致（折叠顶栏 + 右上角更新 + 搜索 + 分类标签 + 文本列表）。
 * 列表数据来自云端功能包目录，点开已下载的包进入详情；详情界面全部由包清单驱动。
 */
@Composable
internal fun CampusLoginScreen(viewModel: CourseViewModel, onBack: () -> Unit) {
    val repository = remember { CampusPackRepository.shared }
    val scope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current
    val lang = DisplayLang.tag
    var catalogue by remember { mutableStateOf(repository.cachedCatalogue()?.packs) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var installedIds by remember { mutableStateOf(repository.installedIds()) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val selectedPack = remember(selectedId, installedIds) {
        selectedId?.let { repository.installedPack(it) }
    }

    fun refresh() {
        if (refreshing) return
        refreshing = true
        error = null
        scope.launch {
            try {
                val next = withContext(ioDispatcher) { repository.refreshCatalogue() }
                catalogue = next.packs
            } catch (e: Exception) {
                error = CampusStr.packLoadFailed(e.message ?: e.toString())
                if (catalogue == null) catalogue = repository.cachedCatalogue()?.packs
            } finally {
                refreshing = false
            }
        }
    }

    fun download(summary: CampusPackSummary) {
        if (downloadingId != null) return
        downloadingId = summary.id
        error = null
        scope.launch {
            try {
                withContext(ioDispatcher) { repository.downloadPack(summary) }
                installedIds = repository.installedIds()
                selectedId = summary.id
            } catch (e: Exception) {
                error = CampusStr.packDownloadFailed(e.message ?: e.toString())
            } finally {
                downloadingId = null
            }
        }
    }

    LaunchedEffect(Unit) {
        refresh()
    }

    NavigationBackHandlerFor(
        enabled = selectedId != null,
        onBackCompleted = { selectedId = null },
        onBackCancelled = {},
    )

    val isTablet = isTabletWidth()
    val horizontalPadding = if (isTablet) 20.dp else 16.dp
    val isDetail = selectedPack != null
    val searchIsLightTheme = !NexioTheme.isDark

    DocumentPageScaffold(
        title = selectedPack?.name?.resolve(lang) ?: CampusStr.loginMethods(),
        onBack = { if (selectedId != null) selectedId = null else onBack() },
        recordKey = listOf(selectedId, installedIds, catalogue, error, refreshing, downloadingId, searchQuery, searchExpanded, selectedTab, lang),
        endAction = if (!isDetail) {
            { backdropAlpha, shadowAlpha, backdrop ->
                RefreshAction(
                    loading = refreshing,
                    backdrop = backdrop,
                    backdropAlpha = backdropAlpha,
                    shadowAlpha = shadowAlpha,
                    onClick = { refresh() },
                )
            }
        } else null,
        headerOverlay = if (!isDetail) {
            { backdrop, _ ->
                Column(Modifier.fillMaxWidth()) {
                    SearchBar(
                        modifier = Modifier.padding(
                            top = 8.dp,
                            bottom = 6.dp,
                            start = (horizontalPadding - 10.dp).coerceAtLeast(0.dp),
                            end = (horizontalPadding - 10.dp).coerceAtLeast(0.dp),
                        ),
                        inputField = {
                            InputField(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                onSearch = { searchExpanded = false },
                                expanded = searchExpanded,
                                onExpandedChange = { searchExpanded = it },
                                label = CampusStr.packSearch(),
                                backdrop = backdrop,
                                isLightTheme = { searchIsLightTheme },
                            )
                        },
                        expanded = searchExpanded,
                        onExpandedChange = { searchExpanded = it },
                        actionIcon = NexioIcons.Normal.Close,
                        onActionClick = {
                            searchExpanded = false
                            searchQuery = ""
                        },
                        backdrop = backdrop,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = horizontalPadding, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(CampusStr.tabSchoolExclusive(), CampusStr.tabGeneralTools()).forEachIndexed { index, tabName ->
                            val isSelected = selectedTab == index
                            Surface(
                                modifier = Modifier
                                    .clip(ContinuousRoundedRectangle(20.dp))
                                    .clickable {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                        selectedTab = index
                                    },
                                color = if (isSelected) NexioTheme.colorScheme.primary else NexioTheme.colorScheme.surfaceVariant,
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 16.dp).height(35.dp).clip(ContinuousCapsule()),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = tabName,
                                        fontSize = 14.sp,
                                        color = if (isSelected) NexioTheme.colorScheme.onPrimary else NexioTheme.colorScheme.onSurfaceVariantActions,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else null,
    ) { behavior, _ ->
        val pack = selectedPack
        if (pack != null) {
            CampusPackDetail(
                behavior = behavior,
                pack = pack,
                viewModel = viewModel,
                onUninstall = {
                    repository.uninstall(pack.id)
                    installedIds = repository.installedIds()
                    selectedId = null
                },
            )
        } else {
            val filtered = remember(catalogue, selectedTab, searchQuery, lang) {
                val query = searchQuery.trim()
                val category = if (selectedTab == 0) CampusPackCategory.SCHOOL else CampusPackCategory.TOOL
                catalogue.orEmpty().filter { item ->
                    val tabMatch = item.category == category
                    val searchMatch = query.isEmpty() ||
                        item.name.resolve(lang).contains(query, ignoreCase = true) ||
                        item.description.resolve(lang).contains(query, ignoreCase = true) ||
                        item.capabilities.any { it.title.resolve(lang).contains(query, ignoreCase = true) }
                    tabMatch && searchMatch
                }
            }
            PackList(
                behavior = behavior,
                horizontalPadding = horizontalPadding,
                refreshing = refreshing,
                error = error,
                packs = filtered,
                searching = searchQuery.isNotBlank(),
                installedIds = installedIds,
                downloadingId = downloadingId,
                onOpen = { selectedId = it },
                onDownload = { download(it) },
            )
        }
    }
}

@Composable
private fun RefreshAction(
    loading: Boolean,
    backdrop: GlassBackdrop,
    backdropAlpha: Float,
    shadowAlpha: Float,
    onClick: () -> Unit,
) {
    if (loading) {
        Box(
            modifier = Modifier.offset(x = (-6).dp, y = (-4).dp).size(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp))
        }
    } else {
        IconButton(
            onClick = onClick,
            backdrop = backdrop,
            icon = NexioIcons.Normal.Update,
            contentDescription = CommonStr.update(),
            iconSize = 28.dp,
            backdropAlpha = backdropAlpha,
            shadowAlpha = shadowAlpha,
        )
    }
}

@Composable
private fun PackList(
    behavior: SharedScrollBehavior,
    horizontalPadding: Dp,
    refreshing: Boolean,
    error: String?,
    packs: List<CampusPackSummary>,
    searching: Boolean,
    installedIds: Set<String>,
    downloadingId: String?,
    onOpen: (String) -> Unit,
    onDownload: (CampusPackSummary) -> Unit,
) {
    val colors = NexioTheme.colorScheme
    val lang = DisplayLang.tag
    val tablet = isTabletWidth()
    val haptic = LocalHapticFeedback.current
    val state = rememberLazyListState()
    Scaffold(topBar = {}) { padding ->
        if (refreshing && packs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text(
                        CampusStr.packDownloading(),
                        style = NexioTheme.textStyles.body2,
                        color = colors.onSurfaceVariantActions,
                    )
                }
            }
        } else {
            LazyColumn(
                state = state,
                modifier = Modifier.fillMaxSize().scrollEdge(state, behavior)
                    .collapsibleTopInset(behavior).nestedScroll(behavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = padding.calculateTopPadding() + CollapsibleTopAppBarDefaults.CollapsedHeight +
                        pageTopExtra(tablet, hasSmallTitle = false) + HEADER_EXTRA,
                    bottom = padding.calculateBottomPadding() + 60.dp,
                ),
            ) {
                if (error != null) {
                    item(key = "error") {
                        Text(error, Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = NexioTheme.textStyles.footnote1, color = colors.error)
                    }
                }
                if (packs.isEmpty()) {
                    item(key = "empty") {
                        LazyPageEmptyState(
                            CampusIcons.exams,
                            if (searching) CampusStr.packSearchEmpty() else CampusStr.packEmpty(),
                            if (searching) CommonStr.searchHint() else CampusStr.packEmptyHint(),
                        )
                    }
                } else {
                    items(count = packs.size, key = { "pack:${packs[it].id}" }) { index ->
                        val summary = packs[index]
                        val installed = summary.id in installedIds
                        val downloading = downloadingId == summary.id
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .clip(ContinuousRoundedRectangle(20.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                    if (installed) onOpen(summary.id) else onDownload(summary)
                                }
                                .padding(horizontal = 12.dp, vertical = 18.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = summary.name.resolve(lang),
                                    modifier = Modifier.weight(1f),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurface,
                                )
                                if (installed) {
                                    Text(CampusStr.packInstalled(), fontSize = 14.sp, color = colors.primary)
                                } else if (downloading) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp))
                                } else {
                                    Text(CampusStr.packDownload(), fontSize = 14.sp, color = colors.primary)
                                }
                            }
                            val description = summary.description.resolve(lang)
                            if (description.isNotBlank()) {
                                Text(
                                    text = description,
                                    fontSize = 13.sp,
                                    color = colors.onSurfaceVariantActions,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                            Text(
                                text = summary.capabilities.joinToString(" · ") { it.title.resolve(lang) },
                                fontSize = 12.sp,
                                color = colors.primary,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampusPackDetail(
    behavior: SharedScrollBehavior,
    pack: CampusPack,
    viewModel: CourseViewModel,
    onUninstall: () -> Unit,
) {
    val colors = NexioTheme.colorScheme
    val lang = DisplayLang.tag
    CampusList(behavior) {
        item(key = "pack-info") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val description = pack.description.resolve(lang)
                if (description.isNotBlank()) {
                    Text(description, style = NexioTheme.textStyles.body2, color = colors.onSurfaceVariantSummary)
                }
                Text(
                    CampusStr.packCapabilities() + ": " + pack.capabilities.joinToString(" · ") { it.title.resolve(lang) },
                    style = NexioTheme.textStyles.footnote1, color = colors.primary,
                )
                val meta = buildList {
                    add(CampusStr.packVersion(pack.version))
                    if (pack.maintainer.isNotBlank()) add(CampusStr.packMaintainer(pack.maintainer))
                }.joinToString(" · ")
                Text(meta, style = NexioTheme.textStyles.footnote1, color = colors.onSurfaceVariantSummary)
            }
        }
        item(key = "runner") {
            PackRunnerPanel(pack = pack, viewModel = viewModel)
        }
        item(key = "uninstall") {
            FlatTextButton(
                text = CampusStr.packUninstall(),
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth(),
                onClick = onUninstall,
            )
        }
    }
}

@Composable
private fun PackRunnerPanel(pack: CampusPack, viewModel: CourseViewModel) {
    val colors = NexioTheme.colorScheme
    val lang = DisplayLang.tag
    val courseRepository = remember { CourseRepository.getInstance() }
    val runtime = remember { CampusPackRuntime() }
    val scope = rememberCoroutineScope()
    var stored by remember(pack.id) { mutableStateOf(CampusPackStore.get(pack.id)) }
    val draft = remember(pack.id) {
        mutableStateMapOf<String, String>().apply {
            pack.fields.forEach { field ->
                put(field.key, if (field.kind == CampusFieldKind.SECRET) "" else stored[field.key] ?: field.defaultValue)
            }
        }
    }
    var runningCap by remember(pack.id) { mutableStateOf<String?>(null) }
    var message by remember(pack.id) { mutableStateOf<String?>(null) }
    var messageIsError by remember(pack.id) { mutableStateOf(false) }
    val results = remember(pack.id) { mutableStateMapOf<String, List<CampusRecord>>() }

    fun report(text: String?, isError: Boolean) {
        message = text
        messageIsError = isError
    }

    fun save(): Map<String, String>? = try {
        val resolved = CampusPackStore.resolve(pack, stored, draft.toMap())
        CampusPackStore.save(pack.id, resolved)
        stored = resolved
        pack.fields.filter { it.kind == CampusFieldKind.SECRET }.forEach { draft[it.key] = "" }
        report(CampusStr.packSaved(), false)
        resolved
    } catch (e: Exception) {
        report(e.message ?: e.toString(), true)
        null
    }

    fun runCapability(capId: String, block: suspend (creds: Map<String, String>) -> String?) {
        if (runningCap != null) return
        val creds = save() ?: return
        runningCap = capId
        report(null, false)
        scope.launch {
            try {
                val summary = block(creds)
                if (summary != null) report(summary, false)
            } catch (e: Exception) {
                report(e.message ?: e.toString(), true)
            } finally {
                runningCap = null
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(CampusStr.packAccount(), style = NexioTheme.textStyles.title2,
            fontWeight = FontWeight.SemiBold, color = colors.onSurface)
        pack.fields.forEach { field ->
            FieldInput(
                field = field,
                value = draft[field.key].orEmpty(),
                secretStored = field.kind == CampusFieldKind.SECRET && stored[field.key].orEmpty().isNotBlank(),
                lang = lang,
                enabled = runningCap == null,
                onChange = { draft[field.key] = it },
            )
        }
        FlatTextButton(
            text = CampusStr.packSave(),
            enabled = runningCap == null,
            colors = ButtonDefaults.textButtonColorsPrimary(),
            modifier = Modifier.fillMaxWidth(),
            onClick = { save() },
        )

        pack.capabilities.forEach { capability ->
            val runningThis = runningCap == capability.id
            FlatTextButton(
                text = if (runningThis) CampusStr.packWorking() else capability.action.resolve(lang),
                enabled = runningCap == null,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    when (capability) {
                        is CampusTimetableSpec -> runCapability(capability.id) { creds ->
                            val scheduleId = courseRepository.getCurrentScheduleId()
                            val existing = courseRepository.getCoursesForSchedule(scheduleId)
                            val (merged, result) = withContext(ioDispatcher) {
                                runtime.syncTimetable(pack, creds, existing)
                            }
                            courseRepository.saveCourses(merged)
                            viewModel.reloadCourses()
                            CampusStr.packSyncDone(result.courseCount)
                        }
                        is CampusRecordsSpec -> runCapability(capability.id) { creds ->
                            val records = withContext(ioDispatcher) {
                                runtime.loadRecords(pack, capability, creds)
                            }
                            if (capability.id == "exams") {
                                viewModel.replaceAgendaPrefix(
                                    CampusExamSync.prefixFor(pack.id),
                                    CampusExamSync.toAgendaItems(pack.id, records),
                                )
                            }
                            results[capability.id] = records
                            null
                        }
                    }
                },
            )
            if (capability is CampusRecordsSpec) {
                results[capability.id]?.let { list ->
                    if (list.isEmpty()) {
                        Text(CampusStr.packNoData(), style = NexioTheme.textStyles.footnote1,
                            color = colors.onSurfaceVariantSummary)
                    } else {
                        Text(CampusStr.packResultCount(list.size), style = NexioTheme.textStyles.footnote1,
                            color = colors.onSurfaceVariantSummary)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            list.take(MAX_RESULT_ROWS).forEach { record ->
                                Column {
                                    Text(record.title, style = NexioTheme.textStyles.body2, color = colors.onSurface)
                                    val detailLine = record.details.joinToString(" · ")
                                    if (detailLine.isNotBlank()) {
                                        Text(detailLine, style = NexioTheme.textStyles.footnote1,
                                            color = colors.onSurfaceVariantSummary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        message?.let { text ->
            Text(text, style = NexioTheme.textStyles.footnote1, color = if (messageIsError) colors.error else colors.primary)
        }
    }
}

@Composable
private fun FieldInput(
    field: CampusPackField,
    value: String,
    secretStored: Boolean,
    lang: String,
    enabled: Boolean,
    onChange: (String) -> Unit,
) {
    val baseLabel = field.label.resolve(lang)
    val label = if (secretStored) "$baseLabel · ${CampusStr.packKeepSecret()}" else baseLabel
    TextField(
        value = value,
        onValueChange = onChange,
        label = label,
        enabled = enabled,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

private const val MAX_RESULT_ROWS = 60
private val HEADER_EXTRA = 104.dp
