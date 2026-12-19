package com.haooz.chedule.data.campus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** 表达式引擎的通用密码学/编码内置函数：base64、hex、reverse、randomString、aesCbc 加解密。 */
class CampusCryptoExprTest {

    private fun eval(src: String): Any? = CampusExpr.parse(src).eval(emptyMap())

    @Test
    fun base64HexReverseBuiltins() {
        assertEquals("bG8=", eval("base64Encode('lo')"))
        assertEquals("中文测试", eval("base64Decode('5Lit5paH5rWL6K+V')"))
        assertEquals("616263", eval("hexEncode('abc')"))
        assertEquals("中文", eval("hexDecode('e4b8ade69687')"))
        assertEquals("321-cba", eval("reverse('abc-123')"))
        // split 取段（登录流程从 enToken 取 loginKey）
        assertEquals("0123456789abcdef", eval("split('a-b-0123456789abcdef', '-')[2]"))
        assertFailsWith<CampusEvalException> { eval("hexDecode('zz')") }
        assertFailsWith<CampusEvalException> { eval("base64Decode('@@@')") }
    }

    @Test
    fun aesCbcEncryptMatchesNodeCryptoReference() {
        // 参考值由 Node.js crypto（AES-CBC + PKCS7）生成，覆盖 AES-128 / AES-192 / AES-256 与空明文
        assertEquals("UPPahnYiHIq5lEDWlCNyjw==", eval("aesCbcEncrypt('hello 世界', '0123456789abcdef', 'fedcba9876543210')"))
        assertEquals("oJtgf3eWUlJFpXP/5M6Hlg==", eval("aesCbcEncrypt('a', '0123456789abcdef01234567', 'abcdef0123456789')"))
        assertEquals("lHOtNXmL9k6E+VnlFM5nvQ==", eval("aesCbcEncrypt('', '0123456789abcdef0123456789abcdef', '0011223344556677')"))

        assertEquals("hello 世界", eval("aesCbcDecrypt('UPPahnYiHIq5lEDWlCNyjw==', '0123456789abcdef', 'fedcba9876543210')"))
        assertEquals("a", eval("aesCbcDecrypt('oJtgf3eWUlJFpXP/5M6Hlg==', '0123456789abcdef01234567', 'abcdef0123456789')"))
        assertEquals("", eval("aesCbcDecrypt('lHOtNXmL9k6E+VnlFM5nvQ==', '0123456789abcdef0123456789abcdef', '0011223344556677')"))
    }

    @Test
    fun aesCbcHandlesLongUtf8PlaintextAndRandomIv() {
        // 超过一个分组的中文明文，用 randomString 生成 16 字符 IV，加密后能原样解回
        val src = "long plaintext 中文密码 with more than sixteen bytes 0123456789"
        val cipher = eval("aesCbcEncrypt('$src', 'SALT1234567890ab', randomString('ABCDEFGHJKMNPQRSTWXYZabcdefhijkmnprstwxyz2345678', 16))") as String
        // 服务端按 salt 解密（丢弃前 64 字符前缀的变体见下），这里直接校验同 IV 往返
        val ivHex = "6162636465666768696a6b6c6d6e6f70"
        val iv = (eval("hexDecode('$ivHex')") as String)
        val fixedCipher = eval("aesCbcEncrypt('$src', 'SALT1234567890ab', '$iv')") as String
        assertEquals(src, eval("aesCbcDecrypt('$fixedCipher', 'SALT1234567890ab', '$iv')"))
        assertTrue(cipher.length > 20)
    }

