package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.campus.CampusExtension
import com.haooz.chedule.data.campus.CampusPackRepository
import com.haooz.chedule.data.campus.CampusPackRuntime
import com.haooz.chedule.data.campus.CampusQueryParam
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.campus.CampusRecordsSpec
import com.haooz.chedule.data.campus.ExtensionAction
import com.haooz.chedule.data.campus.ExtensionAuthProfile
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.util.suspendRunCatching
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.progressindicator.CircularProgressIndicator
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import kotlinx.coroutines.withContext

private enum class UtilityKind { Water, Electricity, Combined }

private data class UtilityMetric(
    val kind: UtilityKind,
    val label: String,
    val balanceText: String,
    val balanceValue: Double?,
    val unit: String,
    val usage: String,
)

private data class UtilityAccount(
    val title: String,
    val updatedAt: String,
    val metrics: List<UtilityMetric>,
)

private class UtilityActionState(
    val action: ExtensionAction,
    val spec: CampusRecordsSpec,
    val profile: ExtensionAuthProfile,
    val form: CampusQueryForm,
    val filters: QueryFilters,
) {
    var submitted by mutableStateOf<Map<String, String>?>(null)
    var reload by mutableIntStateOf(0)
    var records by mutableStateOf(emptyList<CampusRecord>())
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    fun submit() {
        submitted = form.submission()
        records = emptyList()
        error = null
        reload++
    }
}

/** 水电管理页：一个账户卡集中展示水费、电费余额，支持共用一个账户或分开两个账户。 */
@Composable
internal fun UtilitiesScreen(
    extension: CampusExtension,
    actions: List<ExtensionAction>,
    onBack: () -> Unit,
) {
    val recordsActions = remember(extension, actions) { actions.filter { it.auth != null } }
    val profiles = remember(extension, recordsActions) {
        recordsActions.mapNotNull { extension.profileFor(it.id) }.distinctBy { it.id }
    }
    val setupForms = mutableMapOf<String, CampusLoginForm>()
    val profileValues = mutableMapOf<String, Map<String, String>?>()
    for (profile in profiles) {
        if (profile.needsSetup) {
            key(profile.id, profile.version) {
                val form = rememberCampusLoginForm(profile.pack, false) { profile.saved().orEmpty() }
                setupForms[profile.id] = form
                profileValues[profile.id] = remember(form.stored) { profile.saved() }
            }
        } else {
            profileValues[profile.id] = emptyMap()
        }
    }

    val repository = CampusPackRepository.shared
    val states = mutableListOf<UtilityActionState>()
    for (action in recordsActions) {
        val profile = extension.profileFor(action.id) ?: continue
        val spec = profile.pack.recordsCapabilities().find { it.id == action.id } ?: continue
        val saved = profileValues[profile.id]
        if (profile.needsSetup && saved == null) continue
        val credentials = remember(profile.id, saved) { profile.credentials(saved.orEmpty()) }
        key(action.id, profile.id) {
            states += rememberUtilityActionState(action, spec, profile, credentials, repository)
        }
    }

    val title = CampusStr.utilities()
    DocumentPageScaffold(title = title, onBack = onBack) { behavior, backdrop ->
        val accounts = buildUtilityAccounts(states)
        val anySubmitted = states.any { it.submitted != null }
        val anyLoading = states.any { it.submitted != null && it.loading }
        val errors = states.filter { it.submitted != null && it.error != null }
        CampusList(behavior) {
            for (profile in profiles) {
                if (profile.needsSetup && profileValues[profile.id] == null) {
                    val form = setupForms[profile.id] ?: continue
                    item(key = "utility-setup:${profile.id}") { ExtensionProfilePanel(profile, form) }
                }
            }
            for (state in states) {
                if (state.spec.parameters.isNotEmpty()) {
                    if (recordsActions.size > 1) {
                        item(key = "utility-title:${state.action.id}") {
                            SmallTitle(text = state.action.title.resolve())
                        }
                    }
                    state.filters.fields(
                        list = this,
                        enabled = !state.loading,
                        backdrop = backdrop,
                        keyPrefix = "utility:${state.action.id}:",
                    ) { state.submit() }
                }
            }
            if (anyLoading) item(key = "utility-loading") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }
            }
            errors.forEach { state ->
                item(key = "utility-error:${state.action.id}") {
                    val message = state.error.orEmpty()
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp), showIndication = false) {
                        Text(message, style = NexioTheme.textStyles.body2, color = NexioTheme.colorScheme.error)
                    }
                }
            }
            if (anySubmitted && !anyLoading && errors.isEmpty() && accounts.isEmpty()) {
                item(key = "utility-empty") {
                    LazyPageEmptyState(CampusIcons.power, CampusStr.packNoData(), title)
                }
            }
            accounts.forEachIndexed { index, account ->
                item(key = "utility-account:$index") { UtilityAccountCard(account) }
            }
        }
        for (state in states) state.filters.Dialogs(backdrop)
    }
}

