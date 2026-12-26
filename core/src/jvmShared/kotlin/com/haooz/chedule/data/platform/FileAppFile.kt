package com.haooz.chedule.data.platform

import java.io.File

/**
 * [AppFile] 的 Android / JVM 实现，直接包装 `java.io.File`。
 *
 * 行为与迁移前逐字一致（原代码就是 `File(context.filesDir, "…")` + `readBytes/writeBytes`），
 * 唯一新增的是 [writeBytes] 自动建父目录 —— 原来是在每个调用点手写
 * `parentFile?.mkdirs()`，收进来少一处遗漏机会。
 */
class FileAppFile(private val file: File) : AppFile {

    override val path: String get() = file.path

    override fun exists(): Boolean = file.exists()

    override fun readBytes(): ByteArray = file.readBytes()

    override fun writeBytes(bytes: ByteArray) {
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
    }

    override fun replaceBytes(bytes: ByteArray) {
        val parent = file.absoluteFile.parentFile
        parent?.mkdirs()
        val temp = File.createTempFile("campus-", ".tmp", parent)
        try {
            temp.writeBytes(bytes)
            java.nio.file.Files.move(
                temp.toPath(), file.toPath(),
                java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
            )
        } finally {
            temp.delete()
        }
    }

    override fun mkdirs() {
        file.mkdirs()
    }

    override fun delete(): Boolean = file.delete()

    override fun resolve(relative: String): AppFile = FileAppFile(File(file, relative))

    override fun toString(): String = "FileAppFile($path)"
}