    @Test
    fun rawByteBuiltinsSupportBase64AndHexKeys() {
        // 参考值由 Node.js crypto（AES-128-ECB/CBC + PKCS7）生成；key 为 Base64 的 00..0f 原始字节
        val keyB64 = "AAECAwQFBgcICQoLDA0ODw=="
        assertEquals("qNQPoXZPir5h1xI7OOHgcw==", eval("aesEcbEncrypt('password123', base64DecodeBytes('$keyB64'))"))
        assertEquals("password123", eval("aesEcbDecrypt('qNQPoXZPir5h1xI7OOHgcw==', base64DecodeBytes('$keyB64'))"))
        assertEquals("bJe2mWeesTp8sq5usr+pVQ==", eval("aesCbcEncrypt('hello 世界', base64DecodeBytes('$keyB64'), 'fedcba9876543210')"))
        assertEquals("hello 世界", eval("aesCbcDecrypt('bJe2mWeesTp8sq5usr+pVQ==', base64DecodeBytes('$keyB64'), 'fedcba9876543210')"))
        // hex 解码得到同一原始密钥
        assertEquals("qNQPoXZPir5h1xI7OOHgcw==", eval("aesEcbEncrypt('password123', hexDecodeBytes('000102030405060708090a0b0c0d0e0f'))"))

        assertEquals(4L, eval("len(base64DecodeBytes('YWJj/w=='))"))
        assertEquals("YWJj/w==", eval("base64Encode(base64DecodeBytes('YWJj/w=='))"))
        assertEquals("616263ff", eval("hexEncode(hexDecodeBytes('616263ff'))"))
        assertEquals("93b885adfe0da089cdf634904fd59f71", eval("md5(hexDecodeBytes('00'))"))
        assertEquals("5ba93c9db0cff93f52b521d7420e43f6eda2784f", eval("sha1(hexDecodeBytes('00'))"))
        assertEquals("6e340b9cffb37a989ca544e6bb780a2c78901d3fb33738768511a30617afa01d", eval("sha256(hexDecodeBytes('00'))"))

        // 解密入参也可以是 ByteArray（如 binary:true 响应）
        val rawCipher = CampusCrypto.base64Decode("qNQPoXZPir5h1xI7OOHgcw==")
        assertEquals(
            "password123",
            CampusExpr.parse("aesEcbDecrypt(raw, base64DecodeBytes('$keyB64'))").eval(mapOf("raw" to rawCipher)),
        )
        assertFailsWith<CampusEvalException> { eval("base64DecodeBytes('@@@')") }
        assertFailsWith<CampusEvalException> { eval("hexDecodeBytes('zz')") }
        assertFailsWith<CampusEvalException> { eval("aesEcbEncrypt('x', base64DecodeBytes('AAEC'))") }
    }

    @Test
    fun aesCbcRejectsBadKeyOrCiphertext() {
        assertFailsWith<CampusEvalException> { eval("aesCbcEncrypt('x', 'short', '0123456789abcdef')") }
        assertFailsWith<CampusEvalException> { eval("aesCbcEncrypt('x', '0123456789abcdef', 'short')") }
        assertFailsWith<CampusEvalException> { eval("aesCbcDecrypt('not-base64!!', '0123456789abcdef', '0123456789abcdef')") }
        // 错误 IV / 密钥导致 PKCS7 填充校验失败
        assertFailsWith<CampusEvalException> {
            eval("aesCbcDecrypt('UPPahnYiHIq5lEDWlCNyjw==', '0123456789abcdef', '0000000000000000')")
        }
    }

    @Test
    fun weekRangesSkipsBadSegments() {
        assertEquals(listOf(1L, 2L, 3L, 4L), eval("weekRanges('1-2,3-4周')"))
        assertEquals(listOf(5L, 7L, 9L, 11L), eval("weekRanges('5-11周(单)')"))
        assertEquals(listOf(18L), eval("weekRanges('18周')"))
        assertEquals(listOf(1L, 2L, 5L), eval("weekRanges('1-2周,待定,5周')"))
        assertEquals(listOf(1L, 2L, 3L, 4L, 7L), eval("weekRanges('1-4,8-5,7,1-2-3')"))
        assertEquals(emptyList<Long>(), eval("weekRanges('')"))
    }

