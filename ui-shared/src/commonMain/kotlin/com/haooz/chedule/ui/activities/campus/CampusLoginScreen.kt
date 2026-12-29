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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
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
import com.haooz.chedule.data.campus.CampusRecordsSpec
import com.haooz.chedule.data.campus.ExtensionAuthProfile
import com.haooz.chedule.data.platform.DisplayLang
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.SettingInputRow
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.navigation.AppRoute
import com.haooz.chedule.ui.navigation.LocalAppRouter
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.web.clearWebLoginState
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
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
                    if (repository.activeDebug?.pack === selectedPack) {
                        onBack()
                    } else {
                        repository.closeDebug()
                        selectedId = null
                        installedIds = repository.installedIds()
                        packRevision++
                    }
                }
                selectedPack != null -> selectedId = null
                else -> onBack()
            }
        },
        recordKey = listOf(selectedId, installedIds, catalogue, refreshing, downloadingId, searchQuery, searchExpanded, selectedTab, lang, viewing?.id),
        endAction = if (viewing != null || selectedPack?.let { repository.isDebugPack(it.id) } == true) null else { { backdropAlpha, shadowAlpha, backdrop ->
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
                    repository.uninstall(selectedPack.id)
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
    val extension = remember(pack, debug) { if (debug) null else repository.extension(pack) }
    val extraExpected = remember(pack, debug) {
        !debug && repository.cachedCatalogue()?.packs?.any { it.id == pack.id && it.extensionDeclared } == true
    }
    // 只有声明了额外填写项的拓展才需要展示配置；没有字段的拓展直接从首页入口使用。
    val extensionProfiles = remember(extension) {
        extension?.profiles.orEmpty().values.filter { it.needsSetup }
    }
    // 表单留在详情页组合中，列表滚动离屏时不丢草稿；切换账号时整组重建。
    val extraForms = rememberExtensionForms(extensionProfiles, form.stored)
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
                        text = CampusStr.packDebugHint(),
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
        if (extensionProfiles.isNotEmpty()) {
            item(key = "extension-divider") {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp),
                    color = colors.onSurface.copy(alpha = 0.12f),
                )
            }
            for (profile in extensionProfiles) {
                item(key = profile.storageId) {
                    ExtensionProfilePanel(profile, extraForms[profile.id])
                }
            }
        } else if (extension == null && extraExpected) {
            item(key = "extension-error") { Text(CampusStr.extraFailure(), color = colors.error) }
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
                text = if (debug) CampusStr.packDebugExit() else CampusStr.packUninstall(),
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
            draft[field.key] = when {
                field.kind == CampusFieldKind.SECRET -> ""
                field.key == "baseUrl" && pack.webLogin != null -> field.defaultValue
                else -> values[field.key] ?: field.defaultValue
            }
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
internal fun rememberExtensionForms(
    profiles: Collection<ExtensionAuthProfile>, standardValues: Map<String, String>,
): Map<String, CampusLoginForm> {
    // 使用与展示顺序无关的标识，重排服务不应丢失正在编辑的值。
    val editable = profiles.filter { it.needsSetup }
    if (editable.isEmpty()) return emptyMap()
    val identity = editable.associate { it.storageId to (it.version to it.pack.fields) }
    val source = CampusPackStore.sourceKey(editable.first().standard.id)
    return remember(identity, source, standardValues) {
        editable.associate { it.id to CampusLoginForm(it.pack, it.saved().orEmpty()) }
    }
}

@Composable
internal fun ExtensionProfilePanel(profile: ExtensionAuthProfile, form: CampusLoginForm?) {
    val router = LocalAppRouter.current
    val lang = DisplayLang.tag
    val names = profile.pack.recordsCapabilities().joinToString(" · ") { it.title.resolve(lang) }
    val title = CampusStr.extraOptionalAccount(
        profile.label?.resolve(lang)?.trim()?.takeIf { it.isNotEmpty() } ?: names,
    )
    if (form != null) key(form) {
        PackRunnerPanel(profile.pack, form, false, profile, title) { request ->
            CampusCookieCaptureSession.request = request
            router.navigate(AppRoute.CampusCookieCapture)
        }
    }
}

@Composable
private fun PackRunnerPanel(
    pack: CampusPack,
    form: CampusLoginForm,
    debug: Boolean,
    extension: ExtensionAuthProfile? = null,
    title: String? = null,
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
            if (extension != null) {
                check(repository.selectedPackId() == extension.standard.id &&
                    CampusPackStore.isConfigured(extension.standard)) { CampusStr.updateNoSourceHint() }
            }
            form.resolve(pack)
        } catch (e: Exception) {
            testState = PackTestState.Failed(safeCampusReason(e))
            return
        }
        val source = CampusPackStore.activeSource()
        val effective = extension?.credentials(creds) ?: creds
        testState = PackTestState.Running
        scope.launch {
            testState = try {
                val verified = withContext(ioDispatcher) { runtime.testLogin(pack, effective) }
                val saved = if (extension == null) verified else creds
                if (debug) repository.saveDebug(pack, saved)
                else if (extension != null) {
                    check(source == CampusPackStore.activeSource() &&
                        repository.extension(extension.standard)?.version == extension.version) { CampusStr.sourceChanged() }
                    extension.save(creds)
                } else {
                    check(!repository.isDebugPack(pack.id) && repository.installedPack(pack.id)?.version == pack.version &&
                        CampusPackStore.get(pack.id) == form.stored) { CampusStr.sourceChanged() }
                    CampusPackStore.save(pack.id, saved)
                    repository.selectPack(pack.id)
                }
                form.reset(pack, saved)
                PackTestState.Ok
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PackTestState.Failed(safeCampusReason(e, effective.values))
            }
        }
    }

    val busy = testState == PackTestState.Running
    val captureOwner = extension?.let {
        "${it.storageId}:${it.version}:${CampusPackStore.sourceKey(it.standard.id)}"
    } ?: if (debug) "local.${pack.id}" else pack.id
    val captureResult = CampusCookieCaptureSession.result?.takeIf { it.first == captureOwner }
    LaunchedEffect(captureResult) {
        captureResult?.second?.let { [fieldKey, value] ->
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

    val defaultGroup = title ?: CampusStr.packAccount()
    val portal = pack.webLogin.takeIf { extension == null }
    val groups = pack.fields.filterNot { portal != null && it.key == "baseUrl" }.groupBy { field ->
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
                        val webLogin = portal.takeIf { field.key == "cookie" }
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
                                        text = if (webLogin == null) CampusStr.packCookieFetch() else CampusStr.portalSignIn(),
                                        enabled = !busy,
                                        onClick = {
                                            val url = webLogin?.target ?: entryUrl()
                                            if (url.isBlank()) {
                                                showToast(CampusStr.packCookieNoUrl())
                                            } else {
                                                onRequestCookieCapture(
                                                    CampusCookieCaptureRequest(
                                                        owner = captureOwner,
                                                        fieldKey = field.key,
                                                        fieldLabel = field.label.resolve(lang).ifBlank { CampusStr.packCookieCaptureTitle() },
                                                        entryUrl = webLogin?.entry ?: url,
                                                        cookieUrl = url,
                                                        webLogin = webLogin,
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
                            debug -> if (repository.activeDebug?.pack === pack) CampusStr.packDebugActive() else CampusStr.packTestIdle()
                            extension != null -> if (extension.saved() != null) CampusStr.extraReady() else CampusStr.extraOptional()
                            repository.selectedPackId() == pack.id && form.stored.isNotEmpty() -> CampusStr.packActive()
                            else -> CampusStr.packActivateHint()
                        }
                        PackTestState.Running -> CampusStr.packTesting()
                        PackTestState.Ok -> when {
                            debug -> CampusStr.packDebugActive()
                            extension != null -> CampusStr.extraReady()
                            else -> CampusStr.packActive()
                        }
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
                    text = if (extension != null) CampusStr.extraVerify() else CampusStr.packActivate(),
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
                text = if (extension != null) CampusStr.extraReset() else CampusStr.packResetData(),
                enabled = !busy,
                onClick = {
                    if (debug) {
                        repository.resetDebug(pack)
                    } else if (extension != null) extension.reset()
                    else CampusPackStore.clear(pack.id)
                    form.reset(pack, emptyMap())
                    testState = PackTestState.Idle
                    if (!debug && extension == null) clearWebLoginState()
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

private sealed interface PackTestState {
    data object Idle : PackTestState
    data object Running : PackTestState
    data object Ok : PackTestState
    data class Failed(val message: String) : PackTestState
}

private val HEADER_EXTRA = 104.dp
