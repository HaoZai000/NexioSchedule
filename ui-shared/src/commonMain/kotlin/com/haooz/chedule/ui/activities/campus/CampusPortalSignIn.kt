package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.campus.CampusPack
import com.haooz.chedule.data.campus.CampusPackRepository
import com.haooz.chedule.data.campus.CampusPackRuntime
import com.haooz.chedule.data.campus.CampusPackStore
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.web.WebHost
import com.haooz.chedule.ui.web.WebHostConfig
import com.haooz.chedule.ui.web.WebHostEvents
import com.haooz.chedule.ui.web.WebHostFactory
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.theme.NexioTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException

/** 只导航校方页面的公开选项，不读取账号、口令或认证票据。学校负责扫码授权和单点登录。 */
internal fun portalNavigationScript(pack: CampusPack, autoOpen: Boolean, autoMenu: Boolean): String {
    val portal = requireNotNull(pack.weComPortal)
    val target = requireNotNull(pack.webSessionUrl)
    // 三个地址在清单解析阶段均限定为无参数的 HTTPS 地址。
    return """
        (() => {
          const page = location.origin + location.pathname;
          if (document.readyState === 'loading') return 'loading';
          const visible = el => el && el.getClientRects().length && getComputedStyle(el).visibility !== 'hidden';
          if (page === '${portal.authPage}') {
            if (document.readyState !== 'complete') return 'loading';
            const tab = document.getElementById('qywx');
            if (visible(tab) && tab.textContent.trim() === '企业微信登录' &&
                !visible(document.getElementById('qywx_pane')) && !tab.dataset.nexioSelected) {
              tab.dataset.nexioSelected = '1';
              tab.click();
            }
            return 'auth';
          }
          if (location.origin + '/' === '${portal.entry}') {
            const titles = ['教务系统', '本科教务系统', '本科生教务系统', '教学管理信息服务平台'];
            const label = el => (el.textContent || '').replace(/\s+/g, '');
            const isService = el => titles.includes(label(el)) ||
                titles.includes(el.getAttribute('title')) || titles.includes(el.getAttribute('aria-label'));
            // 只记录教务卡片的点击时间，图标和换行的文字都算。手动点击与自动进入共用一份提示。
            if (!window.__nexioAcademic) {
              window.__nexioAcademic = { clicked: 0 };
              document.addEventListener('click', event => {
                for (let el = event.target; el && el !== document.body; el = el.parentElement) {
                  if (isService(el)) {
                    window.__nexioAcademic.clicked = Date.now();
                    break;
                  }
                }
              }, true);
            }
            const state = window.__nexioAcademic;
            if (state.clicked) return Date.now() - state.clicked < 10000 ? 'opening' : 'stalled';
            if (!$autoOpen || document.readyState !== 'complete') return 'portal';
            const nodes = Array.from(document.querySelectorAll('a,button,[role="button"],span,div,p,li,h3,h4,em,[title],[aria-label]'));
            const leaves = test => {
              const matches = nodes.filter(el => test(el) && visible(el));
              return matches.filter(el => !matches.some(other => el !== other && el.contains(other)));
            };
            const services = leaves(isService);
            if (services.length === 0 && $autoMenu) {
              const menu = leaves(el => label(el) === '业务系统');
              if (menu.length === 1) {
                menu[0].click();
                return 'menu';
              }
            }
            if (services.length !== 1) return 'portal';
            state.clicked = Date.now();
            services[0].click();
            return 'opening';
          }
          if (page.startsWith('$target')) {
            if (Array.from(document.querySelectorAll('input[type="password"]')).some(visible)) return 'password';
            if (document.readyState !== 'complete' || /\/xtgl\/login/i.test(location.pathname)) return 'loading';
            return 'academic';
          }
          return 'other';
        })()
    """.trimIndent()
}

private suspend fun WebHost.pageState(script: String): String? {
    val result = CompletableDeferred<String?>()
    evaluateJavascriptWithResult(script) { result.complete(it?.trim('"')) }
    return withTimeoutOrNull(2500) { result.await() }
}

