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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.backup.NoopScheduleFileController
import com.haooz.chedule.data.backup.ScheduleFileController
import com.haooz.chedule.data.campus.CampusFieldKind
import com.haooz.chedule.data.campus.CampusPack
import com.haooz.chedule.data.campus.CampusPackCategory
import com.haooz.chedule.data.campus.CampusPackRepository
import com.haooz.chedule.data.campus.CampusPackRuntime
import com.haooz.chedule.data.campus.CampusPackStore
import com.haooz.chedule.data.campus.CampusPackSummary
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.campus.CampusRecordsSpec
import com.haooz.chedule.data.campus.CampusSessionCache
import com.haooz.chedule.data.platform.DisplayLang
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.ui.navigation.AppRoute
import com.haooz.chedule.ui.web.clearWebLoginState
import com.haooz.chedule.ui.navigation.LocalAppRouter
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.SettingInputRow
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Close
import com.haooz.nexioui.progressindicator.CircularProgressIndicator
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.scrolledge.scrollEdge
import com.haooz.nexioui.searchbar.InputField
import com.haooz.nexioui.searchbar.SearchBar
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.surface.Surface
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.topbarmaterial.LocalTopBarMaterial
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * 校园登录方式页：版式与「教务导入」一致（折叠顶栏 + 右上角更新 + 搜索 + 分类标签 + 文本列表）。
 * 列表数据来自云端功能包目录，点开已下载的包进入详情；详情界面全部由包清单驱动。
 */
