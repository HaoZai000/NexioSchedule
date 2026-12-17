package com.haooz.chedule.data.campus

/**
 * 纯 Kotlin 的密码学小工具（commonMain，无平台依赖），供功能包表达式构造登录参数：
 * Base64 / Hex 编解码、SHA-1 / SHA-256、AES-CBC/ECB（PKCS7）加解密、
 * DES / 3DES（ECB/CBC，PKCS7）、RSA（PKCS#1 v1.5）加密、随机串。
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

    // ── SHA-1 / SHA-256 ──

    private fun rotl32(x: Int, n: Int): Int = (x shl n) or (x ushr (32 - n))

    private fun beInt(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 24) or ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or (bytes[offset + 3].toInt() and 0xFF)

    /** 大端长度填充：0x80 + 补零 + 8 字节比特长度（SHA 家族共用）。 */
    private fun beLengthPad(bytes: ByteArray): ByteArray {
        val padLen = ((56 - (bytes.size + 1) % 64) + 64) % 64
        val out = ByteArray(bytes.size + 1 + padLen + 8)
        bytes.copyInto(out)
        out[bytes.size] = 0x80.toByte()
        val bitLen = bytes.size.toLong() * 8
        for (i in 0 until 8) out[out.size - 1 - i] = ((bitLen ushr (8 * i)) and 0xFF).toByte()
        return out
    }

    private fun beBytes(vararg words: Int): ByteArray {
        val out = ByteArray(words.size * 4)
        for ((i, w) in words.withIndex()) {
            out[i * 4] = (w ushr 24).toByte()
            out[i * 4 + 1] = (w ushr 16).toByte()
            out[i * 4 + 2] = (w ushr 8).toByte()
            out[i * 4 + 3] = w.toByte()
        }
        return out
    }

    fun sha1(bytes: ByteArray): ByteArray {
        var h0 = 0x67452301
        var h1 = 0xEFCDAB89.toInt()
        var h2 = 0x98BADCFE.toInt()
        var h3 = 0x10325476
        var h4 = 0xC3D2E1F0.toInt()
        val padded = beLengthPad(bytes)
        val w = IntArray(80)
        for (chunk in padded.indices step 64) {
            for (i in 0 until 16) w[i] = beInt(padded, chunk + i * 4)
            for (i in 16 until 80) w[i] = rotl32(w[i - 3] xor w[i - 8] xor w[i - 14] xor w[i - 16], 1)
            var a = h0; var b = h1; var c = h2; var d = h3; var e = h4
            for (i in 0 until 80) {
                val f: Int
                val k: Int
                when {
                    i < 20 -> { f = (b and c) or (b.inv() and d); k = 0x5A827999 }
                    i < 40 -> { f = b xor c xor d; k = 0x6ED9EBA1 }
                    i < 60 -> { f = (b and c) or (b and d) or (c and d); k = 0x8F1BBCDC.toInt() }
                    else -> { f = b xor c xor d; k = 0xCA62C1D6.toInt() }
                }
                val t = rotl32(a, 5) + f + e + k + w[i]
                e = d; d = c; c = rotl32(b, 30); b = a; a = t
            }
            h0 += a; h1 += b; h2 += c; h3 += d; h4 += e
        }
        return beBytes(h0, h1, h2, h3, h4)
    }

    private val SHA256_K = intArrayOf(
        0x428a2f98, 0x71374491, 0xb5c0fbcf.toInt(), 0xe9b5dba5.toInt(),
        0x3956c25b, 0x59f111f1, 0x923f82a4.toInt(), 0xab1c5ed5.toInt(),
        0xd807aa98.toInt(), 0x12835b01, 0x243185be, 0x550c7dc3,
        0x72be5d74, 0x80deb1fe.toInt(), 0x9bdc06a7.toInt(), 0xc19bf174.toInt(),
        0xe49b69c1.toInt(), 0xefbe4786.toInt(), 0x0fc19dc6, 0x240ca1cc,
        0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
        0x983e5152.toInt(), 0xa831c66d.toInt(), 0xb00327c8.toInt(), 0xbf597fc7.toInt(),
        0xc6e00bf3.toInt(), 0xd5a79147.toInt(), 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13,
        0x650a7354, 0x766a0abb, 0x81c2c92e.toInt(), 0x92722c85.toInt(),
        0xa2bfe8a1.toInt(), 0xa81a664b.toInt(), 0xc24b8b70.toInt(), 0xc76c51a3.toInt(),
        0xd192e819.toInt(), 0xd6990624.toInt(), 0xf40e3585.toInt(), 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5,
        0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
        0x748f82ee, 0x78a5636f, 0x84c87814.toInt(), 0x8cc70208.toInt(),
        0x90befffa.toInt(), 0xa4506ceb.toInt(), 0xbef9a3f7.toInt(), 0xc67178f2.toInt(),
    )

    fun sha256(bytes: ByteArray): ByteArray {
        val h = intArrayOf(
            0x6a09e667, 0xbb67ae85.toInt(), 0x3c6ef372, 0xa54ff53a.toInt(),
            0x510e527f, 0x9b05688c.toInt(), 0x1f83d9ab, 0x5be0cd19,
        )
        val padded = beLengthPad(bytes)
        val w = IntArray(64)
        for (chunk in padded.indices step 64) {
            for (i in 0 until 16) w[i] = beInt(padded, chunk + i * 4)
            for (i in 16 until 64) {
                val s0 = rotl32(w[i - 15], 25) xor rotl32(w[i - 15], 14) xor (w[i - 15] ushr 3)
                val s1 = rotl32(w[i - 2], 15) xor rotl32(w[i - 2], 13) xor (w[i - 2] ushr 10)
                w[i] = w[i - 16] + s0 + w[i - 7] + s1
            }
            var a = h[0]; var b = h[1]; var c = h[2]; var d = h[3]
            var e = h[4]; var f = h[5]; var g = h[6]; var hh = h[7]
            for (i in 0 until 64) {
                val s1 = rotl32(e, 26) xor rotl32(e, 21) xor rotl32(e, 7)
                val ch = (e and f) xor (e.inv() and g)
                val t1 = hh + s1 + ch + SHA256_K[i] + w[i]
                val s0 = rotl32(a, 30) xor rotl32(a, 19) xor rotl32(a, 10)
                val maj = (a and b) xor (a and c) xor (b and c)
                val t2 = s0 + maj
                hh = g; g = f; f = e; e = d + t1; d = c; c = b; b = a; a = t1 + t2
            }
            h[0] += a; h[1] += b; h[2] += c; h[3] += d
            h[4] += e; h[5] += f; h[6] += g; h[7] += hh
        }
        return beBytes(*h)
    }

    // ── PKCS7 填充（AES / DES 共用）──

    private fun pkcs7Pad(data: ByteArray, blockSize: Int): ByteArray {
        val padLen = blockSize - (data.size % blockSize)
        val out = ByteArray(data.size + padLen)
        data.copyInto(out)
        for (i in data.size until out.size) out[i] = padLen.toByte()
        return out
    }

    private fun pkcs7Unpad(data: ByteArray, blockSize: Int): ByteArray {
        val padLen = data.last().toInt() and 0xFF
        if (padLen !in 1..blockSize || padLen > data.size) {
            throw IllegalArgumentException("解密失败：填充无效（密钥或 IV 不匹配）")
        }
        for (i in data.size - padLen until data.size) {
            if ((data[i].toInt() and 0xFF) != padLen) {
                throw IllegalArgumentException("解密失败：填充无效（密钥或 IV 不匹配）")
            }
        }
        return data.copyOf(data.size - padLen)
    }

    // ── AES-ECB / PKCS7 ──

    fun aesEcbEncrypt(plain: ByteArray, key: ByteArray): ByteArray {
        val w = expandKey(key)
        val nr = key.size / 4 + 6
        val padded = pkcs7Pad(plain, AES_BLOCK_SIZE)
        val out = ByteArray(padded.size)
        var offset = 0
        while (offset < padded.size) {
            encryptBlock(padded.copyOfRange(offset, offset + AES_BLOCK_SIZE), w, nr).copyInto(out, offset)
            offset += AES_BLOCK_SIZE
        }
        return out
    }

    fun aesEcbDecrypt(cipher: ByteArray, key: ByteArray): ByteArray {
        val w = expandKey(key)
        val nr = key.size / 4 + 6
        require(cipher.isNotEmpty() && cipher.size % AES_BLOCK_SIZE == 0) { "AES 密文长度必须是 16 的整数倍" }
        val out = ByteArray(cipher.size)
        var offset = 0
        while (offset < cipher.size) {
            decryptBlock(cipher.copyOfRange(offset, offset + AES_BLOCK_SIZE), w, nr).copyInto(out, offset)
            offset += AES_BLOCK_SIZE
        }
        return pkcs7Unpad(out, AES_BLOCK_SIZE)
    }

    // ── DES / 3DES（ECB / CBC，PKCS7）──

    private const val DES_BLOCK_SIZE = 8

    private val DES_IP = intArrayOf(
        58, 50, 42, 34, 26, 18, 10, 2, 60, 52, 44, 36, 28, 20, 12, 4,
        62, 54, 46, 38, 30, 22, 14, 6, 64, 56, 48, 40, 32, 24, 16, 8,
        57, 49, 41, 33, 25, 17, 9, 1, 59, 51, 43, 35, 27, 19, 11, 3,
        61, 53, 45, 37, 29, 21, 13, 5, 63, 55, 47, 39, 31, 23, 15, 7,
    )
    private val DES_FP = intArrayOf(
        40, 8, 48, 16, 56, 24, 64, 32, 39, 7, 47, 15, 55, 23, 63, 31,
        38, 6, 46, 14, 54, 22, 62, 30, 37, 5, 45, 13, 53, 21, 61, 29,
        36, 4, 44, 12, 52, 20, 60, 28, 35, 3, 43, 11, 51, 19, 59, 27,
        34, 2, 42, 10, 50, 18, 58, 26, 33, 1, 41, 9, 49, 17, 57, 25,
    )
    private val DES_E = intArrayOf(
        32, 1, 2, 3, 4, 5, 4, 5, 6, 7, 8, 9, 8, 9, 10, 11, 12, 13,
        12, 13, 14, 15, 16, 17, 16, 17, 18, 19, 20, 21, 20, 21, 22, 23, 24, 25,
        24, 25, 26, 27, 28, 29, 28, 29, 30, 31, 32, 1,
    )
    private val DES_P = intArrayOf(
        16, 7, 20, 21, 29, 12, 28, 17, 1, 15, 23, 26, 5, 18, 31, 10,
        2, 8, 24, 14, 32, 27, 3, 9, 19, 13, 30, 6, 22, 11, 4, 25,
    )
    private val DES_PC1 = intArrayOf(
        57, 49, 41, 33, 25, 17, 9, 1, 58, 50, 42, 34, 26, 18,
        10, 2, 59, 51, 43, 35, 27, 19, 11, 3, 60, 52, 44, 36,
        63, 55, 47, 39, 31, 23, 15, 7, 62, 54, 46, 38, 30, 22,
        14, 6, 61, 53, 45, 37, 29, 21, 13, 5, 28, 20, 12, 4,
    )
    private val DES_PC2 = intArrayOf(
        14, 17, 11, 24, 1, 5, 3, 28, 15, 6, 21, 10,
        23, 19, 12, 4, 26, 8, 16, 7, 27, 20, 13, 2,
        41, 52, 31, 37, 47, 55, 30, 40, 51, 45, 33, 48,
        44, 49, 39, 56, 34, 53, 46, 42, 50, 36, 29, 32,
    )
    private val DES_SHIFTS = intArrayOf(1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 1)
    private val DES_SBOX = arrayOf(
        intArrayOf(
            14, 4, 13, 1, 2, 15, 11, 8, 3, 10, 6, 12, 5, 9, 0, 7,
            0, 15, 7, 4, 14, 2, 13, 1, 10, 6, 12, 11, 9, 5, 3, 8,
            4, 1, 14, 8, 13, 6, 2, 11, 15, 12, 9, 7, 3, 10, 5, 0,
            15, 12, 8, 2, 4, 9, 1, 7, 5, 11, 3, 14, 10, 0, 6, 13,
        ),
        intArrayOf(
            15, 1, 8, 14, 6, 11, 3, 4, 9, 7, 2, 13, 12, 0, 5, 10,
            3, 13, 4, 7, 15, 2, 8, 14, 12, 0, 1, 10, 6, 9, 11, 5,
            0, 14, 7, 11, 10, 4, 13, 1, 5, 8, 12, 6, 9, 3, 2, 15,
            13, 8, 10, 1, 3, 15, 4, 2, 11, 6, 7, 12, 0, 5, 14, 9,
        ),
        intArrayOf(
            10, 0, 9, 14, 6, 3, 15, 5, 1, 13, 12, 7, 11, 4, 2, 8,
            13, 7, 0, 9, 3, 4, 6, 10, 2, 8, 5, 14, 12, 11, 15, 1,
            13, 6, 4, 9, 8, 15, 3, 0, 11, 1, 2, 12, 5, 10, 14, 7,
            1, 10, 13, 0, 6, 9, 8, 7, 4, 15, 14, 3, 11, 5, 2, 12,
        ),
        intArrayOf(
            7, 13, 14, 3, 0, 6, 9, 10, 1, 2, 8, 5, 11, 12, 4, 15,
            13, 8, 11, 5, 6, 15, 0, 3, 4, 7, 2, 12, 1, 10, 14, 9,
            10, 6, 9, 0, 12, 11, 7, 13, 15, 1, 3, 14, 5, 2, 8, 4,
            3, 15, 0, 6, 10, 1, 13, 8, 9, 4, 5, 11, 12, 7, 2, 14,
        ),
        intArrayOf(
            2, 12, 4, 1, 7, 10, 11, 6, 8, 5, 3, 15, 13, 0, 14, 9,
            14, 11, 2, 12, 4, 7, 13, 1, 5, 0, 15, 10, 3, 9, 8, 6,
            4, 2, 1, 11, 10, 13, 7, 8, 15, 9, 12, 5, 6, 3, 0, 14,
            11, 8, 12, 7, 1, 14, 2, 13, 6, 15, 0, 9, 10, 4, 5, 3,
        ),
        intArrayOf(
            12, 1, 10, 15, 9, 2, 6, 8, 0, 13, 3, 4, 14, 7, 5, 11,
            10, 15, 4, 2, 7, 12, 9, 5, 6, 1, 13, 14, 0, 11, 3, 8,
            9, 14, 15, 5, 2, 8, 12, 3, 7, 0, 4, 10, 1, 13, 11, 6,
            4, 3, 2, 12, 9, 5, 15, 10, 11, 14, 1, 7, 6, 0, 8, 13,
        ),
        intArrayOf(
            4, 11, 2, 14, 15, 0, 8, 13, 3, 12, 9, 7, 5, 10, 6, 1,
            13, 0, 11, 7, 4, 9, 1, 10, 14, 3, 5, 12, 2, 15, 8, 6,
            1, 4, 11, 13, 12, 3, 7, 14, 10, 15, 6, 8, 0, 5, 9, 2,
            6, 11, 13, 8, 1, 4, 10, 7, 9, 5, 0, 15, 14, 2, 3, 12,
        ),
        intArrayOf(
            13, 2, 8, 4, 6, 15, 11, 1, 10, 9, 3, 14, 5, 0, 12, 7,
            1, 15, 13, 8, 10, 3, 7, 4, 12, 5, 6, 11, 0, 14, 9, 2,
            7, 11, 4, 1, 9, 12, 14, 2, 0, 6, 10, 13, 15, 3, 5, 8,
            2, 1, 14, 7, 4, 10, 8, 13, 15, 12, 9, 0, 3, 5, 6, 11,
        ),
    )

    private fun bytesToBits(bytes: ByteArray): IntArray =
        IntArray(bytes.size * 8) { i -> (bytes[i / 8].toInt() ushr (7 - i % 8)) and 1 }

    private fun bitsToBytes(bits: IntArray): ByteArray = ByteArray(bits.size / 8) { i ->
        var v = 0
        for (j in 0 until 8) v = (v shl 1) or bits[i * 8 + j]
        v.toByte()
    }

    private fun permuteBits(bits: IntArray, table: IntArray): IntArray = IntArray(table.size) { bits[table[it] - 1] }

    private fun xorBits(a: IntArray, b: IntArray): IntArray = IntArray(a.size) { a[it] xor b[it] }

    private fun rotlBits(bits: IntArray, n: Int): IntArray = IntArray(bits.size) { bits[(it + n) % bits.size] }

    private fun desSubkeys(key: ByteArray): Array<IntArray> {
        val k = permuteBits(bytesToBits(key), DES_PC1)
        var c = k.copyOfRange(0, 28)
        var d = k.copyOfRange(28, 56)
        return Array(16) { round ->
            c = rotlBits(c, DES_SHIFTS[round])
            d = rotlBits(d, DES_SHIFTS[round])
            permuteBits(c + d, DES_PC2)
        }
    }

    /** 单 DES 块（8 字节）。decrypt=true 时逆序使用子密钥。 */
    private fun desBlock(block: ByteArray, subkeys: Array<IntArray>, decrypt: Boolean): ByteArray {
        val bits = permuteBits(bytesToBits(block), DES_IP)
        var l = bits.copyOfRange(0, 32)
        var r = bits.copyOfRange(32, 64)
        for (i in 0 until 16) {
            val k = subkeys[if (decrypt) 15 - i else i]
            val expanded = xorBits(permuteBits(r, DES_E), k)
            val sOut = IntArray(32)
            for (box in 0 until 8) {
                val row = expanded[box * 6] * 2 + expanded[box * 6 + 5]
                val col = expanded[box * 6 + 1] * 8 + expanded[box * 6 + 2] * 4 +
                    expanded[box * 6 + 3] * 2 + expanded[box * 6 + 4]
                val v = DES_SBOX[box][row * 16 + col]
                for (j in 0 until 4) sOut[box * 4 + j] = (v ushr (3 - j)) and 1
            }
            val f = permuteBits(sOut, DES_P)
            val newR = xorBits(l, f)
            l = r
            r = newR
        }
        return bitsToBytes(permuteBits(r + l, DES_FP))
    }

    /** keys 为 1 组（DES）或 3 组（3DES EDE：加密 E1→D2→E3，解密 E3'→D2'→E1'）。 */
    private fun desEdeBlock(block: ByteArray, keys: List<Array<IntArray>>, encrypt: Boolean): ByteArray =
        if (keys.size == 1) {
            desBlock(block, keys[0], decrypt = !encrypt)
        } else if (encrypt) {
            desBlock(desBlock(desBlock(block, keys[0], false), keys[1], true), keys[2], false)
        } else {
            desBlock(desBlock(desBlock(block, keys[2], true), keys[1], false), keys[0], true)
        }

    private fun desKeySet(key: ByteArray, triple: Boolean): List<Array<IntArray>> = when {
        !triple && key.size == 8 -> listOf(desSubkeys(key))
        triple && key.size == 16 -> listOf(
            desSubkeys(key.copyOfRange(0, 8)), desSubkeys(key.copyOfRange(8, 16)), desSubkeys(key.copyOfRange(0, 8)),
        )
        triple && key.size == 24 -> listOf(
            desSubkeys(key.copyOfRange(0, 8)), desSubkeys(key.copyOfRange(8, 16)), desSubkeys(key.copyOfRange(16, 24)),
        )
        else -> throw IllegalArgumentException(
            if (triple) "3DES 密钥须 16 或 24 字节（当前 ${key.size}）" else "DES 密钥须 8 字节（当前 ${key.size}）",
        )
    }

    private fun desEcbCrypt(data: ByteArray, keys: List<Array<IntArray>>, encrypt: Boolean): ByteArray {
        val input = if (encrypt) {
            pkcs7Pad(data, DES_BLOCK_SIZE)
        } else {
            require(data.isNotEmpty() && data.size % DES_BLOCK_SIZE == 0) { "DES 密文长度必须是 8 的整数倍" }
            data
        }
        val out = ByteArray(input.size)
        var offset = 0
        while (offset < input.size) {
            desEdeBlock(input.copyOfRange(offset, offset + DES_BLOCK_SIZE), keys, encrypt).copyInto(out, offset)
            offset += DES_BLOCK_SIZE
        }
        return if (encrypt) out else pkcs7Unpad(out, DES_BLOCK_SIZE)
    }

    private fun desCbcCrypt(data: ByteArray, keys: List<Array<IntArray>>, iv: ByteArray, encrypt: Boolean): ByteArray {
        require(iv.size == DES_BLOCK_SIZE) { "DES-CBC 的 IV 必须是 8 字节（当前 ${iv.size}）" }
        if (encrypt) {
            val padded = pkcs7Pad(data, DES_BLOCK_SIZE)
            val out = ByteArray(padded.size)
            var prev = iv.copyOf()
            var offset = 0
            while (offset < padded.size) {
                val block = ByteArray(DES_BLOCK_SIZE) { padded[offset + it].toInt().xor(prev[it].toInt()).toByte() }
                val encrypted = desEdeBlock(block, keys, true)
                encrypted.copyInto(out, offset)
                prev = encrypted
                offset += DES_BLOCK_SIZE
            }
            return out
        }
        require(data.isNotEmpty() && data.size % DES_BLOCK_SIZE == 0) { "DES 密文长度必须是 8 的整数倍" }
        val out = ByteArray(data.size)
        var prev = iv.copyOf()
        var offset = 0
        while (offset < data.size) {
            val current = data.copyOfRange(offset, offset + DES_BLOCK_SIZE)
            val decrypted = desEdeBlock(current, keys, false)
            for (i in 0 until DES_BLOCK_SIZE) out[offset + i] = decrypted[i].toInt().xor(prev[i].toInt()).toByte()
            prev = current
            offset += DES_BLOCK_SIZE
        }
        return pkcs7Unpad(out, DES_BLOCK_SIZE)
    }

    fun desEcbEncrypt(plain: ByteArray, key: ByteArray): ByteArray = desEcbCrypt(plain, desKeySet(key, false), true)
    fun desEcbDecrypt(cipher: ByteArray, key: ByteArray): ByteArray = desEcbCrypt(cipher, desKeySet(key, false), false)
    fun desCbcEncrypt(plain: ByteArray, key: ByteArray, iv: ByteArray): ByteArray = desCbcCrypt(plain, desKeySet(key, false), iv, true)
    fun desCbcDecrypt(cipher: ByteArray, key: ByteArray, iv: ByteArray): ByteArray = desCbcCrypt(cipher, desKeySet(key, false), iv, false)
    fun tripleDesEcbEncrypt(plain: ByteArray, key: ByteArray): ByteArray = desEcbCrypt(plain, desKeySet(key, true), true)
    fun tripleDesEcbDecrypt(cipher: ByteArray, key: ByteArray): ByteArray = desEcbCrypt(cipher, desKeySet(key, true), false)
    fun tripleDesCbcEncrypt(plain: ByteArray, key: ByteArray, iv: ByteArray): ByteArray = desCbcCrypt(plain, desKeySet(key, true), iv, true)
    fun tripleDesCbcDecrypt(cipher: ByteArray, key: ByteArray, iv: ByteArray): ByteArray = desCbcCrypt(cipher, desKeySet(key, true), iv, false)
}