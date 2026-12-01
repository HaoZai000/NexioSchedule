package com.haooz.chedule.data.ai

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * 把 PEM 正文解成 DER 字节：剔掉 `\r`、`-----` 行与首尾空白。
 *
 * 只取正文再 base64 解码，是因为公钥常量里带换行与缩进（`trimIndent()` 之后仍有 `\n`）。
 * 四端（JCA 与 Rust）共用这一份，避免「谁的 PEM 容错更宽」这种低级分歧。
 *
 * @throws IllegalArgumentException 正文为空或不是合法 base64
 */
@OptIn(ExperimentalEncodingApi::class)
internal fun decodePublicKeyPem(pem: String): ByteArray {
    val body = pem
        .replace("\r", "")
        .lineSequence()
        .filterNot { it.startsWith("-----") }
        .joinToString("")
        .trim()
    require(body.isNotEmpty()) { "公钥 PEM 为空" }
    return Base64.decode(body)
}