@Composable
internal fun CampusLoginScreen(
    onBack: () -> Unit,
    filePicker: ScheduleFileController = NoopScheduleFileController,
) {
    val repository = remember { CampusPackRepository.shared }
    val scope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current
    val lang = DisplayLang.tag
    var catalogue by remember { mutableStateOf(repository.cachedCatalogue()?.packs) }
    var refreshing by remember { mutableStateOf(false) }
    var installedIds by remember { mutableStateOf(repository.installedIds()) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var selectedId by remember { mutableStateOf(repository.selectedPackId()) }
    var searchQuery by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var packRevision by remember { mutableIntStateOf(0) }
    var pickingDebugPack by remember { mutableStateOf(false) }
    // 点开任意 records 能力（成绩/考试/学分或包自定义能力）时的通用记录页
    var viewingCapability by remember { mutableStateOf<Pair<String, CampusRecordsSpec>?>(null) }
    val selectedPack = remember(selectedId, installedIds, packRevision) {
        selectedId?.let { repository.installedPack(it) }
    }
    val viewing = viewingCapability?.takeIf { it.first == selectedPack?.id }?.second

    fun refresh() {
        if (refreshing) return
        refreshing = true
        scope.launch {
            try {
                val next = withContext(ioDispatcher) { repository.refreshCatalogue() }
                catalogue = next.packs
                showToast(CampusStr.packUpdateSuccess())
            } catch (e: Exception) {
                showToast(briefCampusError(CampusStr.packUpdateFailed, e))
                if (catalogue == null) catalogue = repository.cachedCatalogue()?.packs
            } finally {
                refreshing = false
            }
        }
    }

    fun download(summary: CampusPackSummary) {
        if (downloadingId != null) return
        downloadingId = summary.id
        scope.launch {
            try {
                withContext(ioDispatcher) { repository.downloadPack(summary) }
                installedIds = repository.installedIds()
                selectedId = summary.id
            } catch (e: Exception) {
                showToast(briefCampusError(CampusStr.packDownloadFailed, e))
            } finally {
                downloadingId = null
            }
        }
    }

    fun pickDebugPack() {
        if (pickingDebugPack) return
        pickingDebugPack = true
        filePicker.openTextFile(listOf("application/json", "text/plain", "*/*")) { text ->
            pickingDebugPack = false
            if (text == null) return@openTextFile
            scope.launch {
                try {
                    val pack = withContext(ioDispatcher) { repository.loadDebugPack(text) }
                    installedIds = repository.installedIds()
                    selectedId = pack.id
                    viewingCapability = null
                    packRevision++
                } catch (e: Exception) {
                    showToast(briefCampusError(CampusStr.packDebugFailed, e))
                }
            }
        }
    }

    fun checkUpdates() {
        if (refreshing) return
        refreshing = true
        scope.launch {
            try {
                if (selectedPack != null) {
                    withContext(ioDispatcher) { repository.updateInstalledPack(selectedPack) }
                    catalogue = repository.cachedCatalogue()?.packs ?: catalogue
                    installedIds = repository.installedIds()
                    packRevision++
                } else {
                    val next = withContext(ioDispatcher) { repository.refreshCatalogue() }
                    catalogue = next.packs
                }
                showToast(CampusStr.packUpdateSuccess())
            } catch (e: Exception) {
                showToast(briefCampusError(CampusStr.packUpdateFailed, e))
            } finally {
                refreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (repository.catalogueNeedsRefresh()) refresh()
    }

    LaunchedEffect(selectedId) {
        viewingCapability = null
        val id = selectedId
        if (id != null && !repository.isDebugPack(id) && repository.packCheckNeedsRefresh(id)) {
            checkUpdates()
        }
    }

    val isTablet = isTabletWidth()
    val horizontalPadding = if (isTablet) 20.dp else 16.dp
    val isDetail = selectedPack != null
    val searchIsLightTheme = !NexioTheme.isDark

    DocumentPageScaffold(
        title = viewing?.title?.resolve(lang)?.takeIf { it.isNotBlank() }
            ?: selectedPack?.name?.resolve(lang)
            ?: CampusStr.loginMethods(),
        onBack = {
            when {
                viewing != null -> viewingCapability = null
                selectedPack != null && repository.isDebugPack(selectedPack.id) -> {
                    repository.closeDebug()
                    selectedId = repository.selectedPackId()
                    installedIds = repository.installedIds()
                    packRevision++
                }
                selectedPack != null -> selectedId = null
                else -> onBack()
            }
        },
        recordKey = listOf(selectedId, installedIds, catalogue, refreshing, downloadingId, searchQuery, searchExpanded, selectedTab, lang, viewing?.id),
        endAction = if (viewing != null) null else { { backdropAlpha, shadowAlpha, backdrop ->
            RefreshAction(
                loading = refreshing,
                backdrop = backdrop,
                backdropAlpha = backdropAlpha,
                shadowAlpha = shadowAlpha,
                onClick = { if (isDetail) checkUpdates() else refresh() },
            )
        } },
        headerOverlay = if (!isDetail) {
            { backdrop, _ ->
                val glassDisabled = AppMaterialSettings.isNoneTier()
                val material = LocalTopBarMaterial.current
                val glassAlpha: () -> Float = if (glassDisabled) { { 0f } } else material?.alpha ?: { 0f }
                val searchBackdrop = if (glassDisabled) null else backdrop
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
                                backdrop = searchBackdrop,
                                backdropAlpha = glassAlpha(),
                                shadowAlpha = glassAlpha(),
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
                        backdrop = searchBackdrop,
                        backdropAlpha = glassAlpha(),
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
        if (selectedPack != null && viewing != null) {
            PackRecordsView(
                behavior = behavior,
                pack = selectedPack,
                spec = viewing,
                credentials = if (repository.isDebugPack(selectedPack.id)) repository.debugValues
                    else CampusPackStore.get(selectedPack.id),
            )
        } else if (selectedPack != null) {
            CampusPackDetail(
                behavior = behavior,
                pack = selectedPack,
                onRecords = { viewingCapability = selectedPack.id to it },
                onUninstall = {
                    val debug = repository.isDebugPack(selectedPack.id)
                    repository.uninstall(selectedPack.id)
                    if (!debug) scope.launch { CampusSessionCache.shared.clearPack(selectedPack.id) }
                    installedIds = repository.installedIds()
                    selectedId = null
                    viewingCapability = null
                },
            )
        } else {
            val filtered = remember(catalogue, selectedTab, searchQuery, lang) {
                val query = searchQuery.trim()
                val category = if (selectedTab == 0) CampusPackCategory.SCHOOL else CampusPackCategory.TOOL
                catalogue.orEmpty().filter { item ->
                    val tabMatch = item.category == category
                    val searchMatch = query.isEmpty() || item.id.contains(query, ignoreCase = true) ||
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
                packs = filtered,
                searching = searchQuery.isNotBlank(),
                installedIds = installedIds,
                downloadingId = downloadingId,
                // 浏览或下载其他学校不改变正在使用的学校。验证通过后才切换。
                onOpen = { selectedId = it },
                onDownload = { download(it) },
                onPickDebugPack = { pickDebugPack() },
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
    CampusRefreshAction(
        loading = loading,
        backdrop = backdrop,
        backdropAlpha = backdropAlpha,
        shadowAlpha = shadowAlpha,
        contentDescription = CommonStr.update(),
        onClick = onClick,
    )
}

@Composable
private fun PackList(
    behavior: SharedScrollBehavior,
    horizontalPadding: Dp,
    refreshing: Boolean,
    packs: List<CampusPackSummary>,
    searching: Boolean,
    installedIds: Set<String>,
    downloadingId: String?,
    onOpen: (String) -> Unit,
    onDownload: (CampusPackSummary) -> Unit,
    onPickDebugPack: () -> Unit,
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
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
                        Card(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                if (installed) onOpen(summary.id) else onDownload(summary)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            showIndication = true,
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
                                    Text(
                                        text = CampusStr.packDownloading(),
                                        fontSize = 14.sp,
                                        color = colors.primary,
                                    )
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
                            if (summary.capabilities.isNotEmpty()) {
                                Text(
                                    text = summary.capabilities.joinToString(" · ") { it.title.resolve(lang) },
                                    fontSize = 12.sp,
                                    color = colors.primary,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                            if (summary.maintainer.isNotBlank()) {
                                Text(
                                    text = CampusStr.packMaintainer(summary.maintainer),
                                    fontSize = 12.sp,
                                    color = colors.onSurfaceVariantActions,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
                item(key = "debug_pack") {
                    Card(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            onPickDebugPack()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        showIndication = true,
                    ) {
                        Text(
                            text = CampusStr.packDebug(),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                        )
                        Text(
                            text = CampusStr.packDebugHint(),
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariantActions,
                            modifier = Modifier.padding(top = 4.dp),
                        )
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
    onRecords: (CampusRecordsSpec) -> Unit,
    onUninstall: () -> Unit,
) {
    val colors = NexioTheme.colorScheme
    val dark = NexioTheme.isDark
    val lang = DisplayLang.tag
    val router = LocalAppRouter.current
    val repository = CampusPackRepository.shared
    val debug = repository.isDebugPack(pack.id)
    val form = rememberCampusLoginForm(pack, debug) {
        if (debug) repository.debugValues else CampusPackStore.get(pack.id)
    }
    Box(modifier = Modifier.fillMaxSize()) {
    CampusList(behavior) {
        item(key = "info") {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                val description = pack.description.resolve(lang)
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariantActions,
                    )
                }
                if (pack.capabilities.isNotEmpty()) {
                    Text(
                        text = pack.capabilities.joinToString(" · ") { it.title.resolve(lang) },
                        fontSize = 12.sp,
                        color = colors.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (pack.maintainer.isNotBlank() || pack.version.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (pack.maintainer.isNotBlank()) {
                            Text(
                                text = CampusStr.packMaintainer(pack.maintainer),
                                fontSize = 12.sp,
                                color = colors.primary,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        if (pack.version.isNotBlank()) {
                            Text(
                                text = CampusStr.packVersion(pack.version),
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariantActions,
                            )
                        }
                    }
                }
                if (CampusPackRepository.shared.isDebugPack(pack.id)) {
                    Text(
                        text = CampusStr.packDebugActive(),
                        fontSize = 12.sp,
                        color = colors.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        item(key = "runner") {
            // 换表单时同步重建原生输入框，避免 Android 的监听器继续写旧草稿。
            key(form) {
                PackRunnerPanel(pack, form, debug) { request ->
                    CampusCookieCaptureSession.request = request
                    router.navigate(AppRoute.CampusCookieCapture)
                }
            }
        }
        pack.recordsCapabilities().filter { it.id !in setOf("grades", "exams", "credits") }.forEach { spec ->
            item(key = "records:" + spec.id) {
                Card(
                    onClick = { onRecords(spec) },
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(16.dp),
                ) { Text(spec.title.resolve(lang), style = NexioTheme.textStyles.body2) }
            }
        }
        item(key = "uninstall") {
            FlatTextButton(
                text = CampusStr.packUninstall(),
                textColor = colors.error,
                colors = ButtonDefaults.textButtonColors(
                    color = if (dark) Color.White else Color.Black,
                    alpha = if (dark) 0.1f else 0.06f,
                    textColor = colors.error,
                ),
                modifier = Modifier.fillMaxWidth(),
                onClick = onUninstall,
            )
        }
    }
    }
}

internal class CampusLoginForm(pack: CampusPack, initial: Map<String, String>) {
    var stored by mutableStateOf(initial)
        private set
    val draft = mutableStateMapOf<String, String>()

    init {
        reset(pack, initial)
    }

    fun reset(pack: CampusPack, values: Map<String, String>) {
        stored = values
        draft.clear()
        for (field in pack.fields) {
            draft[field.key] = if (field.kind == CampusFieldKind.SECRET) "" else values[field.key] ?: field.defaultValue
        }
    }

    fun resolve(pack: CampusPack) = CampusPackStore.resolve(pack, stored, draft.toMap())
}

// 同版重新解析会产生新的表达式实例。草稿跟随学校和字段，在列表项离屏时也由详情页保留。
@Composable
internal fun rememberCampusLoginForm(
    pack: CampusPack,
    debug: Boolean,
    readStored: () -> Map<String, String>,
): CampusLoginForm = remember(pack.id, pack.version, pack.fields, if (debug) pack else null) {
    CampusLoginForm(pack, readStored())
}

@Composable
private fun PackRunnerPanel(
    pack: CampusPack,
    form: CampusLoginForm,
    debug: Boolean,
    onRequestCookieCapture: (CampusCookieCaptureRequest) -> Unit,
) {
    // 字段完全由功能包声明驱动，应用侧不裁剪任何学校/字段
    val colors = NexioTheme.colorScheme
    val lang = DisplayLang.tag
    val repository = CampusPackRepository.shared
    val runtime = remember(form) {
        if (debug) CampusPackRuntime(sessionCache = repository.debugSessions) else CampusPackRuntime()
    }
    val scope = rememberCoroutineScope()
    val draft = form.draft
    var testState by remember { mutableStateOf<PackTestState>(PackTestState.Idle) }

    fun runTest() {
        if (testState == PackTestState.Running) return
        val creds = try {
            form.resolve(pack)
        } catch (e: Exception) {
            testState = PackTestState.Failed(safeCampusReason(e))
            return
        }
        testState = PackTestState.Running
        scope.launch {
            testState = try {
                withContext(ioDispatcher) { runtime.testLogin(pack, creds) }
                if (debug) repository.saveDebug(pack, creds)
                else {
                    check(!repository.isDebugPack(pack.id) && repository.installedPack(pack.id)?.version == pack.version &&
                        CampusPackStore.get(pack.id) == form.stored) { CampusStr.sourceChanged() }
                    CampusPackStore.save(pack.id, creds)
                    repository.selectPack(pack.id)
                }
                form.reset(pack, creds)
                PackTestState.Ok
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PackTestState.Failed(safeCampusReason(e, creds.values))
            }
        }
    }

    val busy = testState == PackTestState.Running
    val captureResult = CampusCookieCaptureSession.result
    LaunchedEffect(captureResult) {
        captureResult?.let { [fieldKey, value] ->
            CampusCookieCaptureSession.clearResult()
            if (fieldKey in draft) {
                draft[fieldKey] = value
                if (!busy) testState = PackTestState.Idle
                showToast(CampusStr.packCookieDone())
            }
        }
    }
    val entryUrlField = pack.fields.firstOrNull { it.key.equals("baseUrl", ignoreCase = true) }
        ?: pack.fields.firstOrNull { it.kind == CampusFieldKind.URL }
    fun entryUrl(): String {
        val raw = draft["baseUrl"]?.takeIf { it.isNotBlank() }
            ?: entryUrlField?.let { field ->
                draft[field.key]?.takeIf { it.isNotBlank() } ?: field.defaultValue
            }.orEmpty()
        return normalizeEntryUrl(raw)
    }
    fun isCookieField(field: com.haooz.chedule.data.campus.CampusPackField): Boolean {
        val label = field.label.resolve(lang)
        return field.key.contains("cookie", ignoreCase = true) || label.contains("cookie", ignoreCase = true)
    }

    val defaultGroup = CampusStr.packAccount()
    val groups = pack.fields.groupBy { field ->
        field.group?.resolve(lang)?.trim()?.takeIf { it.isNotEmpty() } ?: defaultGroup
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        groups.entries.forEachIndexed { groupIndex, [title, fields] ->
            if (groupIndex > 0) Spacer(Modifier.height(12.dp))
            SmallTitle(text = title)
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    fields.forEach { field ->
                        val secret = field.kind == CampusFieldKind.SECRET
                        val cookieField = isCookieField(field)
                        SettingInputRow(
                            label = field.label.resolve(lang),
                            value = draft[field.key].orEmpty(),
                            onValueChange = {
                                draft[field.key] = it
                                if (testState != PackTestState.Running) testState = PackTestState.Idle
                            },
                            hint = if (secret && !form.stored[field.key].isNullOrEmpty()) CampusStr.packKeepSecret() else "",
                            enabled = !busy,
                            masked = secret,
                            keyboardType = when (field.kind) {
                                CampusFieldKind.URL -> KeyboardType.Uri
                                CampusFieldKind.SECRET -> KeyboardType.Password
                                else -> KeyboardType.Text
                            },
                            action = if (cookieField) {
                                {
                                    FlatTextButton(
                                        text = CampusStr.packCookieFetch(),
                                        enabled = !busy,
                                        onClick = {
                                            val url = entryUrl()
                                            if (url.isBlank()) {
                                                showToast(CampusStr.packCookieNoUrl())
                                            } else {
                                                onRequestCookieCapture(
                                                    CampusCookieCaptureRequest(
                                                        fieldKey = field.key,
                                                        fieldLabel = field.label.resolve(lang).ifBlank { CampusStr.packCookieCaptureTitle() },
                                                        entryUrl = url,
                                                        cookieUrl = url,
                                                    )
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.textButtonColors(
                                            color = colors.primary,
                                            alpha = 0.14f,
                                            textColor = colors.primary,
                                            disabledColor = colors.onSurface.copy(alpha = 0.06f),
                                            disabledTextColor = colors.onSurface.copy(alpha = 0.38f),
                                        ),
                                        cornerRadius = 100.dp,
                                        minWidth = 0.dp,
                                        minHeight = 30.dp,
                                        insideMargin = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        textStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp, horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val status = testState
                Text(
                    text = when (status) {
                        PackTestState.Idle -> when {
                            debug -> CampusStr.packTestIdle()
                            repository.selectedPackId() == pack.id && form.stored.isNotEmpty() -> CampusStr.packActive()
                            else -> CampusStr.packActivateHint()
                        }
                        PackTestState.Running -> CampusStr.packTesting()
                        PackTestState.Ok -> if (debug) CampusStr.packTestOk() else CampusStr.packActive()
                        is PackTestState.Failed -> CampusStr.packTestFailed(status.message)
                    },
                    fontSize = 17.sp,
                    color = when (status) {
                        PackTestState.Ok -> colors.primary
                        is PackTestState.Failed -> colors.error
                        else -> colors.onSurfaceVariantSummary
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                )
                FlatTextButton(
                    text = if (debug) CampusStr.packTest() else CampusStr.packActivate(),
                    enabled = !busy,
                    onClick = { runTest() },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    cornerRadius = 100.dp,
                    minWidth = 72.dp,
                    minHeight = 36.dp,
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            FlatTextButton(
                text = CampusStr.packResetData(),
                enabled = !busy,
                onClick = {
                    if (debug) repository.saveDebug(pack, emptyMap()) else CampusPackStore.clear(pack.id)
                    form.reset(pack, emptyMap())
                    testState = PackTestState.Idle
                    scope.launch { (if (debug) repository.debugSessions else CampusSessionCache.shared).clearPack(pack.id) }
                    if (!debug) clearWebLoginState()
                    showToast(CampusStr.packResetDone())
                },
                colors = ButtonDefaults.textButtonColors(
                    color = colors.primary,
                    alpha = 0.14f,
                    textColor = colors.primary,
                    disabledColor = colors.onSurface.copy(alpha = 0.06f),
                    disabledTextColor = colors.onSurface.copy(alpha = 0.38f),
                ),
                cornerRadius = 100.dp,
                minWidth = 0.dp,
                minHeight = 32.dp,
                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                textStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            )
        }
    }
}

/** 通用记录查看页：任何 records 能力（成绩、考试、学分或包自定义能力）都走同一套渲染。 */
@Composable
private fun PackRecordsView(
    behavior: SharedScrollBehavior,
    pack: CampusPack,
    spec: CampusRecordsSpec,
    credentials: Map<String, String>,
) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val lang = DisplayLang.tag
    val repository = CampusPackRepository.shared
    val debug = repository.isDebugPack(pack.id)
    val runtime = remember(pack, debug) {
        if (debug) CampusPackRuntime(sessionCache = repository.debugSessions) else CampusPackRuntime()
    }
    var records by remember(pack.id, spec.id) { mutableStateOf<List<CampusRecord>>(emptyList()) }
    var loading by remember(pack.id, spec.id) { mutableStateOf(true) }
    var error by remember(pack.id, spec.id) { mutableStateOf<String?>(null) }
    var reload by remember(pack.id, spec.id) { mutableIntStateOf(0) }

    LaunchedEffect(pack.id, spec.id, reload) {
        loading = true
        error = null
        try {
            records = withContext(ioDispatcher) { runtime.loadRecords(pack, spec, credentials) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = briefCampusError(CampusStr.refreshFailed, e)
        } finally {
            loading = false
        }
    }

    CampusList(behavior) {
        item(key = "records-header") {
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp), showIndication = false) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (loading) CampusStr.packWorking() else CampusStr.packResultCount(records.size),
                        style = styles.body2,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.weight(1f),
                    )
                    FlatTextButton(
                        text = CampusStr.recordsRefresh(),
                        enabled = !loading,
                        onClick = { reload++ },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        cornerRadius = 100.dp,
                        minWidth = 72.dp,
                        minHeight = 36.dp,
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    )
                }
            }
        }
        error?.let { message ->
            item(key = "records-error") {
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp), showIndication = false) {
                    Text(message, style = styles.body2, color = colors.error)
                }
            }
        }
        if (!loading && error == null && records.isEmpty()) {
            item(key = "records-empty") {
                LazyPageEmptyState(CampusIcons.grades, CampusStr.packNoData(), spec.title.resolve(lang))
            }
        }
        itemsIndexed(records, key = { index, _ -> "record:$index" }) { _, record ->
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp), showIndication = false) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = record.title,
                        style = styles.title4,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    if (record.details.isNotEmpty()) {
                        Text(
                            text = record.details.joinToString(" · "),
                            style = styles.body2,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }
    }
}

private sealed interface PackTestState {
    data object Idle : PackTestState
    data object Running : PackTestState
    data object Ok : PackTestState
    data class Failed(val message: String) : PackTestState
}

private val HEADER_EXTRA = 104.dp