@Composable
private fun rememberUtilityActionState(
    action: ExtensionAction,
    spec: CampusRecordsSpec,
    profile: ExtensionAuthProfile,
    credentials: Map<String, String>,
    repository: CampusPackRepository,
): UtilityActionState {
    val debug = repository.isDebugPack(profile.standard.id)
    val runtime = remember(profile.id, profile.version, debug) {
        if (debug) CampusPackRuntime(sessionCache = repository.debugSessions) else CampusPackRuntime()
    }
    val today = remember { todayLocalDate() }
    val form = remember(spec, profile.id) { CampusQueryForm(spec.parameters, today) }
    val filters = remember(form) { QueryFilters(form) }
    val state = remember(spec, profile.id, credentials) {
        UtilityActionState(action, spec, profile, form, filters).apply {
            // 水电管理每次打开都按当前默认筛选条件自动查询。
            submitted = form.submission()
            loading = true
        }
    }
    filters.Load(runtime, profile.pack, spec, credentials)
    LaunchedEffect(state.reload, credentials) {
        val values = state.submitted ?: return@LaunchedEffect
        state.loading = true
        state.error = null
        state.records = suspendRunCatching {
            withContext(ioDispatcher) {
                runtime.loadRecords(profile.pack, spec, credentials, values)
            }
        }.onFailure {
            state.error = briefCampusError(CampusStr.refreshFailed, it)
        }.getOrDefault(emptyList())
        state.loading = false
    }
    return state
}

private fun buildUtilityAccounts(states: List<UtilityActionState>): List<UtilityAccount> {
    val accounts = mutableListOf<UtilityAccount>()
    for (state in states) {
        if (state.submitted == null || state.records.isEmpty()) continue
        val metrics = mutableListOf<UtilityMetric>()
        var title = ""
        var updatedAt = ""
        for (record in state.records) {
            if (title.isBlank()) title = record.title.trim()
            val item = utilityField(record, "item", listOf("项目", "类型", "名称", "Item"))
            val kind = utilityKindOf(state.action.id, item)
            val balanceRaw = utilityField(record, "balance", listOf("余额", "Balance"))
            val unit = utilityField(record, "unit", listOf("单位", "Unit"))
                .ifBlank { utilityUnitFromDetails(record) }
                .ifBlank { CampusStr.utilityYuan() }
            val balanceText = balanceRaw.removeSuffix(unit).trim()
            val label = item.replace("余额", "").trim().takeIf { it.isNotBlank() } ?: utilityDefaultLabel(kind)
            val usage = utilityField(record, "usage", listOf("本月用量", "用量", "用电量", "用水量", "Usage"))
            metrics += UtilityMetric(
                kind = kind,
                label = label,
                balanceText = balanceText,
                balanceValue = parseUtilityNumber(balanceRaw),
                unit = unit,
                usage = usage,
            )
            val updated = utilityField(record, "updatedAt", listOf("更新时间", "更新于", "Updated"))
            if (updated.isNotBlank() && (updatedAt.isBlank() || updated > updatedAt)) updatedAt = updated
        }
        accounts += UtilityAccount(
            title = title.ifBlank { state.action.title.resolve() },
            updatedAt = updatedAt,
            metrics = metrics,
        )
    }
    return accounts
}

