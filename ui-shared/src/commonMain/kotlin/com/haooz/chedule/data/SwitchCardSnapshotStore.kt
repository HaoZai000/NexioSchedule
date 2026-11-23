package com.haooz.chedule.data

import androidx.compose.ui.graphics.ImageBitmap
import com.haooz.chedule.data.platform.AppFiles
import com.haooz.chedule.ui.utils.decodeImageBitmapPng
import com.haooz.chedule.ui.utils.encodeImageBitmapPng

/**
 * 「切换课表」卡片快照落盘存储。
 * `GraphicsLayer.record{}` 与 `ImageBitmap` 均无法跨进程存活，仅文件可从下次启动读回，故落盘。
 * 生命周期：保留至下次退出切换课表页，退出覆盖写、进入只读；首帧形变复用上次快照再接真实内容。
 * 文件名是数据兼容契约。
 */
object SwitchCardSnapshotStore {

    /** 快照落盘文件名，数据兼容契约。 */
    const val FILE_NAME = "switch_card_snapshot.png"

    /** 读回上次退出固化的卡片快照；没有/读失败/未初始化都返回 null。 */
    suspend fun load(): ImageBitmap? {
        if (!AppFiles.isReady) return null
        return try {
            val file = AppFiles.root.resolve(FILE_NAME)
            if (!file.exists()) return null
            val bytes = file.readBytes()
            if (bytes.isEmpty()) return null
            decodeImageBitmapPng(bytes)
        } catch (_: Exception) {
            null
        }
    }

    /** 覆盖写入卡片快照，成功返回 true。编码/落盘失败都不抛。 */
    suspend fun save(image: ImageBitmap): Boolean {
        if (!AppFiles.isReady) return false
        val bytes = encodeImageBitmapPng(image) ?: return false
        return try {
            AppFiles.root.resolve(FILE_NAME).writeBytes(bytes)
            true
        } catch (_: Exception) {
            false
        }
    }
}
