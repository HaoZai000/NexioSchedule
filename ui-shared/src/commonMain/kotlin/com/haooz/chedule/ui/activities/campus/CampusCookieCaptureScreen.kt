package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.data.campus.CampusWebLogin
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.ui.activities.eduimport.WebViewScreen
import com.haooz.chedule.ui.components.PageBlurBaseHeight
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.web.LocalWebHostFactory
import com.haooz.chedule.ui.web.WebHost
import com.haooz.chedule.ui.web.WebHostFactory
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Close
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurTopBar
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.CollapsibleTopAppBar
import com.haooz.nexioui.topappbar.rememberSharedScrollBehavior
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop

/** 打开内嵌网页让用户登录教务系统，点击「导入」后自动回填 Cookie。 */
internal data class CampusCookieCaptureRequest(
    val owner: String,
    val fieldKey: String,
    val fieldLabel: String,
    val entryUrl: String,
    val cookieUrl: String,
    val webLogin: CampusWebLogin? = null,
)

/** 路由没有参数通道：请求与捕获结果经这个会话对象带入带出。 */
internal object CampusCookieCaptureSession {
    var request: CampusCookieCaptureRequest? by mutableStateOf(null)
    var result: Pair<String, Pair<String, String>>? by mutableStateOf(null)

    fun clearRequest() {
        request = null
    }

    fun clearResult() {
        result = null
    }
}

internal fun normalizeEntryUrl(raw: String): String {
    val value = raw.trim()
    if (value.isEmpty()) return ""
    return if (value.startsWith("http://", ignoreCase = true) || value.startsWith("https://", ignoreCase = true)) {
        value
    } else {
        "https://$value"
    }
}

/** 从 URL 提取用于 Cookie 归属比较的主机名（小写、去 www、端口），用于判断当前页是否仍为教务同源。 */
internal fun hostOfUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return ""
    val noScheme = if (trimmed.contains("://")) trimmed.substringAfter("://") else trimmed
    val authority = noScheme.substringBefore('/').substringBefore('?').substringBefore('#')
    val host = if (authority.startsWith("[")) {
        val close = authority.indexOf(']')
        if (close >= 0) authority.substring(0, close + 1) else authority
    } else {
        authority.substringBefore(':')
    }
    return host.lowercase().removePrefix("www.")
}

/** 合并入口 URL 与当前页面的 Cookie；同名项以当前页面为准，避免打断点后当前页路径 Cookie 丢失旧 Cookie。 */
internal fun mergeCookieHeaders(currentPage: String?, entryUrl: String?): String? {
    val cookies = LinkedHashMap<String, String>()
    fun add(header: String?, takeOverExisting: Boolean) {
        if (header.isNullOrBlank()) return
        val seen = HashSet<String>()
        for (part in header.split(';')) {
            val entry = part.trim()
            if (entry.isEmpty()) continue
            val eq = entry.indexOf('=')
            if (eq <= 0) continue
            val name = entry.substring(0, eq).trim()
            if (name.isEmpty() || !seen.add(name)) continue
            if (takeOverExisting || !cookies.containsKey(name)) cookies[name] = entry
        }
    }
    add(entryUrl, takeOverExisting = false)
    add(currentPage, takeOverExisting = true)
    return cookies.values.takeIf { it.isNotEmpty() }?.joinToString("; ")
}

