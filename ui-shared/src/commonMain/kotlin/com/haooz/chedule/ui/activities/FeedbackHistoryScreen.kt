/** 我的反馈（历史提交 + 节点进度 + 自助删除）- Screen */
package com.haooz.chedule.ui.activities

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.platform.FeedbackClient
import com.haooz.chedule.data.platform.FeedbackRecord
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.FeedbackStr
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.FeedbackKindLabel
import com.haooz.chedule.ui.components.FeedbackReplyBlock
import com.haooz.chedule.ui.components.FeedbackStageBar
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.material.Text as Text
import kotlinx.coroutines.launch
import kotlin.time.Instant
import kotlinx.datetime.number
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Messages
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.scrolledge.scrollEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.chedule.ui.utils.isAppDarkTheme

@Composable
fun FeedbackHistoryScreen(
    scrollBehavior: SharedScrollBehavior? = null,
    onWriteFeedback: () -> Unit = {},
    liquidGlassBackdrop: com.haooz.softglass.backdrop.GlassBackdrop? = null,
) {
    val isTablet = isTabletWidth()
    val horizontalPadding = if (isTablet) 20.dp else 16.dp
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var records by remember { mutableStateOf<List<FeedbackRecord>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    // 待删除的条目：非空即弹确认框
    var pendingDelete by remember { mutableStateOf<FeedbackRecord?>(null) }
    var deleting by remember { mutableStateOf(false) }

    LaunchedEffect(reloadKey) {
        loading = true
        errorText = null
        FeedbackClient.fetchMine().fold(
            onSuccess = { fetched ->
                // 服务端按匿名设备标识归组，标识可能在多台设备间重合；只有本机提交并记入
                // 锚点的条目才当作「我的反馈」，其余同标识条目不展示，避免别人的反馈混入。
                records = fetched.filter { FeedbackClient.isSubmittedHere(it.id) }
                errorText = null
            },
            onFailure = { errorText = it.message ?: FeedbackStr.loadFailed() },
        )
        loading = false
    }

    Scaffold(topBar = {}) { paddingValues ->
        val listState = rememberLazyListState()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .scrollEdge(listState, scrollBehavior)
                .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
                .collapsibleTopInset(scrollBehavior)
                .then(
                    scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier,
                ),
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = paddingValues.calculateTopPadding() +
                    CollapsibleTopAppBarDefaults.CollapsedHeight +
                    pageTopExtra(isTablet, hasSmallTitle = false),
                bottom = 60.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                loading && records.isEmpty() -> item(key = "loading") {
                    FeedbackPlaceholder(text = FeedbackStr.loading())
                }

                errorText != null && records.isEmpty() -> item(key = "error") {
                    FeedbackPlaceholder(
                        text = errorText.orEmpty(),
                        actionText = FeedbackStr.retry(),
                        onAction = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            reloadKey++
                        },
                    )
                }

                records.isEmpty() -> item(key = "empty") {
                    LazyPageEmptyState(NexioIcons.Messages, FeedbackStr.historyEmpty(), FeedbackStr.historyEmptyBody()) {
                        FlatTextButton(
                            text = FeedbackStr.writeFeedback(),
                            textColor = NexioTheme.colorScheme.primary,
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                onWriteFeedback()
                            },
                        )
                    }
                }

                else -> items(records, key = { it.id }) { record ->
                    FeedbackHistoryCard(
                        record = record,
                        onDelete = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            pendingDelete = record
                        },
                    )
                }
            }
        }
    }

    val target = pendingDelete
    OverlayDialog(
        title = FeedbackStr.deleteTitle(),
        summary = FeedbackStr.deleteBody(),
        show = target != null,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismissRequest = { if (!deleting) pendingDelete = null },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FlatTextButton(
                text = CommonStr.cancel(),
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    pendingDelete = null
                },
                modifier = Modifier.weight(1f),
            )
            // 通用删除弹窗：确认键是红字，不是主题色（主题色会让人以为是普通操作）
            FlatTextButton(
                text = FeedbackStr.delete(),
                onClick = {
                    val id = target?.id ?: return@FlatTextButton
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    deleting = true
                    scope.launch {
                        FeedbackClient.deleteMine(id).fold(
                            onSuccess = {
                                records = records.filterNot { it.id == id }
                                pendingDelete = null
                            },
                            onFailure = { showToast(it.message ?: FeedbackStr.deleteFailed()) },
                        )
                        deleting = false
                    }
                },
                textColor = Color(0xFFF44336),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun FeedbackHistoryCard(
    record: FeedbackRecord,
    onDelete: () -> Unit,
) {
    val theme = NexioTheme.colorScheme
    val created = remember(record.createdAt) { formatMoment(record.createdAt) }

    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FeedbackKindLabel(kind = record.kind)
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = created,
                style = NexioTheme.textStyles.footnote2,
                color = theme.onSurfaceVariantSummary,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = record.title.ifBlank { FeedbackStr.noTitle() },
            style = NexioTheme.textStyles.body1,
            fontWeight = FontWeight.Medium,
            color = theme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (record.content.isNotBlank() && record.content != record.title) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = record.content,
                style = NexioTheme.textStyles.body2,
                color = theme.onSurfaceVariantActions,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (record.summary.isNotBlank() && record.summary != record.content) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = record.summary,
                style = NexioTheme.textStyles.body2,
                color = theme.onSurfaceVariantActions,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // 与上方内容（说明 / 标题）之间 14dp
        Spacer(modifier = Modifier.height(14.dp))
        FeedbackStageBar(status = record.status, kind = record.kind)

        if (record.statusNote.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            FeedbackReplyBlock(reply = record.statusNote)
        }
        if (record.version.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = FeedbackStr.versionTag(record.version),
                style = NexioTheme.textStyles.footnote1,
                color = theme.onSurfaceVariantSummary,
            )
        }

        // 只有「待处理」且确为本机提交的条目能删：一旦标为已收到就进入对外进度，删掉会让用户
        // 以为进度也丢了；归属锚点再挡一道，避免同标识他人条目露出删除入口
        if (record.status == "pending" && FeedbackClient.isSubmittedHere(record.id)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                // 与「本地备份」卡片里那颗删除按钮同一套：胶囊底 + 红字，
                // 不是一行灰色小字（那样在卡片里几乎看不见，等于没有入口）
                Box(
                    modifier = Modifier
                        .clip(ContinuousCapsule())
                        .background(
                            if (isAppDarkTheme()) Color(0xFF363636) else Color(0xFFF0F0F0)
                        )
                        .clickable { onDelete() }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = FeedbackStr.delete(),
                        style = NexioTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFF44336),
                    )
                }
            }
        }
    }
}

