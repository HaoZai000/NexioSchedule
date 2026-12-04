package com.haooz.chedule.ui.activities.classschedule

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.theme.NexioTheme

/**
 * 时间轴上的日程卡。
 *
 * 不复用 `CourseCard`：那张卡的版式是「课名 / 教室 / 教师 + 上下时间胶囊」，
 * 日程只有名字和一小时左右的高度，硬塞进去每一条都会变成三行截断。
 * 这里只保留「左侧色条 + 时间 + 名称」，与课程卡一眼可区分。
 */
@Composable
internal fun AgendaTimelineCard(
    item: AgendaItem,
    startMinute: Int,
    endMinute: Int,
    isDark: Boolean,
    cardCornerRadius: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    // 底色走主色的一层薄纱：莫奈下自动跟随壁纸取色，非莫奈退回固定蓝。
    // 薄纱不能太透 —— 时间轴的背景是壁纸，alpha 低于一半时黑/白字都读不清。
    val accent = if (NexioTheme.isDynamicColor) NexioTheme.colorScheme.primary else Color(0xFF2196F3)
    val surface = NexioTheme.colorScheme.surfaceContainerHigh.copy(
        alpha = if (isDark) 0.88f else 0.94f,
    )
    val contentColor = NexioTheme.colorScheme.onSurface
    val timeColor = if (isDark) accent.copy(alpha = 0.95f) else accent

    // 宽度/位置由调用方给定（撞时段要按分栏收窄），这里只撑满高度：
    // 再叠一个 fillMaxSize 会把 width 改回整列宽，分栏的卡片就压到隔壁列去了。
    Card(
        modifier = modifier.fillMaxHeight(),
        cornerRadius = cardCornerRadius.dp,
        colors = CardDefaults.defaultColors(color = surface, contentColor = contentColor),
        onClick = onClick,
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // 左侧色条：卡被压得很扁时，它是唯一还能一眼认出来的东西
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                // 时间与地点同一行：地点跟在时间后面，卡被压扁时先截地点，标题不缩
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${minuteText(startMinute)} - ${minuteText(endMinute)}",
                        fontSize = 9.sp,
                        color = timeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                    )
                    if (item.location.isNotBlank()) {
                        Text(
                            text = "· ${item.location}",
                            fontSize = 9.sp,
                            color = NexioTheme.colorScheme.onSurfaceSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 3.dp),
                        )
                    }
                }
                Text(
                    text = item.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
    }
}
