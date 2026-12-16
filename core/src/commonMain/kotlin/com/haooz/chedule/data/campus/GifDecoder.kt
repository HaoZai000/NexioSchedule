package com.haooz.chedule.data.campus

/** 解码后的位图（行优先 ARGB）；验证码识别只需要基础 GIF 解码，避免依赖平台图像库。 */
internal class GifBitmap(val width: Int, val height: Int, val pixels: IntArray)

/** 极简 GIF87a/89a 解码器：单帧/多帧覆盖、全局/局部调色板、透明色、隔行扫描。 */
internal object GifDecoder {
    private const val MAX_PIXELS = 4_000_000

    fun decode(bytes: ByteArray): GifBitmap? {
        if (bytes.size < 13) return null
        if (!(bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte())) return null
        var pos = 6
        val width = readU16(bytes, pos); pos += 2
        val height = readU16(bytes, pos); pos += 2
        if (width <= 0 || height <= 0 || width.toLong() * height > MAX_PIXELS) return null
        val packed = bytes[pos++].toInt() and 0xFF
        val backgroundIndex = bytes[pos++].toInt() and 0xFF
        pos++ // pixel aspect ratio

        var globalPalette: IntArray? = null
        if (packed and 0x80 != 0) {
            val size = 1 shl ((packed and 0x07) + 1)
            globalPalette = readPalette(bytes, pos, size) ?: return null
            pos += size * 3
        }

        val canvas = IntArray(width * height) { 0xFF000000.toInt() }
        var transparentIndex = -1
        var frameCount = 0

        while (pos < bytes.size) {
            val introducer = bytes[pos++].toInt() and 0xFF
            when (introducer) {
                0x3B -> break // trailer
                0x21 -> { // extension
                    if (pos >= bytes.size) return null
                    val label = bytes[pos++].toInt() and 0xFF
                    if (label == 0xF9 && pos < bytes.size) {
                        val blockSize = bytes[pos++].toInt() and 0xFF
                        if (blockSize >= 4 && pos + blockSize <= bytes.size) {
                            val gcePacked = bytes[pos].toInt() and 0xFF
                            val trans = bytes[pos + 3].toInt() and 0xFF
                            transparentIndex = if (gcePacked and 0x01 != 0) trans else -1
                        }
                        pos += blockSize
                        pos = skipSubBlocks(bytes, pos)
                    } else {
                        pos = skipSubBlocks(bytes, pos)
                    }
                }
                0x2C -> { // image descriptor
                    if (pos + 9 > bytes.size) return null
                    val left = readU16(bytes, pos); pos += 2
                    val top = readU16(bytes, pos); pos += 2
                    val frameW = readU16(bytes, pos); pos += 2
                    val frameH = readU16(bytes, pos); pos += 2
                    val imagePacked = bytes[pos++].toInt() and 0xFF
                    if (frameW <= 0 || frameH <= 0 || frameW.toLong() * frameH > MAX_PIXELS) return null

                    var palette = globalPalette
                    if (imagePacked and 0x80 != 0) {
                        val size = 1 shl ((imagePacked and 0x07) + 1)
                        val local = readPalette(bytes, pos, size) ?: return null
                        pos += size * 3
                        palette = local
                    }
                    val colorTable = palette ?: return null
                    val interlaced = imagePacked and 0x40 != 0
                    if (pos >= bytes.size) return null
                    val minCodeSize = bytes[pos++].toInt() and 0xFF
                    if (minCodeSize !in 2..11) return null
                    val data = readSubBlocksBytes(bytes, pos) ?: return null
                    pos = data.nextPos
                    val indices = lzwDecode(data.bytes, minCodeSize) ?: return null
                    if (indices.size < frameW * frameH) return null

                    if (!interlaced) {
                        for (y in 0 until frameH) {
                            val dstY = top + y
                            if (dstY !in 0 until height) continue
                            for (x in 0 until frameW) {
                                val dstX = left + x
                                if (dstX !in 0 until width) continue
                                canvas[dstY * width + dstX] = colorAt(colorTable, indices[y * frameW + x], transparentIndex)
                            }
                        }
                    } else {
                        val passes = intArrayOf(0, 8, 4, 8, 2, 4, 1, 2)
                        var sourceRow = 0
                        var p = 0
                        while (p < passes.size) {
                            val start = passes[p]
                            val step = passes[p + 1]
                            p += 2
                            var y = start
                            while (y < frameH) {
                                val dstY = top + y
                                val srcRowOffset = sourceRow * frameW
                                if (dstY in 0 until height) {
                                    for (x in 0 until frameW) {
                                        val dstX = left + x
                                        if (dstX !in 0 until width) continue
                                        canvas[dstY * width + dstX] = colorAt(colorTable, indices[srcRowOffset + x], transparentIndex)
                                    }
                                }
                                sourceRow++
                                y += step
                            }
                        }
                    }
                    frameCount++
                }
                else -> return null
            }
        }
        if (frameCount == 0) return null
        return GifBitmap(width, height, canvas)
    }

