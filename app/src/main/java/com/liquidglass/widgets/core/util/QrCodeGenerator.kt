package com.liquidglass.widgets.core.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import java.nio.charset.StandardCharsets

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code (Byte mode, ECC-L, Versions 1..20) generator
 * supporting up to 858 UTF-8 bytes with BCH format/version info and Reed-Solomon ECC.
 * Zero external dependencies.
 */
object QrCodeGenerator {
    // {totalCodewords, dataCodewords, ecPerBlock, totalBlocks}
    private val V_SPEC = arrayOf(
        intArrayOf(0, 0, 0, 0),
        intArrayOf(26, 19, 7, 1),    // V1  (21x21)
        intArrayOf(44, 34, 10, 1),   // V2  (25x25)
        intArrayOf(70, 55, 15, 1),   // V3  (29x29)
        intArrayOf(100, 80, 20, 1),  // V4  (33x33)
        intArrayOf(134, 108, 26, 1), // V5  (37x37)
        intArrayOf(172, 136, 18, 2), // V6  (41x41)
        intArrayOf(196, 156, 20, 2), // V7  (45x45)
        intArrayOf(242, 194, 24, 2), // V8  (49x49)
        intArrayOf(292, 232, 30, 2), // V9  (53x53)
        intArrayOf(346, 274, 18, 4), // V10 (57x57)
        intArrayOf(404, 324, 20, 4), // V11 (61x61)
        intArrayOf(466, 370, 24, 4), // V12 (65x65)
        intArrayOf(532, 428, 26, 4), // V13 (69x69)
        intArrayOf(581, 461, 30, 4), // V14 (73x73)
        intArrayOf(655, 523, 22, 6), // V15 (77x77)
        intArrayOf(733, 589, 24, 6), // V16 (81x81)
        intArrayOf(815, 647, 28, 6), // V17 (85x85)
        intArrayOf(901, 721, 30, 6), // V18 (89x89)
        intArrayOf(991, 795, 28, 7), // V19 (93x93)
        intArrayOf(1085, 861, 28, 8) // V20 (97x97)
    )

    private val ALIGN_COORDS = arrayOf(
        intArrayOf(),
        intArrayOf(),
        intArrayOf(6, 18),
        intArrayOf(6, 22),
        intArrayOf(6, 26),
        intArrayOf(6, 30),
        intArrayOf(6, 34),
        intArrayOf(6, 22, 38),
        intArrayOf(6, 24, 42),
        intArrayOf(6, 26, 46),
        intArrayOf(6, 28, 50),
        intArrayOf(6, 30, 54),
        intArrayOf(6, 32, 58),
        intArrayOf(6, 34, 62),
        intArrayOf(6, 26, 46, 66),
        intArrayOf(6, 26, 48, 70),
        intArrayOf(6, 26, 50, 74),
        intArrayOf(6, 30, 54, 78),
        intArrayOf(6, 30, 56, 82),
        intArrayOf(6, 30, 58, 86),
        intArrayOf(6, 34, 62, 90)
    )

    private val VERSION_INFO = intArrayOf(
        0, 0, 0, 0, 0, 0, 0,
        0x07C94, 0x085BC, 0x09A99, 0x0A4D3, 0x0BBF6, 0x0C762, 0x0D847,
        0x0E60D, 0x0F928, 0x10B78, 0x1145D, 0x12A17, 0x13532, 0x149A6
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if ((x and 0x100) != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) GF_EXP[i] = GF_EXP[i - 255]
    }

    const val MAX_PAYLOAD_BYTES: Int = 858

    fun canEncode(text: String?): Boolean =
        text != null && text.toByteArray(StandardCharsets.UTF_8).size <= MAX_PAYLOAD_BYTES

