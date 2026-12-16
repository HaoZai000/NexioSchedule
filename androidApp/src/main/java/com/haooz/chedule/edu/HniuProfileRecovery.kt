package com.haooz.chedule.edu

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewFeature
import java.io.File

internal object HniuProfileRecovery {
    private fun directory(context: Context) = File(context.noBackupFilesDir, "hniu-grade-pending")

    fun manager(context: Context) = HniuProfileCleanup(directory(context)) { name ->
        val store = ProfileStore.getInstance()
        name !in store.allProfileNames || store.deleteProfile(name)
    }

    fun schedule(application: Application) {
        if (directory(application).list()?.isNotEmpty() != true) return
        val processName = if (Build.VERSION.SDK_INT >= 28) Application.getProcessName()
        else application.getSystemService(ActivityManager::class.java)?.runningAppProcesses
            ?.firstOrNull { it.pid == Process.myPid() }?.processName
        if (processName != application.packageName) return
        Handler(Looper.getMainLooper()).post {
            runCatching {
                if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) manager(application).retry()
            }
        }
    }
}
