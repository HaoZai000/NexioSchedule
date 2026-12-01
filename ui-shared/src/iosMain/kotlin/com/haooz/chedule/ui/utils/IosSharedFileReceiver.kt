@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.haooz.chedule.ui.utils

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.platform.toByteArray
import com.haooz.chedule.i18n.L
import com.haooz.chedule.ui.components.SharedFileIntent
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL

/**
 * iOS「外部分享文件」接收器：Swift `.onOpenURL` 写，[pending] 由 Compose 读。
 * 须用 `mutableStateOf` 存：Swift 调用不在组合作用域，普通字段更新不触发重组合；`version` 单调递增，同一 URL 再分享靠它触发 `LaunchedEffect` 重跑。
 */
object IosSharedFileReceiver {

    /** 待处理的外部分享；Swift `.onOpenURL` 写，Compose 读。 */
    var pending: SharedFileIntent? by mutableStateOf(null)
        private set

    private var counter: Int = 0

    /**
     * Swift 侧 `.onOpenURL` 入口。
     *
     * @param url 文件 URL（`file://...`）；传字符串而非 `NSURL`，避免 Foundation 类型进 Swift 签名。
     */
    fun onOpenURL(url: String) {
        if (url.isBlank()) return
        counter += 1
        pending = SharedFileIntent(url, counter)
        NexioLog.i("IosShare", "收到外部分享：$url（v$counter）")
    }

    /** 已取走该请求（`CourseScheduleApp` 的 `onShareIntentConsumed`）。 */
    fun clear() {
        pending = null
    }

    /**
     * 读该 URL 全部文本（`CourseScheduleApp` 的 `onReadSharedFileText`）。外部分享文件在沙箱外，
     * 须走 `startAccessingSecurityScopedResource()` 安全作用域，否则读到 null；失败时此处已提示，页面不重复报错。
     */
    fun readText(urlString: String): String? {
        val url = NSURL.URLWithString(urlString) ?: run {
            showToast(L("导入失败：无效的文件地址", "Import failed: invalid file URL", "匯入失敗：無效的檔案地址", "導入失敗：無效的檔案地址", "インポートに失敗しました：無効なファイル URL")())
            return null
        }
        val scoped = url.startAccessingSecurityScopedResource()
        try {
            val data = NSData.dataWithContentsOfURL(url)
            if (data == null) {
                showToast(L("导入失败：无法读取文件", "Import failed: cannot read the file", "匯入失敗：無法讀取檔案", "導入失敗：無法讀取檔案", "読み込みに失敗しました：ファイルを読み取れません")())
                return null
            }
            return data.toByteArray().decodeToString()
        } catch (e: Exception) {
            showToast(L("导入失败：%s", "Import failed: %s", "匯入失敗：%s", "導入失敗：%s", "インポートに失敗：%s")(e.message ?: ""))
            return null
        } finally {
            if (scoped) url.stopAccessingSecurityScopedResource()
        }
    }
}
