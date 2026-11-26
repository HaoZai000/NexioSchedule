package com.haooz.chedule.ui.activities.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.i18n.ChromeStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.nexioui.checkbox.Checkbox
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.theme.NexioTheme

/**
 * 课表页的确认/选择类弹窗：删除课程、粘贴范围、调课冲突。
 * 从 `CourseScheduleApp.kt` 拆出。
 */

@Composable
internal fun DeleteWeekCourseDialog(
    show: Boolean,
    course: Course?,
    week: Int,
    viewModel: CourseViewModel,
    liquidGlassBackdrop: GlassBackdrop?,
    hapticFeedback: HapticFeedback,
    onDismiss: () -> Unit,
) {
    var deleteAllWeeks by remember(show) { mutableStateOf(false) }
    OverlayDialog(
        title = if (deleteAllWeeks) ChromeStr.deleteCourse() else ChromeStr.deleteThisWeekCourse(),
        summary = if (deleteAllWeeks) {
            ChromeStr.deleteAllSummary(course?.name)
        } else {
            ChromeStr.deleteWeekSummary(course?.name, week)
        },
        show = show,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismissRequest = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    state = if (deleteAllWeeks) ToggleableState.On else ToggleableState.Off,
                    onClick = {
                        deleteAllWeeks = !deleteAllWeeks
                    }
                )
                Spacer(modifier = Modifier.size(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ChromeStr.deleteAllWeeksLabel(),
                        style = NexioTheme.textStyles.body1,
                        color = NexioTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (deleteAllWeeks) ChromeStr.deleteAllWeeksDesc() else ChromeStr.deleteOnlyThisWeekDesc(week),
                        style = NexioTheme.textStyles.body2,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlatTextButton(
                    text = CommonStr.cancel(),
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                FlatTextButton(
                    text = CommonStr.delete(),
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        course?.let {
                            if (deleteAllWeeks) viewModel.deleteCourse(it.id)
                            else viewModel.deleteCourseForWeek(it.id, week)
                        }
                        onDismiss()
                    },
                    textColor = Color(0xFFF44336),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun PasteRangeDialog(
    show: Boolean,
    courseName: String,
    liquidGlassBackdrop: GlassBackdrop?,
    hapticFeedback: HapticFeedback,
    onPaste: (allWeeks: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    OverlayDialog(
        title = ChromeStr.pasteCourse(),
        summary = ChromeStr.pasteRangeSummary(courseName),
        show = show,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismissRequest = onDismiss
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlatTextButton(
                text = ChromeStr.allWeeks(),
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    onPaste(true)
                },
                modifier = Modifier.weight(1f)
            )
            FlatTextButton(
                text = ChromeStr.currentWeekOption(),
                textColor = NexioTheme.colorScheme.primary,
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    onPaste(false)
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
