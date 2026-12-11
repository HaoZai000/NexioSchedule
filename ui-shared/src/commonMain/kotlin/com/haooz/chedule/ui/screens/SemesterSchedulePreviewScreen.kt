/** 学期课表预览页：标准文档页（DocumentPageScaffold），右上角可保存为图片 */
package com.haooz.chedule.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.SwitchStr
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlinx.coroutines.withTimeoutOrNull
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Download
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.scrolledge.scrollEdge

private val PreviewDayLabels = listOf(
    SwitchStr.dayHeaderMon,
    SwitchStr.dayHeaderTue,
    SwitchStr.dayHeaderWed,
    SwitchStr.dayHeaderThu,
    SwitchStr.dayHeaderFri,
    SwitchStr.dayHeaderSat,
    SwitchStr.dayHeaderSun,
)

/**
 * 学期课表预览页：与站内其它文档页完全一致的顶栏与滚动结构。
 *
 * 网格与图片导出共用同一套布局，导出图按固定密度渲染，与设备屏幕比例无关。
 */
@Composable
fun SemesterSchedulePreviewScreen(
    scheduleName: String,
    courses: List<Course>,
    morningSections: Int,
    afternoonSections: Int,
    eveningSections: Int,
    onBack: () -> Unit,
    onSaveImage: ((ImageBitmap) -> Unit)? = null,
) {
    val isTablet = isTabletWidth()
    val horizontalPadding = if (isTablet) 32.dp else 16.dp
    val gridHorizontalPadding = if (isTablet) horizontalPadding else 4.dp
    val hasCourses = courses.isNotEmpty()
    val subtitleColor = NexioTheme.colorScheme.onSurfaceVariantSummary
    val emptyColor = NexioTheme.colorScheme.onSurface.copy(alpha = 0.45f)

    DocumentPageScaffold(
        title = scheduleName,
        onBack = onBack,
        // 页面内容只随课表变化：给它一个稳定键，静止时跳过整页采样层重录
        recordKey = scheduleName,
        endAction = if (onSaveImage != null) { backdropAlpha, shadowAlpha, backdrop ->
            SaveScheduleImageButton(
                scheduleName = scheduleName,
                courses = courses,
                morningSections = morningSections,
                afternoonSections = afternoonSections,
                eveningSections = eveningSections,
                onSaveImage = onSaveImage,
                backdrop = backdrop,
                backdropAlpha = backdropAlpha,
                shadowAlpha = shadowAlpha,
            )
        } else null,
    ) { scrollBehavior, _ ->
        Scaffold(topBar = {}) { paddingValues ->
            val contentScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEdge(contentScroll, scrollBehavior)
                    .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
                    .collapsibleTopInset(scrollBehavior)
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(contentScroll)
                    .padding(
                        top = paddingValues.calculateTopPadding() +
                            CollapsibleTopAppBarDefaults.CollapsedHeight +
                            pageTopExtra(isTablet, hasSmallTitle = false),
                        bottom = 60.dp,
                    ),
            ) {
                Text(
                    text = if (hasCourses) SwitchStr.semesterPreview() else SwitchStr.noCourses(),
                    fontSize = 14.sp,
                    color = if (hasCourses) subtitleColor else emptyColor,
                    modifier = Modifier.padding(start = horizontalPadding + 12.dp, end = horizontalPadding),
                )
                Spacer(Modifier.height(16.dp))
                if (!hasCourses) {
                    Spacer(Modifier.height(48.dp))
                    Text(
                        text = SwitchStr.scheduleEmptyHint(),
                        fontSize = 15.sp,
                        color = emptyColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding),
                    )
                } else {
                    SemesterScheduleGrid(
                        courses = courses,
                        morningSections = morningSections,
                        afternoonSections = afternoonSections,
                        eveningSections = eveningSections,
                        modifier = Modifier.padding(horizontal = gridHorizontalPadding),
                    )
                }
            }
        }
    }
}

