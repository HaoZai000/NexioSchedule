package com.haooz.chedule.ui.web

import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebStorage
import com.haooz.chedule.data.util.ignoreFailure

actual fun clearWebLoginState(onDone: (Boolean) -> Unit) {
    Handler(Looper.getMainLooper()).post {
        val started = runCatching {
            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies { cleared ->
                ignoreFailure {
                    cookieManager.flush()
                    WebStorage.getInstance().deleteAllData()
                }
                onDone(cleared == true)
            }
        }.isSuccess
        if (!started) onDone(false)
    }
}