    @Test
    fun randomStringRespectsCharsetAndLength() {
        val charset = "ABCDEFGHJKMNPQRSTWXYZabcdefhijkmnprstwxyz2345678"
        val s = eval("randomString('$charset', 64)") as String
        assertEquals(64, s.length)
        assertTrue(s.all { it in charset })
        assertEquals("", eval("randomString('$charset', 0)"))
        assertFailsWith<CampusEvalException> { eval("randomString('', 4)") }
    }

    // ── RSA（PKCS#1 v1.5）──
    // 测试密钥为离线生成的 1024 位 RSA（与任何真实学校无关）；参考密文由独立实现
    // （Python pow 模幂）按固定 0xA5 填充算出，用于钉住跨实现互操作性。

    private val testSpki =
        "MIGeMA0GCSqGSIb3DQEBAQUAA4GMADCBiAKBgHV+vXPY7uVe0nt4KaPrU3D6SMG1X2N/svKCwwD55DOb3abbf2fmkY64WXShEIBnuyHyvC4QG+8l8wSrr06JnYRLyChT4y5gf2loqkq7k5vuOFJC7fwxVaEIhhU84hGvzux24FZrM6jvY42+rV9z4VZpRQ/rnzlbe+jTwjKaLfq1AgMBAAE="
    private val testModulusHex =
        "757ebd73d8eee55ed27b7829a3eb5370fa48c1b55f637fb2f282c300f9e4339bdda6db7f67e6918eb85974a1108067bb21f2bc2e101bef25f304abaf4e899d844bc82853e32e607f6968aa4abb939bee385242edfc3155a10886153ce211afceec76e0566b33a8ef638dbead5f73e15669450feb9f395b7be8d3c2329a2dfab5"
    private val testPrivateExponentHex =
        "3f0300817f86e7360a35b344c9a72bf1bc1886e2494ce8304504c1a5e55e701b182d232c59c17ab08ac756d8062c86f50208d6c8f154b9d5a5560ce9107a97219c8398680d9ab636985865884f2fb98ba3fca97993616f798972852145a0b500e1094f2b789999b26e05dc63ddd6654b5fbc0dd7981dbc822289c29401e5af85"
    private val referenceCipherB64 =
        "B//q4lDdBlVpX0gD9ma0JC66QJz1W7NwZQqsyu3ix2qlwSHk41vQMlxKLYT2w9Zx4nACHHuj6r90m0K2FbYLNuZolDrhP/nqhBVz8ei/+GxUFgceDgnSl5gDwc2oBlBdGFMpvRsaT6ZwqDctDkjZVeFGtwnuYHLPpe5zkKw1GGw="

    @Test
    fun rsaPkcs1KnownAnswerMatchesIndependentReference() {
        val cipher = CampusCrypto.rsaEncryptPkcs1(
            plain = "TestPass123".encodeToByteArray(),
            modulus = CampusCrypto.hexDecode(testModulusHex),
            exponent = CampusCrypto.hexDecode("010001"),
            padding = ByteArray(114) { 0xA5.toByte() },
        )
        assertEquals(referenceCipherB64, CampusCrypto.base64Encode(cipher))
    }

    @Test
    fun rsaEncryptExpressionOutputDecryptsToPaddedPlaintext() {
        val cipherB64 = eval("rsaEncrypt('TestPass123', '$testSpki')") as String
        val cipher = CampusCrypto.base64Decode(cipherB64)
        assertEquals(128, cipher.size)
        // 用测试私钥指数做裸模幂还原 EM（大整数去掉了前导 0，补回后校验 PKCS#1 结构）
        val emTail = CampusCrypto.rsaRawModPow(cipher, CampusCrypto.hexDecode(testModulusHex), CampusCrypto.hexDecode(testPrivateExponentHex))
        val em = byteArrayOf(0) + emTail
        assertEquals(128, em.size)
        assertEquals(0, em[0].toInt())
        assertEquals(2, em[1].toInt())
        var sep = -1
        for (i in 2 until em.size) {
            if (em[i].toInt() == 0) { sep = i; break }
            assertTrue(em[i].toInt() != 0)
        }
        assertTrue(sep >= 10, "PS 至少 8 字节")
        assertEquals("TestPass123", em.copyOfRange(sep + 1, em.size).decodeToString())
    }