    fun renderQrBitmap(text: String, sizePx: Int = 512): Bitmap {
        val mod = encodeMatrix(text)
        val size = mod.size
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), sizePx * 0.05f, sizePx * 0.05f, bg)

        val quiet = 4
        val cell = sizePx / (size + quiet * 2).toFloat()
        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#11141E") }
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (mod[r][c]) {
                    val x = (c + quiet) * cell
                    val y = (r + quiet) * cell
                    canvas.drawRect(x, y, x + cell + 0.35f, y + cell + 0.35f, dark)
                }
            }
        }
        return bmp
    }

    /** Generates the raw boolean module matrix (exposed for JVM unit verification). */
    fun encodeMatrix(text: String?): Array<BooleanArray> {
        val safe = text ?: ""
        val raw = safe.toByteArray(StandardCharsets.UTF_8)
        var ver = 1
        while (ver <= 20) {
            val hdrBytes = if (ver < 10) 2 else 3
            if (raw.size + hdrBytes <= V_SPEC[ver][1]) break
            ver++
        }
        require(ver <= 20) { "QR payload exceeds $MAX_PAYLOAD_BYTES bytes" }

        val size = 17 + 4 * ver
        val mod = Array(size) { BooleanArray(size) }
        val fixed = Array(size) { BooleanArray(size) }

        drawFinder(mod, fixed, 0, 0)
        drawFinder(mod, fixed, size - 7, 0)
        drawFinder(mod, fixed, 0, size - 7)
        for (i in 8 until size - 8) {
            setFixed(mod, fixed, i, 6, i % 2 == 0)
            setFixed(mod, fixed, 6, i, i % 2 == 0)
        }
        val ac = ALIGN_COORDS[ver]
        for (r in ac) {
            for (c in ac) {
                if ((r == 6 && c == 6) || (r == 6 && c == size - 7) || (r == size - 7 && c == 6)) continue
                drawAlign(mod, fixed, c, r)
            }
        }
        setFixed(mod, fixed, size - 8, 8, true)

        for (i in 0 until 9) {
            if (i != 6) {
                fixed[8][i] = true
                fixed[i][8] = true
            }
        }
        for (i in size - 8 until size) {
            fixed[8][i] = true
            fixed[i][8] = true
        }

        if (ver >= 7) {
            val vi = VERSION_INFO[ver]
            for (i in 0 until 18) {
                val bit = ((vi shr i) and 1) != 0
                val a = size - 11 + (i % 3)
                val b = i / 3
                setFixed(mod, fixed, b, a, bit)
                setFixed(mod, fixed, a, b, bit)
            }
        }

        val dataCw = V_SPEC[ver][1]
        val ecPerBlk = V_SPEC[ver][2]
        val blocks = V_SPEC[ver][3]
        val bits = IntArray(dataCw * 8)
        var bp = 0
        bp = pushBits(bits, bp, 0b0100, 4)
        bp = pushBits(bits, bp, raw.size, if (ver < 10) 8 else 16)
        for (b in raw) bp = pushBits(bits, bp, b.toInt() and 0xFF, 8)
        bp = pushBits(bits, bp, 0, minOf(4, bits.size - bp))
        while (bp % 8 != 0 && bp < bits.size) bits[bp++] = 0
        var padIdx = 0
        while (bp + 8 <= bits.size) {
            bp = pushBits(bits, bp, if (padIdx++ % 2 == 0) 0xEC else 0x11, 8)
        }

        val dataBytes = ByteArray(dataCw)
        for (i in 0 until dataCw) {
            var v = 0
            for (k in 0 until 8) v = (v shl 1) or bits[i * 8 + k]
            dataBytes[i] = v.toByte()
        }

        val shortBlk = dataCw / blocks
        val longBlks = dataCw % blocks
        val dBlks = Array(blocks) { ByteArray(0) }
        val eBlks = Array(blocks) { ByteArray(0) }
        var pos = 0
        for (b in 0 until blocks) {
            val len = shortBlk + if (b >= blocks - longBlks) 1 else 0
            dBlks[b] = dataBytes.copyOfRange(pos, pos + len)
            pos += len
            eBlks[b] = rsEncode(dBlks[b], ecPerBlk)
        }

        val finalStream = ByteArray(V_SPEC[ver][0])
        var fp = 0
        val maxD = shortBlk + if (longBlks > 0) 1 else 0
        for (i in 0 until maxD) {
            for (b in 0 until blocks) if (i < dBlks[b].size) finalStream[fp++] = dBlks[b][i]
        }
        for (i in 0 until ecPerBlk) {
            for (b in 0 until blocks) finalStream[fp++] = eBlks[b][i]
        }

        var bitIdx = 0
        val totalBits = finalStream.size * 8
        var dir = -1
        var right = size - 1
        while (right > 0) {
            if (right == 6) right--
            for (step in 0 until size) {
                val r = if (dir == -1) size - 1 - step else step
                for (cOff in 0..1) {
                    val c = right - cOff
                    if (!fixed[r][c]) {
                        var bit = false
                        if (bitIdx < totalBits) {
                            bit = ((finalStream[bitIdx shr 3].toInt() shr (7 - (bitIdx and 7))) and 1) != 0
                            bitIdx++
                        }
                        mod[r][c] = bit xor ((r + c) % 2 == 0)
                    }
                }
            }
            dir = -dir
            right -= 2
        }

        // Format info for ECC-L (01) + Mask 0 (000) -> BCH masked = 0x77C4
        val fmt = 0x77C4
        for (i in 0 until 6) mod[8][i] = ((fmt shr (14 - i)) and 1) != 0
        mod[8][7] = ((fmt shr 8) and 1) != 0
        mod[8][8] = ((fmt shr 7) and 1) != 0
        mod[7][8] = ((fmt shr 6) and 1) != 0
        for (i in 0 until 6) mod[5 - i][8] = ((fmt shr (5 - i)) and 1) != 0
        for (i in 0 until 7) mod[size - 1 - i][8] = ((fmt shr (14 - i)) and 1) != 0
        for (i in 0 until 8) mod[8][size - 8 + i] = ((fmt shr (7 - i)) and 1) != 0

        return mod
    }

    private fun setFixed(m: Array<BooleanArray>, f: Array<BooleanArray>, r: Int, c: Int, v: Boolean) {
        m[r][c] = v
        f[r][c] = true
    }

    private fun drawFinder(m: Array<BooleanArray>, f: Array<BooleanArray>, c0: Int, r0: Int) {
        for (r in -1..7) {
            for (c in -1..7) {
                val rr = r0 + r
                val cc = c0 + c
                if (rr < 0 || rr >= m.size || cc < 0 || cc >= m.size) continue
                val dark = r in 0..6 && c in 0..6 &&
                    (r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4))
                setFixed(m, f, rr, cc, dark)
            }
        }
    }

    private fun drawAlign(m: Array<BooleanArray>, f: Array<BooleanArray>, cx: Int, cy: Int) {
        for (r in -2..2) {
            for (c in -2..2) {
                val dark = kotlin.math.abs(r) == 2 || kotlin.math.abs(c) == 2 || (r == 0 && c == 0)
                setFixed(m, f, cy + r, cx + c, dark)
            }
        }
    }

    private fun pushBits(buf: IntArray, pos: Int, value: Int, len: Int): Int {
        var p = pos
        for (i in len - 1 downTo 0) {
            if (p < buf.size) buf[p++] = (value shr i) and 1
        }
        return p
    }

    private fun rsEncode(data: ByteArray, ecCount: Int): ByteArray {
        val gen = IntArray(ecCount + 1)
        gen[0] = 1
        for (i in 0 until ecCount) {
            val root = gfPow(2, i)
            for (j in i + 1 downTo 1) gen[j] = gen[j] xor gfMul(gen[j - 1], root)
        }
        val rem = IntArray(data.size + ecCount)
        for (i in data.indices) rem[i] = data[i].toInt() and 0xFF
        for (i in data.indices) {
            val coef = rem[i]
            if (coef != 0) {
                for (j in 0..ecCount) rem[i + j] = rem[i + j] xor gfMul(gen[j], coef)
            }
        }
        return ByteArray(ecCount) { i -> rem[data.size + i].toByte() }
    }

    private fun gfPow(a: Int, b: Int): Int = GF_EXP[(GF_LOG[a] * b) % 255]
    private fun gfMul(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else GF_EXP[GF_LOG[a] + GF_LOG[b]]
}
