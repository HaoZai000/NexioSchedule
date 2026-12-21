package com.haooz.chedule.ui.web

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.http.SslError
import android.webkit.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.haooz.chedule.data.campus.CampusCookieCapturePolicy.Companion.httpsOrigin
import com.haooz.chedule.i18n.AndroidMiscStr
import com.haooz.chedule.ui.components.text.material.Text

private const val PROFILE = "nexio-school-portal-login"

/** Dedicated auth WebView: no JS interface, logged requests, injected code, proxy or TLS exceptions. */
@SuppressLint("SetJavaScriptEnabled", "RequiresFeature")
@Composable
internal fun rememberPortalLoginHost(config: WebHostConfig, events: WebHostEvents): WebHost {
    val context = LocalContext.current
    val callbacks by rememberUpdatedState(events)
    val latestConfig by rememberUpdatedState(config)
    var visibleOrigin by remember { mutableStateOf<String?>(null) }
    val view = remember {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) null else runCatching {
            val profiles = ProfileStore.getInstance()
            // A process killed mid-login may have left this single-purpose profile on disk.
            if (PROFILE in profiles.allProfileNames) check(profiles.deleteProfile(PROFILE))
            WebView(context).also {
                WebViewCompat.setProfile(it, PROFILE)
                it.settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    setSupportMultipleWindows(false)
                }
            }
        }.getOrNull()
    }
    var committed by remember(view) { mutableStateOf<String?>(null) }
    var failed by remember(view) { mutableStateOf(false) }
    DisposableEffect(view) {
        if (view == null) return@DisposableEffect onDispose {}
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean =
                httpsOrigin(r.url.toString()) == null
            override fun onPageStarted(v: WebView, url: String, icon: Bitmap?) {
                committed = null
                failed = false
                visibleOrigin = httpsOrigin(url)
            }
            override fun onPageCommitVisible(v: WebView, url: String) {
                committed = if (!failed && v.url == url) httpsOrigin(url) else null
            }
            override fun onReceivedSslError(v: WebView, h: SslErrorHandler, e: SslError) {
                failed = true
                committed = null
                h.cancel()
            }
            override fun onReceivedError(v: WebView, r: WebResourceRequest, e: WebResourceError) {
                if (r.isForMainFrame) { failed = true; committed = null }
            }
            override fun onReceivedHttpError(v: WebView, r: WebResourceRequest, e: WebResourceResponse) {
                if (r.isForMainFrame) { failed = true; committed = null }
            }
        }
        view.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(v: WebView, progress: Int) { callbacks.onProgress(progress / 100f) }
        }
        onDispose {
            committed = null
            view.stopLoading()
            view.destroy()
            runCatching { ProfileStore.getInstance().deleteProfile(PROFILE) }
        }
    }
    LaunchedEffect(view, config.importUrl) {
        config.importUrl?.takeIf { httpsOrigin(it) != null }?.let { view?.loadUrl(it) }
    }
    return remember(view) {
        object : WebHost {
            @Composable override fun Content(modifier: Modifier) {
                Column(modifier.padding(top = latestConfig.contentTopPadding, bottom = 80.dp)) {
                    if (view == null) {
                        Text(AndroidMiscStr.packCookieProfileUnsupported())
                    } else {
                        // Native, not page-provided. Never display query strings or SSO tickets.
                        Text(visibleOrigin.orEmpty())
                        AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
                    }
                }
            }
            override fun reload() { view?.reload() }
            override fun canGoBack() = view?.canGoBack() == true
            override fun goBack() { view?.goBack() }
            override fun currentHostOrNull() = httpsOrigin(view?.url)?.removePrefix("https://")
            override fun evaluateJavascript(js: String) = Unit
            override fun setImportTableId(tableId: String) = Unit
            override fun currentCookies(url: String?, onResult: (String?) -> Unit) {
                val target = httpsOrigin(url)
                // Read synchronously on the UI thread only *after* a committed target-origin document.
                val value = if (view != null && url != null && target != null && !failed &&
                    committed == target && httpsOrigin(view.url) == target) {
                    WebViewCompat.getProfile(view).cookieManager.getCookie(url)
                } else null
                onResult(value)
            }
        }
    }
}
