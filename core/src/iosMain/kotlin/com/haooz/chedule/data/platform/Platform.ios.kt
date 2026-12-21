package com.haooz.chedule.data.platform
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFDataGetBytePtr
import platform.CoreFoundation.CFDataGetLength
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringCreateWithCString
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFStringEncodingUTF8
import platform.Foundation.NSString
import platform.Foundation.dataUsingEncoding
import platform.Foundation.NSUUID
import platform.Foundation.create
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGColorSpaceCreateDeviceRGB
import platform.CoreGraphics.CGColorSpaceRelease
import platform.CoreGraphics.CGContextDrawImage
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGImageGetHeight
import platform.CoreGraphics.CGImageGetWidth
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.kCGBitmapByteOrder32Big
import platform.UIKit.UIImage
import platform.posix.size_tVar


// sysctl 系列已从 Apple 平台库移除且直接绑头文件会被弃用标注滤掉，
// 由自定义 cinterop 的 static inline 包装（apple-sysctl.def）暴露
import applesysctl.nexio_sysctlbyname

/**
 * iOS 实现：用 `sysctl` 读机型与系统版本。不走 `UIDevice`——它在主线程、统计上报跑在 IO 线程，
 * 且裁剪后的 native target 也要能编；纯 posix 读取，线程安全。
 * - `hw.machine` → 机型标识（对应 Android `Build.MODEL`）
 * - `kern.osproductversion` → 系统版本（对应 `Build.VERSION.RELEASE`）
 * `brand` / `manufacturer` 恒为 "Apple"，`sdkLevel` 恒为 0（Android `Build.VERSION.SDK_INT` 语义）。
 */
@OptIn(ExperimentalForeignApi::class)
private fun sysctlString(name: String): String? = memScoped {
    val size = alloc<size_tVar>()
    if (nexio_sysctlbyname(name, null, size.ptr) != 0) return null
    if (size.value == 0uL) return null
    val buffer = allocArray<ByteVar>(size.value.toInt())
    if (nexio_sysctlbyname(name, buffer, size.ptr) != 0) return null
    buffer.toKString().takeIf { it.isNotBlank() }
}

actual fun currentDeviceInfo(): DeviceInfo = DeviceInfo(
    model = sysctlString("hw.machine") ?: "unknown",
    brand = "Apple",
    manufacturer = "Apple",
    osVersion = sysctlString("kern.osproductversion") ?: "unknown",
    sdkLevel = currentSdkLevel(),
)

actual fun currentSdkLevel(): Int = 0

/**
 * Keychain 中保存的随机 UUID。
 *
 * iOS 的 `identifierForVendor` 在删光同厂商应用后会重置，无法跨卸载重装；
 * Keychain 条目默认在卸载后保留，因此首次生成后写入 Keychain，之后直接复用。
 * `AfterFirstUnlockThisDeviceOnly` 不随 iCloud 备份迁移到新设备。
 */
