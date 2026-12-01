package com.haooz.chedule.i18n

/** 语言切换后通知原生宿主刷新不经过 Compose 的展示（如 iOS 小组件快照）。 */
internal expect fun refreshNativeWidgetsAfterLanguageChange()
