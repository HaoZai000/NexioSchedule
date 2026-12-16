package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.campus.CampusCredits
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.theme.NexioTheme

/** 成绩页：每次进入自动向已配置的成绩功能包拉取，只展示不落本地。 */
@Composable
internal fun CampusGradesScreen(onBack: () -> Unit) {
    CampusRecordsPage(
        capabilityId = "grades",
        service = CampusService.Grades,
        creditSummary = false,
        onBack = onBack,
    )
}

/** 学分页：与成绩页共用 grades 能力，每次进入自动拉取并汇总已获学分。 */
@Composable
internal fun CampusCreditsScreen(onBack: () -> Unit) {
    CampusRecordsPage(
        capabilityId = "grades",
        service = CampusService.Credits,
        creditSummary = true,
        onBack = onBack,
    )
}

@Composable
private fun CampusRecordsPage(
    capabilityId: String,
    service: CampusService,
    creditSummary: Boolean,
    onBack: () -> Unit,
) {
    var loading by remember { mutableStateOf(true) }
    var records by remember { mutableStateOf<List<CampusRecord>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(capabilityId, creditSummary) {
        loading = true
        error = null
        try {
            records = fetchRecordsForCapability(capabilityId)
        } catch (e: Exception) {
            records = emptyList()
            error = e.message ?: e.toString()
        } finally {
            loading = false
        }
    }

    DocumentPageScaffold(
        title = service.title(),
        onBack = onBack,
        recordKey = Triple(service, loading, error),
    ) { behavior, _ ->
        val colors = NexioTheme.colorScheme
        CampusList(behavior) {
            when {
                loading -> item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                    }
                }
                error != null -> item(key = "error") {
                    Card(
                        onClick = {},
                        showIndication = false,
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(16.dp),
                    ) {
                        Text(error.orEmpty(), style = NexioTheme.textStyles.body2, color = colors.error)
                    }
                }
                records.isEmpty() -> item(key = "empty") {
                    LazyPageEmptyState(service.icon, CampusStr.packNoData(), service.emptyHint())
                }
                else -> {
                    if (creditSummary) {
                        item(key = "credit-summary") { CreditSummaryCard(records) }
                    } else {
                        item(key = "grades-count") {
                            Text(
                                CampusStr.gradesCount(records.size),
                                style = NexioTheme.textStyles.footnote1,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                    itemsIndexed(records, key = { index, record -> "$index:${record.title}" }) { _, record ->
                        RecordCard(record)
                    }
                }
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
private fun RecordCard(record: CampusRecord) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    Card(
        onClick = {},
        showIndication = false,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                record.title,
                style = styles.body2,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val details = record.details.joinToString(" · ")
            if (details.isNotBlank()) {
                Text(details, style = styles.footnote1, color = colors.onSurfaceVariantSummary)
            }
        }
    }
}
