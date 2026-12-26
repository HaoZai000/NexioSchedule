package com.haooz.chedule.ui.web

actual fun clearWebLoginState(onDone: (Boolean) -> Unit) {
    onDone(false)
}