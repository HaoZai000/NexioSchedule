package com.haooz.chedule.ui.utils

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import com.haooz.nexioui.navstack.clipDuringTransition as nexiouiClipDuringTransition
import com.haooz.nexioui.navstack.clipScreenCorners as nexiouiClipScreenCorners

/**
 * 兼容层：[clipDuringTransition] / [clipScreenCorners] 已迁入 NexioUI
 * （[com.haooz.nexioui.navstack]），这里保留本应用的 internal 签名。
 *
 * 新代码请直接使用 `com.haooz.nexioui.navstack` 下的定义。
 */

/** @see com.haooz.nexioui.navstack.clipDuringTransition */
internal fun Modifier.clipDuringTransition(shape: Shape?, inFlight: () -> Boolean): Modifier =
    this.nexiouiClipDuringTransition(shape, inFlight)

/** @see com.haooz.nexioui.navstack.clipScreenCorners */
internal fun Modifier.clipScreenCorners(shape: Shape?): Modifier =
    this.nexiouiClipScreenCorners(shape)
