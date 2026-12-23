package com.haooz.chedule.data.util

/** FNV-1a 64 位散列：跨平台确定、无随机盐，用于课程 id 与按课程名稳定配色。 */
fun fnv1a64(text: String): Long {
    var hash = -0x340d631b7bdddcdbL // 0xcbf29ce484222325
    for (byte in text.encodeToByteArray()) {
        hash = hash xor (byte.toLong() and 0xFF)
        hash *= 0x100000001b3L
    }
    return hash
}

fun fnv1a64Hex(text: String): String = fnv1a64(text).toULong().toString(16).padStart(16, '0')