@OptIn(ExperimentalForeignApi::class)
actual fun stableDeviceId(): String {
    val service = "icu.nexioschedule.device"
    val account = "device-id"

    val cfService = CFStringCreateWithCString(kCFAllocatorDefault, service, kCFStringEncodingUTF8)
    val cfAccount = CFStringCreateWithCString(kCFAllocatorDefault, account, kCFStringEncodingUTF8)
    val query = CFDictionaryCreateMutable(kCFAllocatorDefault, 0, null, null)
    if (cfService == null || cfAccount == null || query == null) return ""
    try {
        CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(query, kSecAttrService, cfService)
        CFDictionaryAddValue(query, kSecAttrAccount, cfAccount)
        CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
        CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)
        val existing = memScoped {
            val result = alloc<CFTypeRefVar>()
            if (SecItemCopyMatching(query, result.ptr) == errSecSuccess) {
                val data = result.value as CFDataRef
                val length = CFDataGetLength(data).toInt()
                val bytes = CFDataGetBytePtr(data)
                val text = if (length > 0 && bytes != null) {
                    bytes.reinterpret<ByteVar>().readBytes(length).decodeToString()
                } else {
                    null
                }
                data?.let { CFRelease(it) }
                text
            } else {
                null
            }
        }
        if (!existing.isNullOrBlank()) return existing
    } finally {
        cfService?.let { CFRelease(it) }
        cfAccount?.let { CFRelease(it) }
        query?.let { CFRelease(it) }
    }

    val id = NSUUID().UUIDString
    val bytes = id.encodeToByteArray()
    val cfId = bytes.usePinned { pinned ->
        CFDataCreate(kCFAllocatorDefault, pinned.addressOf(0).reinterpret(), bytes.size.toLong())
    }
    val addService = CFStringCreateWithCString(kCFAllocatorDefault, service, kCFStringEncodingUTF8)
    val addAccount = CFStringCreateWithCString(kCFAllocatorDefault, account, kCFStringEncodingUTF8)
    val addQuery = CFDictionaryCreateMutable(kCFAllocatorDefault, 0, null, null)
    if (addService == null || addAccount == null || addQuery == null) return id
    try {
        CFDictionaryAddValue(addQuery, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(addQuery, kSecAttrService, addService)
        CFDictionaryAddValue(addQuery, kSecAttrAccount, addAccount)
        CFDictionaryAddValue(addQuery, kSecValueData, cfId)
        CFDictionaryAddValue(
            addQuery,
            kSecAttrAccessible,
            kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
        )
        SecItemAdd(addQuery, null)
    } finally {
        addService?.let { CFRelease(it) }
        addAccount?.let { CFRelease(it) }
        cfId?.let { CFRelease(it) }
        addQuery?.let { CFRelease(it) }
    }
    return id
}

@OptIn(ExperimentalForeignApi::class)
private fun nsStringEncoding(charset: String): ULong = when (charset.lowercase()) {
    "gbk", "gb2312", "gb18030" -> 0x80000632uL // CFStringEncodingGB_18030_2000 bridged to NSStringEncoding
    else -> 4uL // NSUTF8StringEncoding
}

actual fun decodeBytesWithCharset(bytes: ByteArray, charset: String): String {
    val enc = nsStringEncoding(charset)
    val text = NSString.create(data = bytes.toNSData(), encoding = enc)?.toString()
    return text ?: bytes.decodeToString()
}

actual fun encodeStringWithCharset(text: String, charset: String): ByteArray {
    val data = NSString.create(string = text).dataUsingEncoding(nsStringEncoding(charset))
    return data?.toByteArray() ?: text.encodeToByteArray()
}

/** iOS 侧走 UIImage（系统支持 JPEG/PNG 等格式），再画进 RGBA8888 位图上下文读回 ARGB 像素。 */
@OptIn(ExperimentalForeignApi::class)
internal actual fun decodePlatformImage(bytes: ByteArray): PlatformImage? {
    if (bytes.isEmpty()) return null
    val data = bytes.toNSData()
    val image = UIImage.imageWithData(data) ?: UIImage(data = data) ?: return null
    val cgImage = image.CGImage ?: return null
    val width = CGImageGetWidth(cgImage).toInt()
    val height = CGImageGetHeight(cgImage).toInt()
    if (width <= 0 || height <= 0 || width.toLong() * height > 4_000_000L) return null
    val colorSpace = CGColorSpaceCreateDeviceRGB() ?: return null
    val buffer = ByteArray(width * height * 4)
    val ok = buffer.usePinned { pinned ->
        val context = CGBitmapContextCreate(
            pinned.addressOf(0),
            width.toULong(),
            height.toULong(),
            8u,
            (width * 4).toULong(),
            colorSpace,
            CGImageAlphaInfo.kCGImageAlphaPremultipliedLast.value or kCGBitmapByteOrder32Big,
        )
        if (context == null) {
            false
        } else {
            CGContextDrawImage(context, CGRectMake(0.0, 0.0, width.toDouble(), height.toDouble()), cgImage)
            CGContextRelease(context)
            true
        }
    }
    CGColorSpaceRelease(colorSpace)
    if (!ok) return null
    val pixels = IntArray(width * height)
    for (i in pixels.indices) {
        val r = buffer[i * 4].toInt() and 0xFF
        val g = buffer[i * 4 + 1].toInt() and 0xFF
        val b = buffer[i * 4 + 2].toInt() and 0xFF
        val a = buffer[i * 4 + 3].toInt() and 0xFF
        pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
    }
    return PlatformImage(width, height, pixels)
}