    private fun colorAt(palette: IntArray, index: Int, transparentIndex: Int): Int {
        // 透明像素保留调色板 RGB、alpha 置 0，与 Android BitmapFactory 解 GIF 后 getPixel 的行为一致
        val rgb = palette.getOrElse(index) { 0 }
        return if (index == transparentIndex) rgb and 0x00FFFFFF else rgb or 0xFF000000.toInt()
    }

    private fun readPalette(bytes: ByteArray, start: Int, count: Int): IntArray? {
        if (start + count * 3 > bytes.size) return null
        val palette = IntArray(count)
        var p = start
        for (i in 0 until count) {
            val r = bytes[p++].toInt() and 0xFF
            val g = bytes[p++].toInt() and 0xFF
            val b = bytes[p++].toInt() and 0xFF
            palette[i] = (r shl 16) or (g shl 8) or b
        }
        return palette
    }

    private fun readU16(bytes: ByteArray, pos: Int): Int =
        (bytes[pos].toInt() and 0xFF) or ((bytes[pos + 1].toInt() and 0xFF) shl 8)

    private fun skipSubBlocks(bytes: ByteArray, start: Int): Int {
        var pos = start
        while (pos < bytes.size) {
            val size = bytes[pos++].toInt() and 0xFF
            if (size == 0) return pos
            pos += size
        }
        return pos
    }

    private class SubBlocks(val bytes: ByteArray, val nextPos: Int)

    private fun readSubBlocksBytes(bytes: ByteArray, start: Int): SubBlocks? {
        var pos = start
        val chunks = ArrayList<ByteArray>()
        var total = 0
        while (pos < bytes.size) {
            val size = bytes[pos++].toInt() and 0xFF
            if (size == 0) {
                val out = ByteArray(total)
                var offset = 0
                for (chunk in chunks) {
                    chunk.copyInto(out, offset)
                    offset += chunk.size
                }
                return SubBlocks(out, pos)
            }
            if (pos + size > bytes.size) return null
            chunks.add(bytes.copyOfRange(pos, pos + size))
            total += size
            pos += size
        }
        return null
    }

    private fun lzwDecode(data: ByteArray, minCodeSize: Int): IntArray? {
        val clearCode = 1 shl minCodeSize
        val endCode = clearCode + 1
        val dictionary = ArrayList<IntArray>(4096)
        var codeSize = minCodeSize + 1
        var previous: IntArray? = null
        val output = ArrayList<Int>()

        fun reset() {
            dictionary.clear()
            for (i in 0 until clearCode) dictionary.add(intArrayOf(i))
            dictionary.add(IntArray(0)) // clear 占位
            dictionary.add(IntArray(0)) // end 占位
            codeSize = minCodeSize + 1
            previous = null
        }

        reset()
        var bitBuffer = 0
        var bitCount = 0
        var bytePos = 0

        fun readCode(): Int? {
            while (bitCount < codeSize) {
                if (bytePos >= data.size) return null
                bitBuffer = bitBuffer or ((data[bytePos++].toInt() and 0xFF) shl bitCount)
                bitCount += 8
            }
            val mask = (1 shl codeSize) - 1
            val code = bitBuffer and mask
            bitBuffer = bitBuffer ushr codeSize
            bitCount -= codeSize
            return code
        }

        while (true) {
            val code = readCode() ?: break
            if (code == clearCode) {
                reset()
                continue
            }
            if (code == endCode) break
            val entry: IntArray
            if (code < dictionary.size) {
                entry = dictionary[code]
            } else if (code == dictionary.size && previous != null) {
                val prev = previous!!
                entry = IntArray(prev.size + 1)
                prev.copyInto(entry, 0)
                entry[prev.size] = prev[0]
            } else {
                return null
            }
            for (value in entry) {
                output.add(value)
                if (output.size > MAX_PIXELS * 2) return null
            }
            val prev = previous
            if (prev != null && dictionary.size < 4096) {
                val next = IntArray(prev.size + 1)
                prev.copyInto(next, 0)
                next[prev.size] = entry[0]
                dictionary.add(next)
                if (dictionary.size == (1 shl codeSize) && codeSize < 12) codeSize++
            }
            previous = entry
        }
        val out = IntArray(output.size)
        for (i in output.indices) out[i] = output[i]
        return out
    }
}
