/** 小组件共用的绘制辅助：原先在 3 个 Provider 里各存一份，改这里即可全端生效。 */
package com.haooz.chedule.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.graphics.createBitmap

object WidgetCourseHelpers {

    /** 课程色条：宽 4dp、高 28dp 的胶囊位图，端头半径取半宽。 */
    fun createColorBarBitmap(context: Context, color: Int) = createBitmap(
        (4 * WidgetTextSizes.deviceDensity(context)).toInt().coerceAtLeast(1),
        (28 * WidgetTextSizes.deviceDensity(context)).toInt().coerceAtLeast(1)
    ).also { bitmap ->
        Canvas(bitmap).drawRoundRect(
            0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat(),
            bitmap.width / 2f, bitmap.width / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        )
    }
}
