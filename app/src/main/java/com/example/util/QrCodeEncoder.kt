package com.example.util

import java.nio.charset.StandardCharsets

/**
 * Pure-Kotlin QR Code Matrix encoder (ISO/IEC 18004, Byte Mode, Level L, Version 2/3)
 * so invite codes generate genuine scannable QR matrices with zero external dependencies.
 */
object QrCodeEncoder {

    private val EXP = IntArray(512)
    private val LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            EXP[i] = x
            LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11d
        }
        for (i in 255 until 512) EXP[i] = EXP[i - 255]
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return EXP[LOG[a] + LOG[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = EXP[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun rsEncode(data: ByteArray, eccLen: Int): ByteArray {
        val gen = rsGeneratorPoly(eccLen)
        val ecc = IntArray(eccLen)
        for (b in data) {
            val factor = (b.toInt() and 0xFF) xor ecc[0]
            System.arraycopy(ecc, 1, ecc, 0, eccLen - 1)
            ecc[eccLen - 1] = 0
            for (j in 0 until eccLen) {
                ecc[j] = ecc[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return ByteArray(eccLen) { ecc[it].toByte() }
    }

    fun encode(content: String): Array<BooleanArray> {
        val raw = content.toByteArray(StandardCharsets.UTF_8)
        // Version 2-L holds 32 bytes (25x25); Version 3-L holds 53 bytes (29x29)
        val useV3 = raw.size > 32
        val payload = if (raw.size > 53) raw.copyOf(53) else raw
        val version = if (useV3) 3 else 2
        val size = 17 + version * 4
        val totalDataCodewords = if (useV3) 55 else 34
        val eccCodewords = if (useV3) 15 else 10
        val alignCenter = if (useV3) 22 else 18

        // Build bitstream: Byte mode (0100), 8-bit length, payload, terminator, padding
        val bits = ArrayList<Int>(totalDataCodewords * 8)
        fun pushBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits.add((value shr i) and 1)
        }
        pushBits(0b0100, 4)
        pushBits(payload.size, 8)
        for (b in payload) pushBits(b.toInt() and 0xFF, 8)
        val maxDataBits = totalDataCodewords * 8
        val termLen = minOf(4, maxDataBits - bits.size)
        repeat(termLen) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val dataBytes = ByteArray(totalDataCodewords)
        var byteIdx = 0
        var i = 0
        while (i < bits.size && byteIdx < totalDataCodewords) {
            var v = 0
            for (k in 0 until 8) v = (v shl 1) or bits[i + k]
            dataBytes[byteIdx++] = v.toByte()
            i += 8
        }
        val padBytes = byteArrayOf(0xEC.toByte(), 0x11.toByte())
        var p = 0
        while (byteIdx < totalDataCodewords) {
            dataBytes[byteIdx++] = padBytes[p % 2]
            p++
        }

        val eccBytes = rsEncode(dataBytes, eccCodewords)
        val allBytes = dataBytes + eccBytes
        val allBits = ArrayList<Boolean>(allBytes.size * 8)
        for (b in allBytes) {
            val v = b.toInt() and 0xFF
            for (k in 7 downTo 0) allBits.add(((v shr k) and 1) == 1)
        }

        val matrix = Array(size) { BooleanArray(size) }
        val reserved = Array(size) { BooleanArray(size) }

        fun setModule(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                matrix[r][c] = dark
                reserved[r][c] = true
            }
        }

        fun drawFinder(row: Int, col: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = row + dr
                    val c = col + dc
                    if (r !in 0 until size || c !in 0 until size) continue
                    val inOuter = dr in 0..6 && dc in 0..6
                    val dark = inOuter && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 ||
                            (dr in 2..4 && dc in 2..4)
                        )
                    setModule(r, c, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        // Timing patterns
        for (k in 8 until size - 8) {
            setModule(6, k, k % 2 == 0)
            setModule(k, 6, k % 2 == 0)
        }

        // Alignment pattern
        for (dr in -2..2) {
            for (dc in -2..2) {
                val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                setModule(alignCenter + dr, alignCenter + dc, dist != 1)
            }
        }

        // Dark module
        setModule(size - 8, 8, true)

        // Reserve format info slots
        for (k in 0..8) {
            if (!reserved[8][k]) reserved[8][k] = true
            if (!reserved[k][8]) reserved[k][8] = true
        }
        for (k in 0..7) {
            if (!reserved[8][size - 1 - k]) reserved[8][size - 1 - k] = true
            if (!reserved[size - 1 - k][8]) reserved[size - 1 - k][8] = true
        }

        // Place data bits (zigzag upward/downward from bottom-right)
        var bitPtr = 0
        var col = size - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col--
            val rows = if (upward) (size - 1 downTo 0) else (0 until size)
            for (r in rows) {
                for (dc in 0..1) {
                    val c = col - dc
                    if (!reserved[r][c]) {
                        val rawBit = if (bitPtr < allBits.size) allBits[bitPtr++] else false
                        // Mask pattern 0: (r + c) % 2 == 0
                        val masked = if ((r + c) % 2 == 0) !rawBit else rawBit
                        matrix[r][c] = masked
                    }
                }
            }
            col -= 2
            upward = !upward
        }

        // Format info for ECC Level L (01) + Mask 0 (000) -> 0x77C4 (15 bits, MSB first)
        val formatBits = 0x77C4
        val topLeftRows = intArrayOf(8, 8, 8, 8, 8, 8, 8, 8, 7, 5, 4, 3, 2, 1, 0)
        val topLeftCols = intArrayOf(0, 1, 2, 3, 4, 5, 7, 8, 8, 8, 8, 8, 8, 8, 8)
        for (idx in 0 until 15) {
            val bit = ((formatBits shr (14 - idx)) and 1) == 1
            matrix[topLeftRows[idx]][topLeftCols[idx]] = bit
            if (idx < 7) {
                matrix[size - 1 - idx][8] = bit
            } else {
                matrix[8][size - 15 + idx] = bit
            }
        }

        return matrix
    }
}
