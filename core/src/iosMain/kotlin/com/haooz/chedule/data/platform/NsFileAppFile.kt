@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.haooz.chedule.data.platform
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.writeToFile

/**
 * [AppFile] 的 iOS 实现：包装 `NSFileManager`（无 `java.io.File`）。语义对齐 [FileAppFile]：
 * [writeBytes] 自动建父目录、[readBytes] 缺失抛异常、[resolve] 按 `/` 拼接。
 * [AppFiles.init] 的 `root` 用 [defaultDocumentsDir] 取 Documents —— 空间不足时系统会清空 Caches/tmp 等目录；
 * 落盘路径须逐字保持 `repo/index/school_index.pb` / `repo/schools/resources`，否则内置学校索引首启引导失效。
 */
class NsFileAppFile(private val filePath: String) : AppFile {

    override val path: String get() = filePath

    override fun exists(): Boolean =
        NSFileManager.defaultManager.fileExistsAtPath(filePath)

    override fun readBytes(): ByteArray =
        NSFileManager.defaultManager.contentsAtPath(filePath)?.toByteArray()
            ?: error("文件不存在或读取失败: $filePath")

    override fun writeBytes(bytes: ByteArray) {
        parentOf(filePath)?.let { createDirectory(it) }
        // atomically = true：先写临时文件再 rename，中途崩溃不会留半截内容（读到旧值或新值）
        if (!bytes.toNSData().writeToFile(filePath, atomically = true)) {
            error("文件写入失败: $filePath")
        }
    }

    override fun mkdirs() {
        createDirectory(filePath)
    }

    override fun delete(): Boolean =
        NSFileManager.defaultManager.removeItemAtPath(filePath, null)

    override fun resolve(relative: String): AppFile = NsFileAppFile("$filePath/$relative")

    override fun toString(): String = "NsFileAppFile($filePath)"
}

/**
 * 建目录（含父级）。已存在时静默成功（与 `File.mkdirs()` 一致）：
 * 返回 false 也不该抛，否则「反复写同一目录」的调用点会崩。
 */
private fun createDirectory(path: String) {
    NSFileManager.defaultManager.createDirectoryAtPath(
        path,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
}

/** 取父目录路径；已在根目录（无父级）时返回 null。 */
private fun parentOf(path: String): String? {
    val trimmed = path.trimEnd('/')
    val idx = trimmed.lastIndexOf('/')
    return if (idx > 0) trimmed.substring(0, idx) else null
}

/**
 * iOS 沙盒的 Documents 目录 —— 对应 Android 的 `context.filesDir`，用作 [AppFiles.init] 的 `root`。
 */
fun defaultDocumentsDir(): String =
    (NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
        .firstOrNull() as? String)
        ?: error("无法定位 Documents 目录")
