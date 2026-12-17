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
}