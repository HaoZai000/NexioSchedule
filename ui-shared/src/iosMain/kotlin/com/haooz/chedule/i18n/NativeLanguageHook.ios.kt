package com.haooz.chedule.i18n

import com.haooz.chedule.data.IosWidgetSnapshot

internal actual fun refreshNativeWidgetsAfterLanguageChange() {
    IosWidgetSnapshot.refresh()
}