/** 预览网格的一行：节次号 + 顶部偏移与行高（dp）。行高固定，节次号才与行对齐。 */
internal data class PreviewSectionRow(
    val section: Int,
    val top: Float,
    val height: Float,
)

/** 课程卡片在网格上的纵向范围（相对网格内容顶部，单位 dp）。 */
internal data class PreviewCardSpan(
    val top: Float,
    val height: Float,
)

/** 某天一门课的泳道：[lane] 从左数第几条（0 起），[lanes] 同簇共几条。 */
internal data class PreviewSlot(
    val course: Course,
    val lane: Int,
    val lanes: Int,
)

/** 按上午/下午/晚上分段生成节次行，段间留 [bandGap]，节次号跨段连续。 */
internal fun buildPreviewSectionRows(
    bandSectionCounts: List<Int>,
    rowHeight: Float,
    bandGap: Float,
): List<PreviewSectionRow> {
    val rows = ArrayList<PreviewSectionRow>(bandSectionCounts.sum())
    var top = 0f
    var section = 1
    bandSectionCounts.forEach { count ->
        if (count <= 0) return@forEach
        // 段缝只在两段之间，空段不留空白
        if (rows.isNotEmpty()) top += bandGap
        repeat(count) {
            rows += PreviewSectionRow(section = section, top = top, height = rowHeight)
            section++
            top += rowHeight
        }
    }
    return rows
}

/** 卡片从 [startSection] 首行顶铺到 [endSection] 末行底，跨段时连段间距一起吃掉。 */
internal fun previewCardSpan(
    rows: List<PreviewSectionRow>,
    startSection: Int,
    endSection: Int,
): PreviewCardSpan? {
    if (rows.isEmpty()) return null
    val startIndex = (startSection - 1).coerceIn(0, rows.lastIndex)
    val endIndex = (endSection - 1).coerceIn(startIndex, rows.lastIndex)
    val first = rows[startIndex]
    val last = rows[endIndex]
    return PreviewCardSpan(top = first.top, height = last.top + last.height - first.top)
}

/**
 * 课程按天排泳道：只有时间真重叠的课才左右分开，泳道空出来即复用，
 * 不冲突的课仍占满整列。
 */
internal fun assignPreviewLanes(courses: List<Course>): Map<Int, List<PreviewSlot>> =
    courses
        .filter { it.dayOfWeek in 1..7 }
        .groupBy { it.dayOfWeek }
        .mapValues { (_, dayCourses) -> layoutDayLanes(dayCourses) }

private fun layoutDayLanes(dayCourses: List<Course>): List<PreviewSlot> {
    // 起始节早的在前，起始相同则长课在前
    val sorted = dayCourses.sortedWith(
        compareBy({ it.startSection }, { -(it.endSection.coerceAtLeast(it.startSection)) })
    )
    val result = ArrayList<PreviewSlot>(sorted.size)
    var cluster = ArrayList<Course>()
    var clusterEnd = 0

    fun flushCluster() {
        if (cluster.isEmpty()) return
        val laneEnds = ArrayList<Int>()
        val laneOf = HashMap<String, Int>()
        cluster.forEach { course ->
            val start = course.startSection
            val end = course.endSection.coerceAtLeast(start)
            var lane = laneEnds.indexOfFirst { it < start }
            if (lane < 0) {
                lane = laneEnds.size
                laneEnds.add(end)
            } else {
                laneEnds[lane] = end
            }
            laneOf[course.id] = lane
        }
        cluster.forEach { course ->
            result += PreviewSlot(
                course = course,
                lane = laneOf.getValue(course.id),
                lanes = laneEnds.size,
            )
        }
        cluster = ArrayList()
        clusterEnd = 0
    }

    sorted.forEach { course ->
        val start = course.startSection
        val end = course.endSection.coerceAtLeast(start)
        // 与当前簇断开就结算；相邻不算重叠
        if (cluster.isNotEmpty() && start > clusterEnd) flushCluster()
        cluster.add(course)
        clusterEnd = maxOf(clusterEnd, end)
    }
    flushCluster()
    return result
}

