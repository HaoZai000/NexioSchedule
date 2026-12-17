package com.haooz.chedule.data.campus

/**
 * 纯 Kotlin 的密码学小工具（commonMain，无平台依赖），供功能包表达式构造登录参数：
 * Base64 / Hex 编解码、AES-CBC（PKCS7 填充）加解密、RSA（PKCS#1 v1.5）加密、随机串。
 *
 * AES 按 FIPS-197 实现 AES-128/192/256（密钥 16/24/32 字节，IV 固定 16 字节），
 * S 盒与逆 S 盒由 GF(2^8) 乘法逆 + 仿射变换现场推导，不依赖平台 JCA / CryptoJS。
 * RSA 用 base-65536 大整数模幂实现（支持 1024–4096 位模数），公钥接受 DER 编码的
 * X.509 SubjectPublicKeyInfo 或 PKCS#1 RSAPublicKey（Base64 解码后传入）。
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

    // ── RSA / PKCS#1 v1.5 ──
    //
    // 大整数用 base-65536 小端 limb 表示（空数组 = 0），只做加密所需的模幂，
    // 不实现解密 / 签名。模数常见 1024–2048 位，指数多为 65537，模幂开销很小。

    /** RSA 加密：[publicKeyDer] 为 DER 编码公钥（X.509 SubjectPublicKeyInfo 或 PKCS#1 RSAPublicKey）。 */
    fun rsaEncrypt(plain: ByteArray, publicKeyDer: ByteArray): ByteArray {
        val (modulus, exponent) = parseRsaPublicKeyDer(publicKeyDer)
        return rsaEncryptPkcs1(plain, modulus, exponent)
    }

    /** PKCS#1 v1.5 加密；[padding] 仅供测试注入确定性的非零填充串，正常调用传 null 用随机填充。 */
    internal fun rsaEncryptPkcs1(plain: ByteArray, modulus: ByteArray, exponent: ByteArray, padding: ByteArray? = null): ByteArray {
        val n = bigFromBytes(modulus)
        require(n.isNotEmpty()) { "RSA 公钥模数为空" }
        val k = bigToBytes(n).size
        require(plain.size <= k - 11) { "RSA 明文过长（${plain.size} 字节，上限 ${k - 11}）" }
        val psLen = k - plain.size - 3
        val ps = padding ?: ByteArray(psLen) {
            var b = 0
            while (b == 0) b = kotlin.random.Random.Default.nextInt(1, 256)
            b.toByte()
        }
        require(ps.size == psLen) { "RSA 填充长度不匹配" }
        require(ps.all { it.toInt() != 0 }) { "RSA 填充必须为非零字节" }
        val em = ByteArray(k)
        em[1] = 2
        ps.copyInto(em, 2)
        plain.copyInto(em, 3 + psLen)
        val cipher = bigModPow(bigFromBytes(em), bigFromBytes(exponent), n)
        return bigToBytes(cipher, k)
    }

    /** 裸模幂 data^exp mod n（测试用私钥指数还原密文验证）。 */
    internal fun rsaRawModPow(data: ByteArray, modulus: ByteArray, exponent: ByteArray): ByteArray =
        bigToBytes(bigModPow(bigFromBytes(data), bigFromBytes(exponent), bigFromBytes(modulus)))

    /** 解析 DER 公钥，返回 (模数, 指数) 的大端字节（去掉 DER INTEGER 的符号前导 0）。 */
    internal fun parseRsaPublicKeyDer(der: ByteArray): Pair<ByteArray, ByteArray> {
        val outer = DerReader(der, 0).readTlv()
        require(outer.tag == 0x30) { "RSA 公钥必须是 DER SEQUENCE" }
        val body = DerReader(der, outer.contentStart)
        val first = body.readTlv()
        val keySeq: DerReader = if (first.tag == 0x30) {
            // X.509 SubjectPublicKeyInfo：SEQUENCE { AlgorithmIdentifier, BIT STRING { RSAPublicKey } }
            val bit = body.readTlv()
            require(bit.tag == 0x03) { "SubjectPublicKeyInfo 缺少 BIT STRING" }
            require(der[bit.contentStart].toInt() == 0) { "RSA BIT STRING 未用位必须为 0" }
            val inner = DerReader(der, bit.contentStart + 1).readTlv()
            require(inner.tag == 0x30) { "RSAPublicKey 必须是 SEQUENCE" }
            DerReader(der, inner.contentStart)
        } else {
            // 裸 PKCS#1 RSAPublicKey：SEQUENCE { INTEGER n, INTEGER e }
            require(first.tag == 0x02) { "RSA 公钥结构无法识别" }
            body.pos = first.contentStart
            body
        }
        val n = keySeq.readTlv()
        val e = keySeq.readTlv()
        require(n.tag == 0x02 && e.tag == 0x02) { "RSA 公钥缺少模数/指数 INTEGER" }
        return derIntegerBytes(der, n) to derIntegerBytes(der, e)
    }

    private fun derIntegerBytes(der: ByteArray, tlv: DerTlv): ByteArray {
        var start = tlv.contentStart
        val end = start + tlv.contentLen
        while (start < end - 1 && der[start].toInt() == 0) start++
        return der.copyOfRange(start, end)
    }

    private class DerTlv(val tag: Int, val contentStart: Int, val contentLen: Int)

    private class DerReader(val data: ByteArray, var pos: Int) {
        fun readTlv(): DerTlv {
            require(pos + 2 <= data.size) { "DER 数据不完整" }
            val tag = data[pos].toInt() and 0xFF
            pos++
            var len = data[pos].toInt() and 0xFF
            pos++
            if (len and 0x80 != 0) {
                val n = len and 0x7F
                require(n in 1..4 && pos + n <= data.size) { "DER 长度字段非法" }
                len = 0
                repeat(n) {
                    len = (len shl 8) or (data[pos].toInt() and 0xFF)
                    pos++
                }
            }
            val start = pos
            require(len >= 0 && start + len <= data.size) { "DER 内容越界" }
            pos = start + len
            return DerTlv(tag, start, len)
        }
    }

    // ── 大整数（base-65536 小端 limb）──

    private fun bigFromBytes(bytes: ByteArray): IntArray {
        var start = 0
        while (start < bytes.size && bytes[start].toInt() == 0) start++
        val sig = bytes.size - start
        if (sig == 0) return IntArray(0)
        val limbs = IntArray((sig + 1) / 2)
        for (i in 0 until sig) {
            val b = bytes[bytes.size - 1 - i].toInt() and 0xFF
            limbs[i / 2] = limbs[i / 2] or (b shl (8 * (i % 2)))
        }
        return limbs
    }

    private fun bigToBytes(v: IntArray, minLen: Int = 0): ByteArray {
        if (v.isEmpty()) return ByteArray(minLen)
        val top = v.last()
        val len = (v.size - 1) * 2 + (if (top > 0xFF) 2 else 1)
        val out = ByteArray(maxOf(len, minLen))
        for (i in v.indices) {
            var x = v[i]
            var j = out.size - 1 - 2 * i
            while (x != 0 && j >= 0) {
                out[j] = (x and 0xFF).toByte()
                x = x shr 8
                j--
            }
        }
        return out
    }

    private fun bigTrim(v: IntArray): IntArray {
        var n = v.size
        while (n > 0 && v[n - 1] == 0) n--
        return if (n == v.size) v else v.copyOf(n)
    }

    private fun bigCmp(a: IntArray, b: IntArray): Int {
        if (a.size != b.size) return if (a.size > b.size) 1 else -1
        for (i in a.size - 1 downTo 0) {
            if (a[i] != b[i]) return if (a[i] > b[i]) 1 else -1
        }
        return 0
    }

    /** a - b（要求 a >= b）。 */
    private fun bigSub(a: IntArray, b: IntArray): IntArray {
        val out = IntArray(a.size)
        var borrow = 0
        for (i in a.indices) {
            val bi = if (i < b.size) b[i] else 0
            var cur = a[i] - bi - borrow
            if (cur < 0) {
                cur += 65536
                borrow = 1
            } else {
                borrow = 0
            }
            out[i] = cur
        }
        return bigTrim(out)
    }

    /** v * 2 + bit。 */
    private fun bigShiftLeft1AddBit(v: IntArray, bit: Int): IntArray {
        if (v.isEmpty()) return if (bit == 0) v else intArrayOf(1)
        val out = IntArray(v.size + 1)
        var carry = bit
        for (i in v.indices) {
            val cur = (v[i] shl 1) or carry
            out[i] = cur and 0xFFFF
            carry = cur ushr 16
        }
        out[v.size] = carry
        return bigTrim(out)
    }

    private fun bigMul(a: IntArray, b: IntArray): IntArray {
        if (a.isEmpty() || b.isEmpty()) return IntArray(0)
        val out = IntArray(a.size + b.size)
        for (i in a.indices) {
            var carry = 0L
            val ai = a[i].toLong()
            for (j in b.indices) {
                val cur = out[i + j].toLong() + ai * b[j].toLong() + carry
                out[i + j] = (cur and 0xFFFF).toInt()
                carry = cur shr 16
            }
            var k = i + b.size
            while (carry != 0L) {
                val cur = out[k].toLong() + carry
                out[k] = (cur and 0xFFFF).toInt()
                carry = cur shr 16
                k++
            }
        }
        return bigTrim(out)
    }

    /** 逐位取模：r = r*2 + bit，r >= m 时减 m（r 始终 < m，无需试商）。 */
    private fun bigMod(a: IntArray, m: IntArray): IntArray {
        require(m.isNotEmpty()) { "RSA 模数不能为 0" }
        if (a.isEmpty()) return a
        var r = IntArray(0)
        val topBits = (a.size - 1) * 16 + (16 - leadingZeros16(a.last()))
        for (bit in topBits - 1 downTo 0) {
            val b = (a[bit / 16] ushr (bit % 16)) and 1
            r = bigShiftLeft1AddBit(r, b)
            if (bigCmp(r, m) >= 0) r = bigSub(r, m)
        }
        return r
    }

    private fun leadingZeros16(x: Int): Int {
        var n = 0
        var mask = 0x8000
        while (mask != 0 && (x and mask) == 0) {
            n++
            mask = mask ushr 1
        }
        return n
    }

    /** 从左到右二进制模幂：result = result² mod m，位为 1 时再乘 base。 */
    private fun bigModPow(base: IntArray, exp: IntArray, m: IntArray): IntArray {
        if (exp.isEmpty()) return bigFromBytes(byteArrayOf(1))
        var result = bigFromBytes(byteArrayOf(1))
        val b = bigMod(base, m)
        val topBits = (exp.size - 1) * 16 + (16 - leadingZeros16(exp.last()))
        for (bit in topBits - 1 downTo 0) {
            result = bigMod(bigMul(result, result), m)
            if ((exp[bit / 16] ushr (bit % 16)) and 1 == 1) {
                result = bigMod(bigMul(result, b), m)
            }
        }
        return result
    }
}