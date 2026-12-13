package com.haooz.chedule.ui.utils

import androidx.compose.ui.Modifier
import com.haooz.nexioui.navstack.skipDrawWhen as nexiouiSkipDrawWhen

/**
 * 兼容层：可见性 / 冻结信号与 [Modifier.skipDrawWhen] 已迁入 NexioUI
 * （[com.haooz.nexioui.navstack]），这里的实例与库内是同一个。
 *
 * 新代码请直接使用 `com.haooz.nexioui.navstack` 下的定义。
 */

/** @see com.haooz.nexioui.navstack.LocalPageVisible */
val LocalPageVisible = com.haooz.nexioui.navstack.LocalPageVisible

/** @see com.haooz.nexioui.navstack.LocalContentFrozen */
val LocalContentFrozen = com.haooz.nexioui.navstack.LocalContentFrozen

/** @see com.haooz.nexioui.navstack.skipDrawWhen */
fun Modifier.skipDrawWhen(paused: () -> Boolean): Modifier = this.nexiouiSkipDrawWhen(paused)