/** 预览网格的固定尺寸：行高统一，节次号与行一一对齐；导出图按同一套 dp 渲染 */
private val PreviewDayLabelHeight = 28.dp
private val PreviewSectionRowHeight = 60.dp
private val PreviewBandGap = 16.dp
private val PreviewSectionColumnWidth = 20.dp
private val PreviewCellPaddingH = 2.dp
private val PreviewCellPaddingV = 2.dp
private val PreviewLaneGap = 4.dp
/** 单张课程卡的最小宽度：再窄就把整张表横向滚动 */
private val PreviewMinCardWidth = 40.dp

/** 并排 [laneCount] 张卡时的列宽下限：每张卡都保住最小宽度，卡间留 [PreviewLaneGap]。 */
private fun previewMinColumnWidth(laneCount: Int): Dp {
    val lanes = laneCount.coerceAtLeast(1)
    return PreviewMinCardWidth * lanes +
        PreviewLaneGap * (lanes - 1) +
        PreviewCellPaddingH * 2
}

/** 整张表里同一天最多同时并排几张卡（决定列宽下限） */
private fun previewMaxLanes(daySlots: Map<Int, List<PreviewSlot>>): Int =
    daySlots.values.maxOfOrNull { slots -> slots.maxOfOrNull { it.lanes } ?: 1 } ?: 1

private val PreviewChipHPadding = 4.dp
private val PreviewChipVPadding = 3.dp
private val PreviewChipNameFontSize = 13.sp
private val PreviewChipNameLineHeight = 17.sp
private val PreviewChipInfoFontSize = 11.sp
private val PreviewChipInfoLineHeight = 14.sp
private val PreviewCorner = 10.dp

/**
 * 学期课表网格：表头 + 课程格，不含标题与滚动，调用方自行包裹。
 *
 * 背景按固定行高铺行，卡片另起一层按起止节次绝对定位，高度即实际跨的节数；
 * 尺寸全用 dp/sp，配合固定密度得到与设备无关的导出图。
 */