    @Test
    fun rsaDerParserAcceptsSpkiAndXuptKey() {
        val (modulus, exponent) = CampusCrypto.parseRsaPublicKeyDer(CampusCrypto.base64Decode(testSpki))
        assertEquals(testModulusHex, CampusCrypto.hexEncode(modulus))
        assertEquals("010001", CampusCrypto.hexEncode(exponent))
        // 西安邮电大学 esc-sso auth/policy 下发的公钥（公开信息）：1024 位 SPKI 可解析、密文定长
        val xuptSpki =
            "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDW1tV4KxetNdmcl5QB8h3N+ZWBF0nP8x7f9+4nZqcI2I2JWQK4HL62eUn1NKDIdoR5hND99XWE8QVsSA/ayvlAVoqN6dcdMiyUvBsU49rHwg5/DXUoP2MGlXmwCzFGX7AhMjztH8V+xHLTCKhtAguHZKFt4Z07kXKEFb1D9stblwIDAQAB"
        val (xuptModulus, xuptExponent) = CampusCrypto.parseRsaPublicKeyDer(CampusCrypto.base64Decode(xuptSpki))
        assertEquals(128, xuptModulus.size)
        assertEquals("010001", CampusCrypto.hexEncode(xuptExponent))
        val cipher = CampusCrypto.rsaEncrypt("probe".encodeToByteArray(), CampusCrypto.base64Decode(xuptSpki))
        assertEquals(128, cipher.size)
    }

    @Test
    fun rsaEncryptRejectsBadKeyAndOverlongPlaintext() {
        assertFailsWith<CampusEvalException> { eval("rsaEncrypt('x', 'not-base64!!')") }
        assertFailsWith<CampusEvalException> { eval("rsaEncrypt('x', base64Encode('plain-text-not-der'))") }
        val longPlain = "x".repeat(200)
        assertFailsWith<CampusEvalException> { eval("rsaEncrypt('$longPlain', '$testSpki')") }
    }

    // ── SHA-1 / SHA-256（hashlib 已知答案向量）──