@Composable
internal fun CampusCookieCaptureScreen(
    request: CampusCookieCaptureRequest,
    onCaptured: (String) -> Unit,
    onClose: () -> Unit,
    webHostFactoryOverride: WebHostFactory? = null,
) {
    val colors = NexioTheme.colorScheme
    val webHostFactory = webHostFactoryOverride ?: LocalWebHostFactory.current
    val hapticFeedback = LocalHapticFeedback.current
    val webViewScrollBehavior = rememberSharedScrollBehavior()
    val webContentBackdrop = rememberLayerBackdrop()
    var host by remember(request) { mutableStateOf<WebHost?>(null) }
    var status by remember(request) { mutableStateOf<String?>(null) }
    var importing by remember(request) { mutableStateOf(false) }

    if (webHostFactory == null) {
        LaunchedEffect(request) { status = CampusStr.packCookieNoWeb() }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            IconButton(
                onClick = onClose,
                backdrop = webContentBackdrop,
                icon = NexioIcons.Close,
                iconTint = colors.onSurface,
                contentDescription = CommonStr.close(),
            )
            Text(
                text = CampusStr.packCookieNoWeb(),
                fontSize = 15.sp,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            )
        }
        return
    }

    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topBarHeightDp = with(LocalDensity.current) { webViewScrollBehavior.currentHeightPx.toDp() }
    val blurHeight = PageBlurBaseHeight + statusBarHeight

    Box(modifier = Modifier.fillMaxSize().background(colors.surface)) {
        WebViewScreen(
            schoolName = request.fieldLabel,
            resourceFolder = "",
            adapterId = "",
            importUrl = request.entryUrl,
            assetJsPath = null,
            singleWindowSignIn = request.webLogin != null,
            webContentBackdrop = webContentBackdrop,
            contentTopPadding = statusBarHeight + topBarHeightDp + 12.dp,
            onBack = onClose,
            onImportComplete = {},
            onTaskCompleted = {},
            onHostReady = { host = it },
            webHostFactory = webHostFactory,
            dockTitle = request.fieldLabel,
            dockSubtitle = status ?: request.webLogin?.guide?.resolve() ?: CampusStr.packCookieHint(),
            primaryActionText = CampusStr.packCookieImport(),
            primaryActionEnabled = !importing,
            onPrimaryAction = {
                val currentHost = host
                if (currentHost == null) {
                    status = CampusStr.packCookieNoWeb()
                } else if (!importing) {
                    importing = true
                    status = CampusStr.packCookieLoading()
                    fun completeImport(cookie: String?) {
                        importing = false
                        if (cookie.isNullOrBlank()) {
                            status = CampusStr.packCookieEmpty()
                        } else {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            onCaptured(cookie)
                        }
                    }
                    request.webLogin?.let { portal ->
                        // 用户须先抵达教务目录。门户、统一认证和其它页面都不能参与导入。
                        if (portal.accepts(currentHost.currentPageUrl().orEmpty())) {
                            currentHost.currentCookies(portal.target, ::completeImport)
                        } else {
                            importing = false
                            status = portal.guide.resolve()
                        }
                        return@WebViewScreen
                    }
                    // 登录后 Cookie 可能限定在当前页面路径（例如教务 JSESSIONID 的 /jsxsd），
                    // 初始入口 URL 的 Cookie 查询会漏掉子路径 Cookie。当前页与入口同源时合并两者；
                    // 当前页已跳到 SSO/其它域名时仍按入口 URL 读取，避免把其它站点 Cookie 混入。
                    val entryHost = hostOfUrl(request.cookieUrl)
                    val pageHost = currentHost.currentHostOrNull()?.lowercase()?.removePrefix("www.")
                    if (entryHost.isNotEmpty() && pageHost == entryHost) {
                        currentHost.currentCookies(null) { currentCookie ->
                            currentHost.currentCookies(request.cookieUrl) { entryCookie ->
                                completeImport(mergeCookieHeaders(currentCookie, entryCookie))
                            }
                        }
                    } else {
                        currentHost.currentCookies(request.cookieUrl) { entryCookie ->
                            completeImport(entryCookie)
                        }
                    }
                }
            },
        )

        ProgressiveBlurTopBar(
            backdrop = webContentBackdrop,
            height = blurHeight,
            blurAlpha = 0f,
        ) {
            CollapsibleTopAppBar(
                title = request.fieldLabel,
                showLargeTitle = false,
                showShadow = false,
                titleColor = colors.onSurface,
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                scrollBehavior = webViewScrollBehavior,
                contentPadding = {},
                startAction = { backdropAlpha, shadowAlpha ->
                    IconButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            onClose()
                        },
                        backdrop = webContentBackdrop,
                        icon = NexioIcons.Close,
                        iconTint = colors.onSurface.copy(alpha = 0.85f),
                        contentDescription = CommonStr.close(),
                        performHapticFeedback = false,
                        iconSize = 22.dp,
                        backdropAlpha = backdropAlpha,
                        shadowAlpha = shadowAlpha,
                    )
                },
                endAction = { backdropAlpha, shadowAlpha ->
                    CampusRefreshAction(
                        loading = false,
                        backdrop = webContentBackdrop,
                        backdropAlpha = backdropAlpha,
                        shadowAlpha = shadowAlpha,
                        contentDescription = CommonStr.update(),
                        onClick = { host?.reload() },
                    )
                },
            )
        }
    }
}
