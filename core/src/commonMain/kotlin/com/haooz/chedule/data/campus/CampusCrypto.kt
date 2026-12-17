package com.haooz.chedule.data.campus

/**
 * 纯 Kotlin 的密码学小工具（commonMain，无平台依赖），供功能包表达式构造登录参数：
 * Base64 / Hex 编解码、AES-CBC（PKCS7 填充）加解密、随机串。
 *
 * AES 按 FIPS-197 实现 AES-128/192/256（密钥 16/24/32 字节，IV 固定 16 字节），
 * S 盒与逆 S 盒由 GF(2^8) 乘法逆 + 仿射变换现场推导，不依赖平台 JCA / CryptoJS。
 * 只做「按包声明加密一段文本」这类用途，不提供常量时间等安全加固。
 */
internal object CampusCrypto {

    const val AES_BLOCK_SIZE = 16

    private const val BASE64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private const val HEX_DIGITS = "0123456789abcdef"

    // ── Base64 ──

    fun base64Encode(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val out = StringBuilder((bytes.size + 2) / 3 * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xFF else -1
            val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xFF else -1
            out.append(BASE64_ALPHABET[b0 shr 2])
            out.append(BASE64_ALPHABET[((b0 and 0x03) shl 4) or (if (b1 >= 0) b1 shr 4 else 0)])
            if (b1 >= 0) {
                out.append(BASE64_ALPHABET[((b1 and 0x0F) shl 2) or (if (b2 >= 0) b2 shr 6 else 0)])
            } else {
                out.append('=')
            }
            if (b2 >= 0) out.append(BASE64_ALPHABET[b2 and 0x3F]) else out.append('=')
            i += 3
        }
        return out.toString()
    }