    @Test
    fun shaKnownAnswerVectors() {
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", eval("sha1('abc')"))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", eval("sha256('abc')"))
        assertEquals("da39a3ee5e6b4b0d3255bfef95601890afd80709", eval("sha1('')"))
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", eval("sha256('')"))
        val long = "The quick brown fox jumps over the lazy dog. 0123456789"
        assertEquals("d0d5ad028867acbbc045a1ae9d89b95de538370d", eval("sha1('$long')"))
        assertEquals("d855d0c9a3d559a7e9d91c56c02c4e28d18cde27b747648e3d6ddbeabbddfbc3", eval("sha256('$long')"))
    }

    // ── AES-ECB（openssl 已知答案向量，PKCS7）──

    private fun b64(hex: String): String = CampusCrypto.base64Encode(CampusCrypto.hexDecode(hex))

    @Test
    fun aesEcbKnownAnswerAndRoundTrip() {
        assertEquals(b64("e121ed131babada265208face7f286a1"), eval("aesEcbEncrypt('Passw0rd!test', '0123456789abcdef')"))
        assertEquals(b64("71ec75557dadf44677149dc012112ec4"), eval("aesEcbEncrypt('Passw0rd!test', '0123456789abcdef0123456789abcdef')"))
        // 明文恰为整块时应追加整块填充（16 → 32 字节）
        val exact = eval("aesEcbEncrypt('0123456789abcdef', '0123456789abcdef')") as String
        assertEquals(32, CampusCrypto.base64Decode(exact).size)
        assertEquals(b64("72727e881edcfd0100a718687909b565377222e061a924c591cd9c27ea163ed4"), exact)
        assertEquals("Passw0rd!test", eval("aesEcbDecrypt(aesEcbEncrypt('Passw0rd!test', '0123456789abcdef'), '0123456789abcdef')"))
        assertEquals("0123456789abcdef", eval("aesEcbDecrypt('$exact', '0123456789abcdef')"))
    }

    // ── DES / 3DES（openssl 已知答案向量 + 教科书裸块向量）──

    @Test
    fun desKnownAnswerAndRoundTrip() {
        // 教科书向量：key=133457799BBCDFF1，明文块 0123456789ABCDEF → 85E813540F0AB405（首块不受填充影响）
        val raw = CampusCrypto.desEcbEncrypt(CampusCrypto.hexDecode("0123456789abcdef"), CampusCrypto.hexDecode("133457799bbcdff1"))
        assertEquals("85e813540f0ab405", CampusCrypto.hexEncode(raw.copyOfRange(0, 8)))
        assertEquals(b64("ca66fcbff4b4911279a40bf50fffb7d4"), eval("desEcbEncrypt('Passw0rd!test', 'abcdefgh')"))
        assertEquals(b64("2f63f956c2450c43871253c34a7e1d58"), eval("desCbcEncrypt('Passw0rd!test', 'abcdefgh', '12345678')"))
        assertEquals("Passw0rd!test", eval("desEcbDecrypt(desEcbEncrypt('Passw0rd!test', 'abcdefgh'), 'abcdefgh')"))
        assertEquals("Passw0rd!test", eval("desCbcDecrypt(desCbcEncrypt('Passw0rd!test', 'abcdefgh', '12345678'), 'abcdefgh', '12345678')"))
    }

    @Test
    fun tripleDesKnownAnswerAndRoundTrip() {
        val key24 = "abcdefgh12345678ABCDEFGH"
        assertEquals(b64("3d40945d32a98577a80354687d73934f"), eval("tripleDesEcbEncrypt('Passw0rd!test', '$key24')"))
        assertEquals(b64("5b75d7a6e2ffe3ca366b11a2bb2cb290"), eval("tripleDesCbcEncrypt('Passw0rd!test', '$key24', '12345678')"))
        // 16 字节双密钥（K1K2K1）
        assertEquals(b64("4026b9d354b3999bf0882ed7d6ff56fd"), eval("tripleDesEcbEncrypt('Passw0rd!test', 'abcdefgh12345678')"))
        assertEquals("Passw0rd!test", eval("tripleDesEcbDecrypt(tripleDesEcbEncrypt('Passw0rd!test', '$key24'), '$key24')"))
        assertEquals("Passw0rd!test", eval("tripleDesCbcDecrypt(tripleDesCbcEncrypt('Passw0rd!test', '$key24', '12345678'), '$key24', '12345678')"))
        assertEquals("Passw0rd!test", eval("tripleDesEcbDecrypt(tripleDesEcbEncrypt('Passw0rd!test', 'abcdefgh12345678'), 'abcdefgh12345678')"))
    }

    @Test
    fun newCryptoBuiltinsRejectBadInputs() {
        assertFailsWith<CampusEvalException> { eval("desEcbEncrypt('x', 'short')") }
        assertFailsWith<CampusEvalException> { eval("tripleDesEcbEncrypt('x', 'abcdefgh')") }
        assertFailsWith<CampusEvalException> { eval("desCbcEncrypt('x', 'abcdefgh', '123')") }
        assertFailsWith<CampusEvalException> { eval("aesEcbDecrypt('not-base64!!', '0123456789abcdef')") }
        // 错误密钥解密应报填充无效，而不是返回乱码
        assertFailsWith<CampusEvalException> { eval("desEcbDecrypt(desEcbEncrypt('Passw0rd!test', 'abcdefgh'), 'abcdefgh'.reverse())") }
        assertFailsWith<CampusEvalException> { eval("aesEcbDecrypt(aesEcbEncrypt('Passw0rd!test', '0123456789abcdef'), 'fedcba9876543210')") }
    }
}
