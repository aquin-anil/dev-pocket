package com.example.domain

/**
 * Pure Kotlin QR Code matrix generator (ISO/IEC 18004, Byte mode, ECC Level M, Versions 1-6).
 * Generates real, scannable QR matrices with Reed-Solomon GF(256) error correction and optimal mask selection.
 */
object QrCodeGenerator {
    data class QrMatrix(val size: Int, val modules: BooleanArray)

    private data class VersionSpec(
        val version: Int,
        val totalCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val numBlocks: Int,
        val maxDataBytes: Int,
        val alignmentCenters: IntArray
    )

    // ECC Level M specs for Versions 1..6 (Byte mode)
    private val SPECS = listOf(
        VersionSpec(1, 26, 10, 1, 14, intArrayOf()),
        VersionSpec(2, 44, 16, 1, 26, intArrayOf(6, 18)),
        VersionSpec(3, 70, 26, 1, 42, intArrayOf(6, 22)),
        VersionSpec(4, 100, 18, 2, 62, intArrayOf(6, 26)),
        VersionSpec(5, 134, 24, 2, 84, intArrayOf(6, 30)),
        VersionSpec(6, 172, 16, 4, 106, intArrayOf(6, 34))
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x >= 256) x = x xor 0x11d
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = GF_EXP[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun rsComputeRemainder(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGeneratorPoly(ecLen)
        val res = IntArray(data.size + ecLen)
        System.arraycopy(data, 0, res, 0, data.size)
        for (i in data.indices) {
            val factor = res[i]
            if (factor != 0) {
                for (j in gen.indices) {
                    res[i + j] = res[i + j] xor gfMul(gen[j], factor)
                }
            }
        }
        return res.copyOfRange(data.size, res.size)
    }

    fun generate(text: String): Result<QrMatrix> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty()) return Result.failure(IllegalArgumentException("Input cannot be empty."))
        val spec = SPECS.firstOrNull { bytes.size <= it.maxDataBytes }
            ?: return Result.failure(IllegalArgumentException("Text too long (${bytes.size} bytes). Max supported is 106 UTF-8 bytes."))

        val dataCapacityBits = (spec.totalCodewords - spec.ecCodewordsPerBlock * spec.numBlocks) * 8
        val dataCodewordsCount = dataCapacityBits / 8

