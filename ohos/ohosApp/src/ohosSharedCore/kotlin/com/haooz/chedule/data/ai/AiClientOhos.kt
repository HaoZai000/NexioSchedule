@file:OptIn(
    ExperimentalForeignApi::class,
    ExperimentalEncodingApi::class,
    ExperimentalNativeApi::class,
)

package com.haooz.chedule.data.ai

import kotlinx.cinterop.CPointer
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlin.experimental.ExperimentalNativeApi
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.native.ref.createCleaner
import nexio.nexio_ai_decrypt
import nexio.nexio_ai_encrypt
import nexio.nexio_ai_session_create
import nexio.nexio_ai_session_destroy
import nexio.nexio_ai_wrap_key

/**
 * 鸿蒙端的 AI 加密会话，实现全在 Rust（`native/nexio-native/src/ai_crypto.rs`）。
 * 原先是调 `libentry.so` 里的 C++ 版（CryptoArchitectureKit），靠 C++ 把函数指针
 * 注册给 Kotlin；现在 Rust 静态库直接链进 `libnexioohos.so`，那层注册已删除。
 */
actual class AiCryptoSession actual constructor(publicKeyPem: String) {

    private val handle: COpaquePointer = decodePublicKeyPem(publicKeyPem).withBytes { der, len ->
        nexio_ai_session_create(der, len)
    } ?: throw IllegalStateException("AI 加密初始化失败（公钥无效或 RSA 运算失败）")

    /** 会话是「一次请求一个」，靠 cleaner 在对象被回收时把 Rust 侧的密钥抹掉。 */
    @Suppress("unused")
    private val cleaner = createCleaner(handle) { nexio_ai_session_destroy(it) }

    actual val wrappedKey: String = run {
        val buffer = ByteArray(WRAPPED_KEY_CAPACITY)
        val written = buffer.usePinned { pinned ->
            nexio_ai_wrap_key(handle, pinned.addressOf(0).reinterpret(), buffer.size)
        }
        if (written <= 0) throw IllegalStateException("会话密钥加密失败")
        Base64.Default.encode(buffer, 0, written)
    }

    actual fun encrypt(plainText: String): AiEnvelope {
        val plain = plainText.encodeToByteArray()
        val iv = ByteArray(IV_LENGTH)
        val cipherText = ByteArray(plain.size + TAG_LENGTH)
        val written = plain.withBytes { plainPtr, plainLen ->
            iv.usePinned { ivPinned ->
                cipherText.usePinned { ctPinned ->
                    nexio_ai_encrypt(
                        handle,
                        plainPtr, plainLen,
                        ivPinned.addressOf(0).reinterpret(), iv.size,
                        ctPinned.addressOf(0).reinterpret(), cipherText.size,
                    )
                }
            }
        }
        if (written < 0) throw IllegalStateException("请求加密失败")
        return AiEnvelope(
            ek = wrappedKey,
            iv = Base64.Default.encode(iv),
            ct = Base64.Default.encode(cipherText, 0, written),
        )
    }

    actual fun decrypt(iv: String, ct: String): String {
        val ivBytes = Base64.Default.decode(iv)
        require(ivBytes.size == IV_LENGTH) { "IV 长度不对：${ivBytes.size}" }
        val cipherBytes = Base64.Default.decode(ct)
        require(cipherBytes.size > TAG_LENGTH) { "密文长度不对：${cipherBytes.size}" }
        // GCM 只在密文尾部加 tag，明文一定更短，按密文长度开缓冲区足够。
        val plain = ByteArray(cipherBytes.size)
        val written = ivBytes.withBytes { ivPtr, ivLen ->
            cipherBytes.withBytes { ctPtr, ctLen ->
                plain.usePinned { plainPinned ->
                    nexio_ai_decrypt(
                        handle,
                        ivPtr, ivLen,
                        ctPtr, ctLen,
                        plainPinned.addressOf(0).reinterpret(), plain.size,
                    )
                }
            }
        }
        if (written < 0) throw IllegalStateException("响应解密失败")
        return plain.decodeToString(0, written)
    }
}

private const val IV_LENGTH = 12
private const val TAG_LENGTH = 16

/** 4096 位 RSA 的密文是 512 字节，按上限开一次就够。 */
private const val WRAPPED_KEY_CAPACITY = 512

/** 空数组没有可固定的地址；C 侧对 `len == 0` 允许空指针，这里如实传 null。 */
private inline fun <R> ByteArray.withBytes(block: (CPointer<UByteVar>?, Int) -> R): R =
    if (isEmpty()) block(null, 0) else usePinned { block(it.addressOf(0).reinterpret(), size) }