private suspend fun WebHost.academicCookie(target: String): String? {
    // 仅按教务 URL 读取，避免跳转期间从当前页拿到门户、企业微信或零信任网关的会话。
    val result = CompletableDeferred<String?>()
    currentCookies(target) { result.complete(it) }
    return withTimeoutOrNull(2500) { result.await() }
}

@Composable
internal fun CampusPortalSignIn(
    pack: CampusPack,
    factory: WebHostFactory,
    onClose: () -> Unit,
    onSuccess: () -> Unit,
) {
    val portal = requireNotNull(pack.weComPortal)
    val target = requireNotNull(pack.webSessionUrl)
    var attempt by remember(pack.id) { mutableIntStateOf(0) }
    val colors = NexioTheme.colorScheme
    key(attempt) {
        var status by remember { mutableStateOf(CampusStr.portalLoading()) }
        var opening by remember { mutableStateOf(true) }
        val host = factory(
            WebHostConfig(
                importUrl = portal.entry, assetJsPath = null, resourceFolder = "",
                isDesktopMode = true, contentTopPadding = 0.dp, singleWindowSignIn = true,
            ),
            WebHostEvents(),
        )
        LaunchedEffect(host, pack.id) {
            val trusted = setOf(portal.entry, portal.authPage, target).map(::hostOfUrl)
            var autoOpen = attempt == 0
            var autoMenu = autoOpen
            var lastInvalid: String? = null
            val runtime = CampusPackRuntime()
            while (isActive) {
                delay(600)
                val domain = host.currentHostOrNull() ?: continue
                if (domain !in trusted) {
                    // 校外可能先经过学校网关，让用户直接完成该页面的授权。
                    opening = false
                    status = CampusStr.portalGateway()
                    continue
                }
                val phase = host.pageState(portalNavigationScript(pack, autoOpen, autoMenu))
                opening = phase == "password" || (phase == "loading" && domain != hostOfUrl(portal.entry))
                when (phase) {
                    "auth" -> status = CampusStr.portalSignInHint()
                    "menu" -> {
                        autoMenu = false
                        status = CampusStr.portalFindingService()
                    }
                    "portal" -> status = CampusStr.portalOpenService()
                    "opening", "stalled" -> {
                        autoOpen = false
                        status = if (phase == "opening") CampusStr.portalRedirecting() else CampusStr.portalStalled()
                    }
                    "password" -> status = CampusStr.portalWrongPage()
                    "loading" -> if (domain == hostOfUrl(target)) status = CampusStr.portalRedirecting()
                    "other" -> status = CampusStr.portalGateway()
                    "academic" -> {
                        val cookie = host.academicCookie(target)
                        if (cookie.isNullOrBlank() || cookie == lastInvalid) {
                            status = CampusStr.portalUnavailable()
                            continue
                        }
                        status = CampusStr.portalChecking()
                        try {
                            val credentials = CampusPackStore.resolve(pack, emptyMap(), mapOf("cookie" to cookie))
                            val checked = withContext(ioDispatcher) { runtime.testLogin(pack, credentials) }
                            if (CampusPackRepository.shared.selectedPackId() != pack.id) return@LaunchedEffect
                            CampusPackStore.save(pack.id, checked)
                            onSuccess()
                            return@LaunchedEffect
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            lastInvalid = cookie
                            status = CampusStr.portalUnavailable()
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxSize().background(colors.surface).windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FlatTextButton(text = CommonStr.close(), onClick = onClose)
                Text(
                    text = CampusStr.portalSignIn(), modifier = Modifier.weight(1f),
                    style = NexioTheme.textStyles.headline1, color = colors.onSurface,
                )
                FlatTextButton(text = CampusStr.portalRetry(), onClick = { attempt++ })
            }
            Text(
                text = status, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = NexioTheme.textStyles.body2, color = colors.onSurfaceVariantSummary,
            )
            Box(Modifier.fillMaxWidth().weight(1f)) {
                host.Content(Modifier.fillMaxSize())
                if (opening) Box(Modifier.fillMaxSize().background(colors.surface))
            }
        }
    }
}