        // Build bit stream: Mode 0100 (Byte), 8-bit length, payload, terminator, padding
        val bits = ArrayList<Int>(dataCapacityBits)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }
        appendBits(0b0100, 4)
        appendBits(bytes.size, 8)
        for (b in bytes) appendBits(b.toInt() and 0xFF, 8)
        val termLen = minOf(4, dataCapacityBits - bits.size)
        repeat(termLen) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)
        var padByteIdx = 0
        while (bits.size < dataCapacityBits) {
            appendBits(if (padByteIdx % 2 == 0) 0xEC else 0x11, 8)
            padByteIdx++
        }

        val dataBytes = IntArray(dataCodewordsCount) { i ->
            var v = 0
            for (b in 0 until 8) v = (v shl 1) or bits[i * 8 + b]
            v
        }

        // Split into blocks & compute Reed-Solomon EC codewords
        val shortBlockDataLen = dataCodewordsCount / spec.numBlocks
        val longBlocksCount = dataCodewordsCount % spec.numBlocks
        val dataBlocks = ArrayList<IntArray>(spec.numBlocks)
        val ecBlocks = ArrayList<IntArray>(spec.numBlocks)
        var offset = 0
        for (b in 0 until spec.numBlocks) {
            val len = shortBlockDataLen + if (b >= spec.numBlocks - longBlocksCount) 1 else 0
            val block = dataBytes.copyOfRange(offset, offset + len)
            offset += len
            dataBlocks.add(block)
            ecBlocks.add(rsComputeRemainder(block, spec.ecCodewordsPerBlock))
        }

        // Interleave codewords
        val finalCodewords = ArrayList<Int>(spec.totalCodewords)
        val maxDataLen = shortBlockDataLen + if (longBlocksCount > 0) 1 else 0
        for (i in 0 until maxDataLen) {
            for (block in dataBlocks) {
                if (i < block.size) finalCodewords.add(block[i])
            }
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (ec in ecBlocks) finalCodewords.add(ec[i])
        }

        val size = spec.version * 4 + 17
        val modules = BooleanArray(size * size)
        val isFunction = BooleanArray(size * size)

        fun setFunc(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until size && y in 0 until size) {
                modules[y * size + x] = dark
                isFunction[y * size + x] = true
            }
        }

        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    val x = cx + dx
                    val y = cy + dy
                    if (x in 0 until size && y in 0 until size) {
                        setFunc(x, y, dist != 2 && dist != 4)
                    }
                }
            }
        }

        drawFinder(3, 3)
        drawFinder(size - 4, 3)
        drawFinder(3, size - 4)

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (cy in centers) {
            for (cx in centers) {
                if (isFunction[cy * size + cx]) continue
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                        setFunc(cx + dx, cy + dy, dist != 1)
                    }
                }
            }
        }

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = i % 2 == 0
            if (!isFunction[6 * size + i]) setFunc(i, 6, dark)
            if (!isFunction[i * size + 6]) setFunc(6, i, dark)
        }

        // Reserve format info areas & dark module
        for (i in 0..8) {
            if (!isFunction[8 * size + i]) setFunc(i, 8, false)
            if (!isFunction[i * size + 8]) setFunc(8, i, false)
        }
        for (i in size - 8 until size) {
            if (!isFunction[8 * size + i]) setFunc(i, 8, false)
            if (!isFunction[i * size + 8]) setFunc(8, i, false)
        }
        setFunc(8, size - 8, true)

        // Place data bits in zig-zag
        var bitIdx = 0
        val totalBits = finalCodewords.size * 8
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right--
            for (vert in 0 until size) {
                for (j in 0 until 2) {
                    val x = right - j
                    val upward = ((right + 1) and 2) == 0
                    val y = if (upward) size - 1 - vert else vert
                    if (!isFunction[y * size + x]) {
                        val dark = if (bitIdx < totalBits) {
                            val cw = finalCodewords[bitIdx / 8]
                            ((cw ushr (7 - (bitIdx % 8))) and 1) == 1
                        } else {
                            false
                        }
                        modules[y * size + x] = dark
                        bitIdx++
                    }
                }
            }
            right -= 2
        }

        // Try all 8 masks and pick lowest penalty
        var bestMask = 0
        var lowestPenalty = Int.MAX_VALUE
        var bestModules = modules

        for (mask in 0 until 8) {
            val candidate = modules.clone()
            for (y in 0 until size) {
                for (x in 0 until size) {
                    if (!isFunction[y * size + x]) {
                        val invert = when (mask) {
                            0 -> (x + y) % 2 == 0
                            1 -> y % 2 == 0
                            2 -> x % 3 == 0
                            3 -> (x + y) % 3 == 0
                            4 -> (y / 2 + x / 3) % 2 == 0
                            5 -> (x * y) % 2 + (x * y) % 3 == 0
                            6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
                            else -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
                        }
                        if (invert) candidate[y * size + x] = !candidate[y * size + x]
                    }
                }
            }
            applyFormatBits(candidate, size, mask)
            val penalty = computePenalty(candidate, size)
            if (penalty < lowestPenalty) {
                lowestPenalty = penalty
                bestMask = mask
                bestModules = candidate
            }
        }
        applyFormatBits(bestModules, size, bestMask)
        return Result.success(QrMatrix(size, bestModules))
    }

    private fun applyFormatBits(modules: BooleanArray, size: Int, mask: Int) {
        // ECC Level M = 00
        val data = (0b00 shl 3) or mask
        var rem = data
        for (i in 0 until 10) {
            rem = (rem shl 1) xor (((rem ushr 9) and 1) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        for (i in 0..5) modules[8 * size + i] = ((bits ushr i) and 1) == 1
        modules[8 * size + 7] = ((bits ushr 6) and 1) == 1
        modules[8 * size + 8] = ((bits ushr 7) and 1) == 1
        modules[7 * size + 8] = ((bits ushr 8) and 1) == 1
        for (i in 9..14) modules[(14 - i) * size + 8] = ((bits ushr i) and 1) == 1

        for (i in 0..7) modules[(size - 1 - i) * size + 8] = ((bits ushr i) and 1) == 1
        for (i in 8..14) modules[8 * size + (size - 15 + i)] = ((bits ushr i) and 1) == 1
    }

    private fun computePenalty(modules: BooleanArray, size: Int): Int {
        var penalty = 0
        for (y in 0 until size) {
            var run = 1
            for (x in 1 until size) {
                if (modules[y * size + x] == modules[y * size + x - 1]) {
                    run++
                    if (run == 5) penalty += 3 else if (run > 5) penalty += 1
                } else {
                    run = 1
                }
            }
        }
        for (x in 0 until size) {
            var run = 1
            for (y in 1 until size) {
                if (modules[y * size + x] == modules[(y - 1) * size + x]) {
                    run++
                    if (run == 5) penalty += 3 else if (run > 5) penalty += 1
                } else {
                    run = 1
                }
            }
        }
        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val c = modules[y * size + x]
                if (c == modules[y * size + x + 1] &&
                    c == modules[(y + 1) * size + x] &&
                    c == modules[(y + 1) * size + x + 1]
                ) {
                    penalty += 3
                }
            }
        }
        return penalty
    }
}
