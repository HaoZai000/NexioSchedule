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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.campus.CampusCredits
import com.haooz.chedule.data.campus.CampusCreditsStore
import com.haooz.chedule.data.campus.CampusGradeStore
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.campus.CampusSyncTime
import com.haooz.chedule.data.model.CampusTerm
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.L
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.divider.HorizontalDivider
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Refresh
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.theme.NexioTheme
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** 成绩页：展示本地缓存的成绩，进入时自动刷新并在右上角提供手动刷新。 */
@Composable
internal fun CampusGradesScreen(onBack: () -> Unit) {
    CampusRecordsPage(
        service = CampusService.Grades,
        creditSummary = false,
        onBack = onBack,
    )
}

/** 学分页：存在独立的 credits 能力时走要求接口，否则兼容旧包从成绩汇总。 */
@Composable
internal fun CampusCreditsScreen(onBack: () -> Unit) {
    if (hasConfiguredRecordsCapability("credits")) {
        CampusCreditRequirementsScreen(onBack)
    } else {
        CampusRecordsPage(
            service = CampusService.Credits,
            creditSummary = true,
            onBack = onBack,
        )
    }
}

/** 独立学分要求页：拉取 credits 能力，并用成绩记录计算每项已修与剩余学分。 */
@Composable
private fun CampusCreditRequirementsScreen(onBack: () -> Unit) {
    var requirements by remember { mutableStateOf(CampusCreditsStore.load()) }
    var grades by remember { mutableStateOf(CampusGradeStore.load()) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        if (refreshing) return
        refreshing = true
        error = null
        scope.launch {
            try {
                val fresh = fetchRecordsForCapability("credits")
                CampusCreditsStore.save(fresh)
                CampusSyncTime.markSynced(CampusSyncTime.CREDITS)
                requirements = fresh
                if (hasConfiguredRecordsCapability("grades")) {
                    runCatching { fetchRecordsForCapability("grades") }
                        .onSuccess { freshGrades ->
                            CampusGradeStore.save(freshGrades)
                            CampusSyncTime.markSynced(CampusSyncTime.GRADES)
                            grades = freshGrades
                        }
                }
            } catch (e: Exception) {
                error = CampusStr.refreshFailed(e.message ?: e.toString())
            } finally {
                refreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        val gradesStale = hasConfiguredRecordsCapability("grades") &&
            CampusSyncTime.isStale(CampusSyncTime.GRADES)
        if (CampusSyncTime.isStale(CampusSyncTime.CREDITS) || gradesStale) {
            refresh()
        }
    }

    DocumentPageScaffold(
        title = CampusService.Credits.title(),
        onBack = onBack,
        recordKey = listOf(requirements, grades, refreshing, error),
        endAction = { alpha, shadow, backdrop ->
            if (refreshing) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            } else {
                IconButton(
                    onClick = { refresh() },
                    backdrop = backdrop,
                    icon = NexioIcons.Normal.Refresh,
                    contentDescription = CampusStr.refreshCredits(),
                    backdropAlpha = alpha,
                    shadowAlpha = shadow,
                )
            }
        },
    ) { behavior, _ ->
        val colors = NexioTheme.colorScheme
        val progress = remember(requirements, grades) { CampusCredits.requirements(requirements, grades) }
        val groups = remember(progress) { progress.groupBy { it.group } }
        CampusList(behavior) {
            error?.let { message ->
                item(key = "refresh-error") {
                    Card(
                        onClick = {},
                        showIndication = false,
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(16.dp),
                    ) {
                        Text(message, style = NexioTheme.textStyles.body2, color = colors.error)
                    }
                }
            }
            when {
                requirements.isEmpty() -> item(key = "empty") {
                    LazyPageEmptyState(CampusService.Credits.icon, CampusStr.packNoData(), CampusService.Credits.emptyHint())
                }
                else -> {
                    item(key = "credit-requirement-summary") { CreditRequirementSummary(progress) }
                    groups.forEach { (group, items) ->
                        items.forEachIndexed { index, item ->
                            item(key = "credit-req:$group:$index") {
                                Column {
                                    if (index == 0) SmallTitle(text = creditGroupLabel(group))
                                    CreditRequirementRow(item)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun creditGroupLabel(group: String): String {
    val label = when (group) {
        "毕业学分要求" -> CampusStr.creditGroupGraduation
        "公选课学分要求" -> CampusStr.creditGroupPublic
        else -> L(group, group)
    }
    return label()
}

@Composable
private fun CreditRequirementSummary(progress: List<CampusCredits.RequirementProgress>) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val primary = CampusCredits.primary(progress)
    val earned = primary.sumOf { it.earned }
    val required = primary.sumOf { it.required }
    Card(
        onClick = {},
        showIndication = false,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                CampusStr.creditRequirementSummary(
                    CampusCredits.formatCredit(earned),
                    CampusCredits.formatCredit(required),
                ),
                style = styles.title4,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                CampusStr.packResultCount(progress.size),
                style = styles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun CreditRequirementRow(item: CampusCredits.RequirementProgress) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val met = item.remaining <= 1e-9
    Card(
        onClick = {},
        showIndication = false,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    item.title,
                    style = styles.title4,
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (met) CampusStr.creditsMet() else CampusStr.creditsRemaining(CampusCredits.formatCredit(item.remaining)),
                    style = styles.body2,
                    color = if (met) colors.onSurfaceVariantSummary else colors.error,
                )
            }
            Text(
                CampusStr.creditProgressValue(
                    CampusCredits.formatCredit(item.earned),
                    CampusCredits.formatCredit(item.required),
                ),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (met) colors.primary else colors.onSurface,
            )
        }
    }
}

@Composable
private fun CampusRecordsPage(
    service: CampusService,
    creditSummary: Boolean,
    onBack: () -> Unit,
) {
    var records by remember { mutableStateOf(CampusGradeStore.load()) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val today = todayLocalDate()

    fun refresh() {
        if (refreshing) return
        refreshing = true
        error = null
        scope.launch {
            try {
                val fresh = fetchRecordsForCapability("grades")
                CampusGradeStore.save(fresh)
                CampusSyncTime.markSynced(CampusSyncTime.GRADES)
                records = fresh
            } catch (e: Exception) {
                error = CampusStr.refreshFailed(e.message ?: e.toString())
            } finally {
                refreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (CampusSyncTime.isStale(CampusSyncTime.GRADES)) {
            refresh()
        }
    }

    DocumentPageScaffold(
        title = service.title(),
        onBack = onBack,
        recordKey = listOf(service, records, refreshing, error),
        endAction = { alpha, shadow, backdrop ->
            if (refreshing) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            } else {
                IconButton(
                    onClick = { refresh() },
                    backdrop = backdrop,
                    icon = NexioIcons.Normal.Refresh,
                    contentDescription = CampusStr.refreshGrades(),
                    backdropAlpha = alpha,
                    shadowAlpha = shadow,
                )
            }
        },
    ) { behavior, _ ->
        val colors = NexioTheme.colorScheme
        val sections = remember(records, today) { gradeSections(records, today) }
        CampusList(behavior) {
            error?.let { message ->
                item(key = "refresh-error") {
                    Card(
                        onClick = {},
                        showIndication = false,
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(16.dp),
                    ) {
                        Text(message, style = NexioTheme.textStyles.body2, color = colors.error)
                    }
                }
            }
            when {
                records.isEmpty() -> item(key = "empty") {
                    LazyPageEmptyState(service.icon, CampusStr.packNoData(), service.emptyHint())
                }
                creditSummary -> {
                    item(key = "credit-summary") { CreditSummaryCard(records) }
                    gradeSectionList(sections) { record -> CreditRow(record) }
                }
                else -> gradeSectionList(sections) { record -> GradeRow(record) }
            }
        }
    }
}

private fun LazyListScope.gradeSectionList(
    sections: List<GradeSection>,
    row: @Composable (CampusRecord) -> Unit,
) {
    sections.forEachIndexed { sectionIndex, section ->
        itemsIndexed(section.records, key = { index, _ -> "grade:$sectionIndex:$index" }) { index, record ->
            // 标题和首张卡共用一个列表项，避免叠加列表的 12dp 间距。
            Column {
                if (sectionIndex > 0 && index == 0) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp))
                }
                if (index == 0) SmallTitle(text = section.label)
                row(record)
            }
        }
    }
}

@Composable
private fun GradeRow(record: CampusRecord) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val score = CampusCredits.scoreOf(record)
    val failed = CampusCredits.isFailed(score)
    val meta = record.details.filterNot { detail ->
        detail.startsWith("成绩 ") || detail.startsWith("Score ") || detail.startsWith("Grade ") ||
            detail.startsWith("学期 ") || detail.startsWith("Term ")
    }.joinToString(" · ")
    Card(
        onClick = {},
        showIndication = false,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    record.title,
                    style = styles.title4,
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (meta.isNotBlank()) {
                    Text(
                        meta,
                        style = styles.body2,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (score.isNotBlank()) {
                Text(
                    score,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (failed) colors.error else colors.primary,
                )
            }
        }
    }
}

@Composable
private fun CreditSummaryCard(records: List<CampusRecord>) {
    val summary = remember(records) { CampusCredits.summarize(records) }
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    Card(
        onClick = {},
        showIndication = false,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                CampusStr.creditsEarnedOfTotal(
                    CampusCredits.formatCredit(summary.earned),
                    CampusCredits.formatCredit(summary.total),
                ),
                style = styles.title4,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    CampusStr.gradesCount(summary.courseCount),
                    style = styles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
                if (summary.failedCount > 0) {
                    Text(
                        CampusStr.creditsFailedCount(summary.failedCount),
                        style = styles.footnote1,
                        color = colors.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditRow(record: CampusRecord) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val credits = CampusCredits.creditsOf(record)?.let(CampusCredits::formatCredit)
    val failed = CampusCredits.isFailed(CampusCredits.scoreOf(record))
    val meta = record.details.filterNot { detail ->
        detail.startsWith("学分 ") || detail.startsWith("Credits ") || detail.startsWith("Credit ") ||
            detail.startsWith("学期 ") || detail.startsWith("Term ")
    }.joinToString(" · ")
    Card(
        onClick = {},
        showIndication = false,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    record.title,
                    style = styles.title4,
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (meta.isNotBlank()) {
                    Text(
                        meta,
                        style = styles.body2,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (credits != null) {
                Text(
                    CampusStr.creditsValue(credits),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (failed) colors.error else colors.primary,
                )
            }
        }
    }
}

internal data class GradeSection(
    val label: String,
    val term: CampusTerm,
    val records: List<CampusRecord>,
)

internal fun gradeSections(records: List<CampusRecord>, today: LocalDate): List<GradeSection> {
    val current = CampusTerm.of(today)
    data class Bucket(val label: String, val term: CampusTerm, val records: MutableList<CampusRecord>)
    val buckets = LinkedHashMap<String, Bucket>()
    for (record in records) {
        val raw = recordTerm(record)
        val term = parseGradeTerm(raw) ?: current
        val label = raw.ifEmpty { term.label() }
        val key = "$label|${term.year}|${term.season}"
        buckets.getOrPut(key) { Bucket(label, term, ArrayList()) }.records += record
    }
    return buckets.values.sortedByDescending { it.term }.map { GradeSection(it.label, it.term, it.records) }
}

internal fun parseGradeTerm(raw: String): CampusTerm? {
    val text = raw.trim()
    if (text.isEmpty()) return null
    academicTermRegex.find(text)?.let { match ->
        val startYear = match.groupValues[1].toIntOrNull() ?: return@let
        val semester = semesterOf(match.groupValues[3]) ?: return@let
        return if (semester == 1) {
            CampusTerm(startYear, CampusTerm.Season.AutumnWinter)
        } else {
            CampusTerm(startYear + 1, CampusTerm.Season.SpringSummer)
        }
    }
    singleTermRegex.find(text)?.let { match ->
        val year = match.groupValues[1].toIntOrNull() ?: return@let
        val semester = semesterOf(match.groupValues[2]) ?: return@let
        return if (semester == 1) {
            CampusTerm(year, CampusTerm.Season.AutumnWinter)
        } else {
            CampusTerm(year + 1, CampusTerm.Season.SpringSummer)
        }
    }
    return null
}

private fun semesterOf(raw: String): Int? = when (raw) {
    "1", "一" -> 1
    "2", "二" -> 2
    else -> null
}

private fun recordTerm(record: CampusRecord): String {
    record.fields["term"]?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    for (label in listOf("学期", "Term", "学年学期")) {
        val detail = record.details.firstOrNull { it.startsWith("$label ") } ?: continue
        val value = detail.removePrefix("$label ").trim()
        if (value.isNotEmpty()) return value
    }
    return ""
}

private val academicTermRegex =
    Regex("""(\d{4})\s*[-–—~至/]\s*(\d{4})\D*?(?:第)?\s*([12一二])\s*(?:学期)?""")
private val singleTermRegex =
    Regex("""(\d{4})\D+?(?:第)?\s*([12一二])\s*(?:学期)?""")
