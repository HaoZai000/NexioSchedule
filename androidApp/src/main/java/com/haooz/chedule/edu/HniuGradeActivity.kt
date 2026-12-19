package com.haooz.chedule.edu

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import android.os.Handler
import android.os.Looper

/** Private HNIU_01 screen. The system browser profile is never used as a fallback. */
class HniuGradeActivity : Activity() {
    private var browser: WebView? = null
    private var profile: String? = null
    private val cleanup by lazy { HniuProfileRecovery.manager(this) }
    private val handler = Handler(Looper.getMainLooper())
    private val expire = Runnable { release(); finish() }
    private val client = checkNotNull(HniuQueryClient.create("HNIU", "HNIU_01"))

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
        setContentView(root)
        val info = TextView(this).apply {
            text = "从大厅进入教务系统 → 课程成绩查询。先填预期学期并准备，再在网页选同一学期点查询，完成后点核对。仅核对空表。"
            isSaveEnabled = false
        }
        val row = LinearLayout(this)
        val term = EditText(this).apply {
            hint = "2026-2027-2"
            isSingleLine = true
            isSaveEnabled = false
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        val prepare = Button(this).apply { text = "准备" }
        val read = Button(this).apply { text = "核对" }
        row.addView(term, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(prepare)
        row.addView(read)
        root.addView(info)
        root.addView(row)
        val web = WebView(this)
        browser = web
        if (!runCatching {
                check(WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE))
                val name = cleanup.acquire()
                profile = name
                WebViewCompat.setProfile(web, name)
            }.isSuccess) {
            row.visibility = View.GONE
            info.text = "无法创建独立浏览配置，请检查存储空间和系统 WebView。"
            return
        }
        web.webViewClient = client
        web.isSaveEnabled = false
        web.settings.apply {
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_NO_CACHE
            javaScriptCanOpenWindowsAutomatically = false
            javaScriptEnabled = true
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
        }
        web.setDownloadListener { _, _, _, _, _ -> }
        root.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        client.message = { info.text = it }
        term.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: android.text.Editable?) = client.resetRound()
        })
        prepare.setOnClickListener { client.prepare(web, term.text.toString().trim()) }
        read.setOnClickListener { client.verify(web) }
        // Pinned HNIU_01 adapter SSO entry, never a direct grade request.
        web.loadUrl("https://authserver.hniu.cn/authserver/login?service=https%3A%2F%2Fehall.hniu.cn%3A443%2Flogin%3Fservice%3Dhttps%3A%2F%2Fehall.hniu.cn%2Fnew%2Findex.html%3Fbrowser%3Dno%25EF%25BC%2589#StudentAffairsA")
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(expire)
        browser?.onResume()
        client.foreground = true
    }

    override fun onPause() {
        client.foreground = false
        client.resetRound()
        browser?.onPause()
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        if (isFinishing || isChangingConfigurations) release()
        else handler.postDelayed(expire, 45000)
    }

    override fun onDestroy() {
        handler.removeCallbacks(expire)
        release()
        super.onDestroy()
    }

    private fun release() {
        val web = browser ?: return
        browser = null
        client.dispose()
        (web.parent as? android.view.ViewGroup)?.removeView(web)
        web.stopLoading()
        web.destroy()
        profile?.let(cleanup::release)
        profile = null
    }
}