    fun base64Decode(text: String): ByteArray {
        val cleaned = StringBuilder(text.length)
        for (ch in text) {
            if (ch == ' ' || ch == '\t' || ch == '\r' || ch == '\n') continue
            cleaned.append(ch)
        }
        val s = cleaned.toString()
        if (s.length % 4 == 1) throw IllegalArgumentException("Base64 长度不合法")
        val out = ArrayList<Byte>((s.length / 4 + 1) * 3)
        var buffer = 0
        var bits = 0
        for (ch in s) {
            if (ch == '=') break
            val v = BASE64_ALPHABET.indexOf(ch)
            if (v < 0) throw IllegalArgumentException("Base64 含非法字符：$ch")
            buffer = (buffer shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.add(((buffer shr bits) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }

    // ── Hex ──

    fun hexEncode(bytes: ByteArray): String {
        val out = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            out.append(HEX_DIGITS[v shr 4]).append(HEX_DIGITS[v and 0x0F])
        }
        return out.toString()
    }

    fun hexDecode(text: String): ByteArray {
        val cleaned = StringBuilder(text.length)
        for (ch in text) {
            if (ch == ' ' || ch == '\t' || ch == '\r' || ch == '\n') continue
            cleaned.append(ch)
        }
        val s = cleaned.toString()
        if (s.length % 2 != 0) throw IllegalArgumentException("Hex 长度必须为偶数")
        val out = ByteArray(s.length / 2)
        for (i in 0 until out.size) {
            val hi = hexValue(s[i * 2])
            val lo = hexValue(s[i * 2 + 1])
            if (hi < 0 || lo < 0) throw IllegalArgumentException("Hex 含非法字符")
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    private fun hexValue(ch: Char): Int = when (ch) {
        in '0'..'9' -> ch - '0'
        in 'a'..'f' -> ch - 'a' + 10
        in 'A'..'F' -> ch - 'A' + 10
        else -> -1
    }

    // ── AES-CBC / PKCS7 ──

    fun aesCbcEncrypt(plain: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        val w = expandKey(key)
        val nr = key.size / 4 + 6
        require(iv.size == AES_BLOCK_SIZE) { "AES-CBC 的 IV 必须是 16 字节（当前 ${iv.size}）" }
        val padLen = AES_BLOCK_SIZE - (plain.size % AES_BLOCK_SIZE)
        val padded = ByteArray(plain.size + padLen)
        plain.copyInto(padded)
        for (i in plain.size until padded.size) padded[i] = padLen.toByte()

        val out = ByteArray(padded.size)
        var prev = iv.copyOf()
        val block = ByteArray(AES_BLOCK_SIZE)
        var offset = 0
        while (offset < padded.size) {
            for (i in 0 until AES_BLOCK_SIZE) {
                block[i] = (padded[offset + i].toInt() xor prev[i].toInt()).toByte()
            }
            val encrypted = encryptBlock(block, w, nr)
            encrypted.copyInto(out, offset)
            prev = encrypted
            offset += AES_BLOCK_SIZE
        }
        return out
    }

    fun aesCbcDecrypt(cipher: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        val w = expandKey(key)
        val nr = key.size / 4 + 6
        require(iv.size == AES_BLOCK_SIZE) { "AES-CBC 的 IV 必须是 16 字节（当前 ${iv.size}）" }
        require(cipher.isNotEmpty() && cipher.size % AES_BLOCK_SIZE == 0) { "AES 密文长度必须是 16 的整数倍" }

        val out = ByteArray(cipher.size)
        var prev = iv.copyOf()
        var offset = 0
        while (offset < cipher.size) {
            val current = cipher.copyOfRange(offset, offset + AES_BLOCK_SIZE)
            val decrypted = decryptBlock(current, w, nr)
            for (i in 0 until AES_BLOCK_SIZE) {
                out[offset + i] = (decrypted[i].toInt() xor prev[i].toInt()).toByte()
            }
            prev = current
            offset += AES_BLOCK_SIZE
        }
        val padLen = out.last().toInt() and 0xFF
        if (padLen !in 1..AES_BLOCK_SIZE) throw IllegalArgumentException("AES 解密失败：填充无效（密钥或 IV 不匹配）")
        for (i in out.size - padLen until out.size) {
            if ((out[i].toInt() and 0xFF) != padLen) {
                throw IllegalArgumentException("AES 解密失败：填充无效（密钥或 IV 不匹配）")
            }
        }
        return out.copyOf(out.size - padLen)
    }

    // ── AES 内部实现 ──

    private fun gfMul(a: Int, b: Int): Int {
        var x = a
        var y = b
        var result = 0
        while (y != 0) {
            if (y and 1 != 0) result = result xor x
            val hi = x and 0x80
            x = (x shl 1) and 0xFF
            if (hi != 0) x = x xor 0x1B
            y = y shr 1
        }
        return result
    }

    private fun gfInverse(a: Int): Int {
        if (a == 0) return 0
        var result = 1
        var base = a
        var exp = 254
        while (exp > 0) {
            if (exp and 1 != 0) result = gfMul(result, base)
            base = gfMul(base, base)
            exp = exp shr 1
        }
        return result
    }

    private fun rotl8(x: Int, n: Int): Int = ((x shl n) or (x shr (8 - n))) and 0xFF

    private val SBOX = IntArray(256) { x ->
        val b = gfInverse(x)
        b xor rotl8(b, 1) xor rotl8(b, 2) xor rotl8(b, 3) xor rotl8(b, 4) xor 0x63
    }

    private val INV_SBOX = IntArray(256) { i -> SBOX.indexOf(i) }

    private val RCON = intArrayOf(0x01, 0x02, 0x04, 0x08, 0x10, 0x20, 0x40, 0x80, 0x1B, 0x36)

    private fun subWord(w: Int): Int =
        (SBOX[(w ushr 24) and 0xFF] shl 24) or
            (SBOX[(w ushr 16) and 0xFF] shl 16) or
            (SBOX[(w ushr 8) and 0xFF] shl 8) or
            SBOX[w and 0xFF]

    private fun rotWord(w: Int): Int = (w shl 8) or (w ushr 24)

    private fun expandKey(key: ByteArray): IntArray {
        require(key.size == 16 || key.size == 24 || key.size == 32) {
            "AES 密钥长度必须是 16/24/32 字节（当前 ${key.size}）"
        }
        val nk = key.size / 4
        val nr = nk + 6
        val w = IntArray(4 * (nr + 1))
        for (i in 0 until nk) {
            w[i] = ((key[4 * i].toInt() and 0xFF) shl 24) or
                ((key[4 * i + 1].toInt() and 0xFF) shl 16) or
                ((key[4 * i + 2].toInt() and 0xFF) shl 8) or
                (key[4 * i + 3].toInt() and 0xFF)
        }
        for (i in nk until w.size) {
            var temp = w[i - 1]
            if (i % nk == 0) {
                temp = subWord(rotWord(temp)) xor (RCON[i / nk - 1] shl 24)
            } else if (nk > 6 && i % nk == 4) {
                temp = subWord(temp)
            }
            w[i] = w[i - nk] xor temp
        }
        return w
    }

    private fun addRoundKey(state: IntArray, w: IntArray, round: Int) {
        for (c in 0 until 4) {
            val word = w[round * 4 + c]
            state[4 * c] = state[4 * c] xor ((word ushr 24) and 0xFF)
            state[4 * c + 1] = state[4 * c + 1] xor ((word ushr 16) and 0xFF)
            state[4 * c + 2] = state[4 * c + 2] xor ((word ushr 8) and 0xFF)
            state[4 * c + 3] = state[4 * c + 3] xor (word and 0xFF)
        }
    }

    private fun shiftRows(state: IntArray) {
        val copy = state.copyOf()
        for (r in 1 until 4) {
            for (c in 0 until 4) {
                state[r + 4 * c] = copy[r + 4 * ((c + r) % 4)]
            }
        }
    }

    private fun invShiftRows(state: IntArray) {
        val copy = state.copyOf()
        for (r in 1 until 4) {
            for (c in 0 until 4) {
                state[r + 4 * c] = copy[r + 4 * ((c - r + 4) % 4)]
            }
        }
    }

    private fun mixColumns(state: IntArray) {
        for (c in 0 until 4) {
            val i = 4 * c
            val a0 = state[i]
            val a1 = state[i + 1]
            val a2 = state[i + 2]
            val a3 = state[i + 3]
            state[i] = gfMul(a0, 2) xor gfMul(a1, 3) xor a2 xor a3
            state[i + 1] = a0 xor gfMul(a1, 2) xor gfMul(a2, 3) xor a3
            state[i + 2] = a0 xor a1 xor gfMul(a2, 2) xor gfMul(a3, 3)
            state[i + 3] = gfMul(a0, 3) xor a1 xor a2 xor gfMul(a3, 2)
        }
    }

    private fun invMixColumns(state: IntArray) {
        for (c in 0 until 4) {
            val i = 4 * c
            val a0 = state[i]
            val a1 = state[i + 1]
            val a2 = state[i + 2]
            val a3 = state[i + 3]
            state[i] = gfMul(a0, 0x0E) xor gfMul(a1, 0x0B) xor gfMul(a2, 0x0D) xor gfMul(a3, 0x09)
            state[i + 1] = gfMul(a0, 0x09) xor gfMul(a1, 0x0E) xor gfMul(a2, 0x0B) xor gfMul(a3, 0x0D)
            state[i + 2] = gfMul(a0, 0x0D) xor gfMul(a1, 0x09) xor gfMul(a2, 0x0E) xor gfMul(a3, 0x0B)
            state[i + 3] = gfMul(a0, 0x0B) xor gfMul(a1, 0x0D) xor gfMul(a2, 0x09) xor gfMul(a3, 0x0E)
        }
    }

    private fun encryptBlock(input: ByteArray, w: IntArray, nr: Int): ByteArray {
        val state = IntArray(AES_BLOCK_SIZE) { input[it].toInt() and 0xFF }
        addRoundKey(state, w, 0)
        for (round in 1..nr) {
            for (i in 0 until AES_BLOCK_SIZE) state[i] = SBOX[state[i]]
            shiftRows(state)
            if (round != nr) mixColumns(state)
            addRoundKey(state, w, round)
        }
        return ByteArray(AES_BLOCK_SIZE) { state[it].toByte() }
    }

    private fun decryptBlock(input: ByteArray, w: IntArray, nr: Int): ByteArray {
        val state = IntArray(AES_BLOCK_SIZE) { input[it].toInt() and 0xFF }
        addRoundKey(state, w, nr)
        for (round in nr - 1 downTo 0) {
            invShiftRows(state)
            for (i in 0 until AES_BLOCK_SIZE) state[i] = INV_SBOX[state[i]]
            addRoundKey(state, w, round)
            if (round != 0) invMixColumns(state)
        }
        return ByteArray(AES_BLOCK_SIZE) { state[it].toByte() }
    }
}