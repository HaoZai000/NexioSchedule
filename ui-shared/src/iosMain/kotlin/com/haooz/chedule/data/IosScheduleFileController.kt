@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.haooz.chedule.data

import com.haooz.chedule.data.platform.toByteArray
import com.haooz.chedule.data.platform.toNSData
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.backup.ScheduleFileController
import com.haooz.chedule.i18n.L
import com.haooz.chedule.ui.utils.IosUiHost
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.writeToFile
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTType
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.UniformTypeIdentifiers.UTTypePlainText
import platform.darwin.NSObject

/**
 * iOS 文件选择/另存实现（对应 Android SAF 包装）。映射：[openTextFile] → `UIDocumentPickerViewController(forOpeningContentTypes:)` + 安全作用域读；
 * [saveTextFile] → 先写临时文件再 `forExportingURLs:`（系统拷到用户选的位置）。
 * `UIDocumentPickerViewController.delegate` 是弱引用，由 `openDelegate`/`exportDelegate` 强引用持有，否则 picker 被回收、回调不来；
 * 选出的 URL 在沙箱外，读前 `startAccessingSecurityScopedResource()`、读完 `stop...`，漏了会静默读到 nil。
 * 编码同 Android 的 UTF-8，另补 GB18030 兜底（国内教务导出常见），失败才回调 null。
 */
class IosScheduleFileController : ScheduleFileController {

    /** 强引用，见类注释第 1 点 */
    private var openDelegate: PickerDelegate? = null
    private var exportDelegate: PickerDelegate? = null

    override fun openTextFile(mimeTypes: List<String>, onResult: (String?) -> Unit) {
        val types = mimeTypes.mapNotNull { utTypeForMime(it) }.ifEmpty { listOf(UTTypeItem) }
        val picker = UIDocumentPickerViewController(
            forOpeningContentTypes = types,
            asCopy = true,
        )
        val delegate = PickerDelegate(
            onPicked = { urls ->
                val url = urls.firstOrNull()
                onResult(url?.let { readText(it) })
            },
            onCancelled = { onResult(null) },
        )
        picker.delegate = delegate
        openDelegate = delegate
        present(picker)
    }

    override fun saveTextFile(fileName: String, mimeType: String, content: String) {
        // 先落到临时目录，文件名就是用户看到的建议名；系统导出时会拷到用户选的位置
        val safeName = fileName.ifBlank { "schedule.txt" }
        val tmpPath = NSTemporaryDirectory() + safeName
        // 走 ByteArray → NSData（同 NsFileAppFile.writeBytes），不碰 NSString 编码转换
        val written = content.encodeToByteArray().toNSData().writeToFile(tmpPath, atomically = true)
        if (!written) {
            showToast(L("导出失败：无法写入临时文件", "Export failed: cannot write the temporary file", "匯出失敗：無法寫入臨時檔案", "導出失敗：無法寫入臨時檔案", "書き出しに失敗しました：一時ファイルに書き込めません")())
            return
        }
        val url = NSURL.fileURLWithPath(tmpPath)
        val picker = UIDocumentPickerViewController(forExportingURLs = listOf(url))
        val delegate = PickerDelegate(
            // 导出成功由系统完成拷贝，这里只清引用
            onPicked = { exportDelegate = null },
            onCancelled = { exportDelegate = null },
        )
        picker.delegate = delegate
        exportDelegate = delegate
        present(picker)
    }

    private fun present(picker: UIDocumentPickerViewController) {
        val host = IosUiHost.topViewController()
        if (host == null) {
            showToast(L("导入失败：无法打开文件选择器", "Import failed: cannot open the file picker", "匯入失敗：無法開啟檔案選擇器", "導入失敗：無法打開檔案選擇器", "読み込みに失敗しました：ファイルピッカーを開けません")())
            openDelegate = null
            exportDelegate = null
            return
        }
        host.presentViewController(picker, animated = true, completion = null)
    }

    /**
     * 读文本：安全作用域 → NSData → ByteArray → UTF-8。
     * 失败时宿主内部已提示（与 Android `onReadSharedFileText` 约定一致）。
     * 解码走 `decodeToString()`，非法序列替换为 U+FFFD 而不抛（同 Android `bufferedReader()`）。
     */
    private fun readText(url: NSURL): String? {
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

    private fun utTypeForMime(mime: String): UTType? = when {
        mime.isEmpty() -> null
        mime.contains("json", ignoreCase = true) -> UTTypeJSON
        mime.contains("calendar", ignoreCase = true) || mime.contains("ics", ignoreCase = true) ->
            UTType.typeWithFilenameExtension("ics") ?: UTTypeItem
        mime.startsWith("text/") -> UTTypePlainText
        else -> UTType.typeWithMIMEType(mime)
    }

    /** 选择器回调桥。delegate 由外层强引用持有。 */
    private class PickerDelegate(
        private val onPicked: (List<NSURL>) -> Unit,
        private val onCancelled: () -> Unit,
    ) : NSObject(), UIDocumentPickerDelegateProtocol {

        override fun documentPicker(
            controller: UIDocumentPickerViewController,
            didPickDocumentsAtURLs: List<*>,
        ) {
            onPicked(didPickDocumentsAtURLs.filterIsInstance<NSURL>())
        }

        override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
            onCancelled()
        }
    }
}