@Composable
internal fun SemesterScheduleGrid(
    courses: List<Course>,
    morningSections: Int,
    afternoonSections: Int,
    eveningSections: Int,
    modifier: Modifier = Modifier,
) {
    // 实际节数：配置为基准，并覆盖课程用到的最大节次（避免课在配置之外被吃掉）
    val maxCourseSection = remember(courses) {
        courses.maxOfOrNull { it.endSection.coerceAtLeast(it.startSection) } ?: 0
    }
    val configTotal = morningSections + afternoonSections + eveningSections
    val totalSections = maxOf(configTotal, maxCourseSection).coerceAtLeast(1)

    // 严格按上午/下午/晚上三段渲染；配置外多出的节次追加在末尾
    val extraSections = (totalSections - configTotal).coerceAtLeast(0)
    val bands = remember(morningSections, afternoonSections, eveningSections, extraSections) {
        buildList {
            if (morningSections > 0) add(morningSections)
            if (afternoonSections > 0) add(afternoonSections)
            if (eveningSections > 0) add(eveningSections)
            if (extraSections > 0) add(extraSections)
        }
    }
    val rows = remember(bands) {
        buildPreviewSectionRows(
            bandSectionCounts = bands,
            rowHeight = PreviewSectionRowHeight.value,
            bandGap = PreviewBandGap.value,
        )
    }

    val isDark = isAppDarkTheme()
    val headerText = NexioTheme.colorScheme.onSurfaceVariantSummary
    val emptyFill = if (isDark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.02f)

    // 星期 -> 当天课程（含泳道）
    val daySlots = remember(courses) { assignPreviewLanes(courses) }

    val minColumnWidth = previewMinColumnWidth(previewMaxLanes(daySlots))

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // 列宽自适应，但守住单卡最小宽度；放不下就整表横向滚动
        val evenWidth = (maxWidth - PreviewSectionColumnWidth) / 7
        val columnWidth = if (evenWidth.value.isFinite()) {
            maxOf(evenWidth, minColumnWidth)
        } else {
            minColumnWidth
        }
        val gridWidth = PreviewSectionColumnWidth + columnWidth * 7
        val horizontalScroll = rememberScrollState()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(horizontalScroll),
        ) {
            Box(modifier = Modifier.width(gridWidth)) {
                Column(modifier = Modifier.width(gridWidth)) {
                    // 表头：星期
                    Row(modifier = Modifier.width(gridWidth)) {
                        Box(
                            modifier = Modifier
                                .width(PreviewSectionColumnWidth)
                                .height(PreviewDayLabelHeight),
                        )
                        PreviewDayLabels.forEach { label ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(PreviewDayLabelHeight),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = headerText,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }

                    // 背景：每段独立铺行，段间留空；节次号跨段连续，与课程数据同号
                    var sectionNo = 1
                    bands.forEachIndexed { bandIndex, bandCount ->
                        if (bandIndex > 0) {
                            Spacer(Modifier.height(PreviewBandGap))
                        }
                        repeat(bandCount) {
                            val section = sectionNo++
                            Row(
                                modifier = Modifier
                                    .width(gridWidth)
                                    .height(PreviewSectionRowHeight),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(PreviewSectionColumnWidth)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = section.toString(),
                                        fontSize = 12.sp,
                                        color = headerText,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                repeat(PreviewDayLabels.size) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .padding(
                                                horizontal = PreviewCellPaddingH,
                                                vertical = PreviewCellPaddingV,
                                            )
                                            .clip(ContinuousRoundedRectangle(PreviewCorner))
                                            .background(emptyFill),
                                    )
                                }
                            }
                        }
                    }
                }

                // 课程层：按起止节次绝对定位；同格重叠的课并排，中间留 PreviewLaneGap
                daySlots.forEach { (day, slots) ->
                    val columnLeft = PreviewSectionColumnWidth +
                        columnWidth * (day - 1) +
                        PreviewCellPaddingH
                    slots.forEach { slot ->
                        val course = slot.course
                        val span = previewCardSpan(
                            rows = rows,
                            startSection = course.startSection,
                            endSection = course.endSection.coerceAtLeast(course.startSection),
                        ) ?: return@forEach
                        val laneWidth = (
                            (columnWidth - PreviewCellPaddingH * 2 -
                                PreviewLaneGap * (slot.lanes - 1)) / slot.lanes
                            ).coerceAtLeast(1.dp)
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = columnLeft + (laneWidth + PreviewLaneGap) * slot.lane,
                                    y = PreviewDayLabelHeight + span.top.dp,
                                )
                                .width(laneWidth)
                                .height(span.height.dp),
                        ) {
                            PreviewCourseChip(
                                course = course,
                                corner = PreviewCorner,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = PreviewCellPaddingV),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 课卡：先垫实色底再叠课程色（否则半透明会透出网格缝）。
 * 行数分配同 CourseCard：课名优先，但先给地点、周次各留一行，余量再平分。
 */
@Composable
private fun PreviewCourseChip(
    course: Course,
    corner: Dp,
    modifier: Modifier = Modifier,
) {
    val base = Color(course.colorRes)
    val surface = NexioTheme.colorScheme.surface
    val isDark = surface.luminance() < 0.5f
    val weekText = course.weekTextLocalized()
    val classroom = course.classroom.trim()
    // 行高换成 dp 才能按高度算行数
    val density = LocalDensity.current
    val nameLine = with(density) { PreviewChipNameLineHeight.toDp() }
    val infoLine = with(density) { PreviewChipInfoLineHeight.toDp() }

    BoxWithConstraints(
        modifier = modifier
            .clip(ContinuousRoundedRectangle(corner))
            .background(surface)
            .background(base.copy(if (isDark) 0.15f else 0.12f))
            .padding(horizontal = PreviewChipHPadding, vertical = PreviewChipVPadding),
        contentAlignment = Alignment.Center,
    ) {
        // 行数分配同 CourseCard：课名优先，先给地点/周次各留一行，余量再平分
        val boxHeight = if (maxHeight.value.isFinite()) maxHeight else PreviewSectionRowHeight
        val hasClassroom = classroom.isNotEmpty()
        val hasWeek = weekText.isNotEmpty()
        val infoCount = (if (hasClassroom) 1 else 0) + (if (hasWeek) 1 else 0)
        val nameMaxLines = ((boxHeight - infoLine * infoCount) / nameLine)
            .toInt()
            .coerceAtLeast(1)
        val measurer = rememberTextMeasurer(cacheSize = 1)
        val baseTextStyle = LocalTextStyle.current
        val textWidthPx = constraints.maxWidth
        val nameLines = remember(measurer, course.name, nameMaxLines, textWidthPx, baseTextStyle) {
            if (textWidthPx <= 0) {
                1
            } else {
                measurer.measure(
                    text = course.name,
                    style = baseTextStyle.merge(
                        fontSize = PreviewChipNameFontSize,
                        lineHeight = PreviewChipNameLineHeight,
                        fontWeight = FontWeight.Medium,
                    ),
                    constraints = Constraints.fixedWidth(textWidthPx),
                    maxLines = nameMaxLines,
                    overflow = TextOverflow.Ellipsis,
                ).lineCount
            }
        }
        val infoMaxLines = if (infoCount == 0) {
            1
        } else {
            val leftover = boxHeight - nameLine * nameLines.coerceIn(1, nameMaxLines)
            ((leftover / infoLine).toInt() / infoCount).coerceAtLeast(1)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = course.name,
                fontSize = PreviewChipNameFontSize,
                lineHeight = PreviewChipNameLineHeight,
                fontWeight = FontWeight.Medium,
                color = base,
                textAlign = TextAlign.Center,
                maxLines = nameMaxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
            if (hasClassroom) {
                Text(
                    text = "@$classroom",
                    fontSize = PreviewChipInfoFontSize,
                    lineHeight = PreviewChipInfoLineHeight,
                    color = base.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    maxLines = infoMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (hasWeek) {
                Text(
                    text = weekText,
                    fontSize = PreviewChipInfoFontSize,
                    lineHeight = PreviewChipInfoLineHeight,
                    color = base.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    maxLines = infoMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** 导出图宽度：固定 dp（配合固定 3x 密度得到 2160px）；同格有并排冲突时按列宽下限加宽 */
private val PosterWidth = 720.dp
private val PosterPadding = 20.dp
private const val PosterDensity = 3f

/**
 * 顶栏下载按钮：确认弹窗 → 离屏出图 → 交给宿主保存。
 *
 * 平板右栏学期课表预览与手机预览页共用。
 */
@Composable
internal fun SaveScheduleImageButton(
    scheduleName: String,
    courses: List<Course>,
    morningSections: Int,
    afternoonSections: Int,
    eveningSections: Int,
    onSaveImage: (ImageBitmap) -> Unit,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    backdropAlpha: Float = 1f,
    shadowAlpha: Float = 1f,
) {
    var showConfirm by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }

    IconButton(
        onClick = { showConfirm = true },
        backdrop = backdrop,
        icon = NexioIcons.Download,
        contentDescription = SwitchStr.saveAsImage(),
        iconSize = 26.dp,
        backdropAlpha = backdropAlpha,
        shadowAlpha = shadowAlpha,
        modifier = modifier,
    )

    OverlayDialog(
        title = SwitchStr.saveAsImage(),
        summary = SwitchStr.saveImageConfirm(scheduleName),
        show = showConfirm,
        liquidGlassBackdrop = backdrop,
        onDismissRequest = { showConfirm = false },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FlatTextButton(
                text = CommonStr.cancel(),
                onClick = { showConfirm = false },
                modifier = Modifier.weight(1f),
            )
            FlatTextButton(
                text = CommonStr.ok(),
                onClick = {
                    showConfirm = false
                    exporting = true
                },
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (exporting) {
        // 0 尺寸容器：海报节点即使比父级大，也不参与（也不能撑开）按钮所在的行
        Box(Modifier.size(0.dp)) {
            SchedulePosterExporter(
                scheduleName = scheduleName,
                courses = courses,
                morningSections = morningSections,
                afternoonSections = afternoonSections,
                eveningSections = eveningSections,
                onCaptured = {
                    exporting = false
                    onSaveImage(it)
                },
                onFailed = {
                    exporting = false
                    showToast(SwitchStr.saveImageFailed())
                },
            )
        }
    }
}

/**
 * 离屏渲染「保存为图片」海报：固定密度 + fontScale 1，保证同一张课表
 * 在任何设备上导出的像素尺寸与排版一致；高度由内容决定（自适应）。
 */
@Composable
private fun SchedulePosterExporter(
    scheduleName: String,
    courses: List<Course>,
    morningSections: Int,
    afternoonSections: Int,
    eveningSections: Int,
    onCaptured: (ImageBitmap) -> Unit,
    onFailed: () -> Unit,
) {
    val captureLayer = rememberGraphicsLayer()
    val recordedToken = remember { intArrayOf(-1) }
    var requestToken by remember { mutableIntStateOf(0) }
    var laidOut by remember { mutableStateOf(false) }
    val latestOnCaptured by rememberUpdatedState(onCaptured)
    val latestOnFailed by rememberUpdatedState(onFailed)
    // 有并排冲突时表会变宽，导出图跟着加宽，避免右半张被裁
    val posterWidth = remember(courses) {
        val neededColumn = previewMinColumnWidth(previewMaxLanes(assignPreviewLanes(courses)))
        maxOf(
            PosterWidth,
            PosterPadding * 2 + PreviewSectionColumnWidth + neededColumn * 7,
        )
    }

    CompositionLocalProvider(LocalDensity provides Density(PosterDensity, 1f)) {
        Layout(
            content = {
                Column(
                    modifier = Modifier
                        .requiredWidth(posterWidth)
                        .background(NexioTheme.colorScheme.surface)
                        .padding(PosterPadding),
                ) {
                    Text(
                        text = scheduleName,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NexioTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = SwitchStr.semesterPreview(),
                        fontSize = 14.sp,
                        color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
                    )
                    SemesterScheduleGrid(
                        courses = courses,
                        morningSections = morningSections,
                        afternoonSections = afternoonSections,
                        eveningSections = eveningSections,
                    )
                }
            },
            modifier = Modifier
                // iOS 上 alpha=0 的图层会跳过绘制，留 0.001 让它照常录制但看不见
                .graphicsLayer { alpha = 0.001f }
                .onSizeChanged { if (it.width > 0 && it.height > 0) laidOut = true }
                .drawWithContent {
                    val token = requestToken
                    if (token > 0) {
                        captureLayer.record { this@drawWithContent.drawContent() }
                        recordedToken[0] = token
                        drawLayer(captureLayer)
                    }
                },
        ) { measurables, _ ->
            // 忽略父级约束：海报高度由内容决定，不能被屏幕高度截断
            val placeable = measurables.first().measure(Constraints())
            layout(placeable.width, placeable.height) {
                placeable.place(0, 0)
            }
        }
    }

    LaunchedEffect(laidOut) {
        if (!laidOut) return@LaunchedEffect
        withFrameNanos { }
        requestToken++
        val recorded = withTimeoutOrNull(2_000L) {
            while (recordedToken[0] < requestToken) {
                withFrameNanos { }
            }
            true
        } ?: false
        if (!recorded) {
            latestOnFailed()
            return@LaunchedEffect
        }
        val bitmap = runCatching { captureLayer.toImageBitmap() }.getOrNull()
        if (bitmap != null) latestOnCaptured(bitmap) else latestOnFailed()
    }
}
