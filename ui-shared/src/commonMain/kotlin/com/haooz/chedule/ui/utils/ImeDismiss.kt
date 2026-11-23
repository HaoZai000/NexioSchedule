package com.haooz.chedule.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/** 取「立刻收起软键盘」的动作：Compose controller 之外再叠平台实现，以清除 AndroidView 原生输入框的焦点。 */
@Composable
fun rememberImeDismiss(): () -> Unit {
    val keyboard = LocalSoftwareKeyboardController.current
    val dismissNative = rememberNativeImeDismiss()
    return remember(keyboard, dismissNative) {
        {
            keyboard?.hide()
            dismissNative()
        }
    }
}

/** 平台侧：清掉原生输入框的焦点并收起键盘。 */
@Composable
expect fun rememberNativeImeDismiss(): () -> Unit