private fun utilityField(record: CampusRecord, key: String, hints: List<String>): String {
    record.fields[key]?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    for (detail in record.details) {
        val label = detail.substringBefore(' ', "")
        if (label.isBlank() || hints.none { label.contains(it, ignoreCase = true) }) continue
        val value = detail.substringAfter(' ', "").trim()
        if (value.isNotEmpty()) return value
    }
    return ""
}

private fun utilityUnitFromDetails(record: CampusRecord): String {
    for (detail in record.details) {
        val label = detail.substringBefore(' ', "")
        if (!label.contains("余额") && !label.contains("Balance", ignoreCase = true)) continue
        val match = Regex("""[（(]([^）)]+)[）)]""").find(label) ?: continue
        val unit = match.groupValues[1].trim()
        if (unit.isNotEmpty()) return unit
    }
    return ""
}

private fun parseUtilityNumber(raw: String): Double? =
    Regex("""-?\d+(?:\.\d+)?""").find(raw.replace(",", ""))?.value?.toDoubleOrNull()

private fun utilityKindOf(actionId: String, item: String): UtilityKind = when {
    actionId == "water" -> UtilityKind.Water
    actionId == "electricity" -> UtilityKind.Electricity
    item.contains("水") && item.contains("电") -> UtilityKind.Combined
    item.contains("水") -> UtilityKind.Water
    item.contains("电") -> UtilityKind.Electricity
    else -> UtilityKind.Combined
}

private fun utilityDefaultLabel(kind: UtilityKind): String = when (kind) {
    UtilityKind.Water -> CampusStr.utilityWater()
    UtilityKind.Electricity -> CampusStr.utilityElectricity()
    UtilityKind.Combined -> CampusStr.utilityCombined()
}

private fun utilityAccent(kind: UtilityKind, primary: Color): Color = when (kind) {
    UtilityKind.Water -> Color(0xFF3B9EFF)
    UtilityKind.Electricity -> Color(0xFFFFA726)
    UtilityKind.Combined -> primary
}

@Composable
private fun UtilityAccountCard(account: UtilityAccount) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        showIndication = false,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    account.title,
                    style = styles.title4,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (account.updatedAt.isNotBlank()) {
                    Text(
                        CampusStr.utilityUpdatedAt(account.updatedAt),
                        style = styles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
            if (account.metrics.size == 1) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    UtilityBalanceGauge(account.metrics[0], 148.dp)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    account.metrics.forEach { metric ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UtilityBalanceGauge(metric, 118.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UtilityBalanceGauge(metric: UtilityMetric, gaugeSize: Dp) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val large = gaugeSize >= 130.dp
    val noBalance = metric.balanceValue == null && metric.balanceText.isBlank()
    val isOverdue = metric.balanceValue != null && metric.balanceValue < 0.0
    val accent = utilityAccent(metric.kind, colors.primary)
    val strokeWidth = if (large) 12.dp else 10.dp
    val numberSize = when {
        noBalance -> 13.sp
        large -> 28.sp
        else -> 22.sp
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (large) 10.dp else 8.dp),
    ) {
        Box(modifier = Modifier.size(gaugeSize), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = strokeWidth.toPx()
                val radius = (size.minDimension - stroke) / 2f
                drawCircle(color = accent.copy(alpha = 0.08f), radius = radius)
                drawCircle(
                    color = accent.copy(alpha = 0.9f),
                    radius = radius,
                    style = Stroke(width = stroke),
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = if (large) 22.dp else 14.dp),
            ) {
                Text(
                    text = if (noBalance) CampusStr.utilityNoBalance() else metric.balanceText,
                    fontSize = numberSize,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        noBalance -> colors.onSurfaceVariantSummary
                        isOverdue -> colors.error
                        else -> colors.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (!noBalance && metric.unit.isNotBlank()) {
                    Text(
                        text = metric.unit,
                        style = styles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
        }
        UtilityMetricCaption(metric)
    }
}

@Composable
private fun UtilityMetricCaption(metric: UtilityMetric) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val accent = utilityAccent(metric.kind, colors.primary)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(
                text = metric.label,
                style = styles.body2,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
        }
        if (metric.usage.isNotBlank()) {
            Text(
                text = metric.usage,
                style = styles.footnote1,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
