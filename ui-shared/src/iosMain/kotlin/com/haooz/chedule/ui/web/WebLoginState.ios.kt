@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.haooz.chedule.ui.web

import platform.Foundation.NSDate
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.WebKit.WKWebsiteDataStore
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

actual fun clearWebLoginState(onDone: (Boolean) -> Unit) {
    WKWebsiteDataStore.defaultDataStore().removeDataOfTypes(
        WKWebsiteDataStore.allWebsiteDataTypes(),
        NSDate.dateWithTimeIntervalSince1970(0.0),
    ) {
        dispatch_async(dispatch_get_main_queue()) { onDone(true) }
    }
}
