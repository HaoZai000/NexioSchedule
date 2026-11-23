package com.haooz.chedule.ui.utils

import androidx.compose.ui.graphics.ImageBitmap

/**
 * `ImageBitmap ⇄ PNG 字节`，仅用于课表卡片快照落盘（唯一需跨进程保留位图处）。
 *
 * GraphicsLayer 录制与 ImageBitmap 都活不过进程，只有文件可留存；不复用 WallpaperBackend.encode（会覆盖用户壁纸）。
 * 失败返回 null，不抛。
 */
internal expect fun encodeImageBitmapPng(image: ImageBitmap): ByteArray?

internal expect fun decodeImageBitmapPng(bytes: ByteArray): ImageBitmap?
