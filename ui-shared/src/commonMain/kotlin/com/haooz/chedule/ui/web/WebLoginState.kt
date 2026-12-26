package com.haooz.chedule.ui.web

/**
 * 清除内置 WebView 的全部网页登录状态（Cookie 与站点存储），用于历史残留 Cookie 导致
 * 会话异常时重来。与页面实例无关，可在任意界面调用；完成后在主线程回调是否成功。
 */
expect fun clearWebLoginState(onDone: (Boolean) -> Unit = {})