/** 加载和错误提示；有 actionText 时提供重试操作。 */
@Composable
internal fun FeedbackPlaceholder(
    text: String,
    actionText: String = "",
    onAction: () -> Unit = {},
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(top = 18.dp, bottom = 14.dp, start = 14.dp, end = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
            if (actionText.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlatTextButton(
                    text = actionText,
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** ISO-8601（UTC）→ 设备本地时间；解析不了给 null（调用方自己决定怎么退化） */
private fun parseMoment(iso: String) = runCatching {
    Instant.parse(iso).toLocalDateTime(TimeZone.currentSystemDefault())
}.getOrNull()

/**
 * ISO-8601（UTC）→ 本地「MM-dd」，**不带时间点**。
 * 开发进度卡右上角只写日期：同一天里连续改几次状态，写成 16:21 / 16:23 只会让人以为条目在刷屏。
 */
internal fun formatDay(iso: String): String {
    if (iso.isBlank()) return ""
    val dt = parseMoment(iso) ?: return iso.take(10)
    return dt.month.number.toString().padStart(2, '0') + "-" +
        dt.day.toString().padStart(2, '0')
}

/** ISO-8601（UTC）→ 本地「MM-dd HH:mm」；解析不了就退回原串前 10 位 */
internal fun formatMoment(iso: String): String {
    if (iso.isBlank()) return ""
    val dt = parseMoment(iso) ?: return iso.take(10)
    return formatDay(iso) + " " +
        dt.hour.toString().padStart(2, '0') + ":" +
        dt.minute.toString().padStart(2, '0')
}
