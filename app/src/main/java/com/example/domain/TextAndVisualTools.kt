package com.example.domain

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class TextDiffLine(
    val marker: String,
    val content: String
)

object TextAndVisualTools {

    fun formatJson(raw: String): Result<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("JSON vazio"))
        return try {
            val formatted = when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
                else -> return Result.failure(IllegalArgumentException("Deve começar com { ou ["))
            }
            Result.success(formatted)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.localizedMessage ?: "JSON inválido"))
        }
    }

    fun encodeBase64(raw: String): String =
        Base64.encodeToString(raw.encodeToByteArray(), Base64.NO_WRAP)

    fun decodeBase64(encoded: String): Result<String> = try {
        val decoded = Base64.decode(encoded.trim(), Base64.DEFAULT).decodeToString()
        Result.success(decoded)
    } catch (_: Exception) {
        Result.failure(IllegalArgumentException("Texto Base64 inválido"))
    }

    fun diffTexts(left: String, right: String): List<TextDiffLine> {
        val lLines = left.lines()
        val rLines = right.lines()
        val maxLen = maxOf(lLines.size, rLines.size)
        return buildList {
            for (i in 0 until maxLen) {
                val a = lLines.getOrNull(i)
                val b = rLines.getOrNull(i)
                when {
                    a == b && a != null -> add(TextDiffLine("=", a))
                    a != null && b == null -> add(TextDiffLine("-", a))
                    a == null && b != null -> add(TextDiffLine("+", b))
                    else -> {
                        if (a != null) add(TextDiffLine("-", a))
                        if (b != null) add(TextDiffLine("+", b))
                    }
                }
            }
        }
    }

    fun generateUuid(): String = UUID.randomUUID().toString()

    fun generateNames(seedCount: Int = 5): List<String> {
        val first = listOf("Aurora", "Atlas", "Brisa", "Cobalto", "Duna", "Éter", "Fênix", "Gaia", "Horizonte", "Íris", "Lumen", "Norte", "Orbe", "Prisma", "Quasar", "Solstice", "Terra", "Vértice")
        val second = listOf("Studio", "Central", "Núcleo", "Pulso", "Foco", "Lab", "Fluxo", "Ponto", "Base", "Eixo", "Alvo", "Rota")
        return List(seedCount.coerceIn(1, 10)) {
            "${first.random()} ${second.random()}"
        }
    }
}

/**
 * Pure-Kotlin Version 1..4 Byte-mode QR Matrix generator (EC Level L) — works 100% offline.
 */
object QrCodeGenerator {

    /** Maior texto (em bytes UTF-8) que cabe na versão 6, nível L. */
    const val MAX_BYTES = 134

    fun encode(text: String): Array<BooleanArray> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val version = when {
            bytes.size <= 17 -> 1
            bytes.size <= 32 -> 2
            bytes.size <= 53 -> 3
            bytes.size <= 78 -> 4
            bytes.size <= 106 -> 5
            else -> 6
        }
        val size = 17 + 4 * version
        val totalCodewords = when (version) {
            1 -> 26; 2 -> 44; 3 -> 70; 4 -> 100; 5 -> 134; else -> 172
        }
        val dataCodewords = when (version) {
            1 -> 19; 2 -> 34; 3 -> 55; 4 -> 80; 5 -> 108; else -> 136
        }
        val ecCount = totalCodewords - dataCodewords

        val bits = ArrayList<Int>(dataCodewords * 8)
        fun pushBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits.add((value shr i) and 1)
        }

        // Byte mode 0100 + 8-bit length
        pushBits(0b0100, 4)
        require(bytes.size <= MAX_BYTES) { "Texto longo demais para o QR Code" }
        val safeBytes = bytes.take(dataCodewords - 2)
        pushBits(safeBytes.size, 8)
        for (b in safeBytes) pushBits(b.toInt() and 0xFF, 8)
        // Terminator up to 4 bits
        val maxBits = dataCodewords * 8
        repeat(minOf(4, maxBits - bits.size)) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)
        var padIndex = 0
        val pads = intArrayOf(0xEC, 0x11)
        while (bits.size < maxBits) {
            pushBits(pads[padIndex % 2], 8)
            padIndex++
        }

        val dataBytes = IntArray(dataCodewords) { idx ->
            var v = 0
            for (b in 0 until 8) v = (v shl 1) or bits[idx * 8 + b]
            v
        }

        // A versão 6-L usa 2 blocos, com os bytes intercalados; as versões 1–5 usam 1
        val blockCount = if (version == 6) 2 else 1
        val perBlock = dataCodewords / blockCount
        val dataBlocks = List(blockCount) { dataBytes.copyOfRange(it * perBlock, (it + 1) * perBlock) }
        val ecBlocks = dataBlocks.map { reedSolomon(it, ecCount / blockCount) }
        val allBytes = IntArray(totalCodewords)
        var out = 0
        for (i in 0 until perBlock) for (block in dataBlocks) allBytes[out++] = block[i]
        for (i in 0 until ecCount / blockCount) for (block in ecBlocks) allBytes[out++] = block[i]

        val matrix = Array(size) { BooleanArray(size) }
        val reserved = Array(size) { BooleanArray(size) }

        fun placeFinder(r0: Int, c0: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = r0 + r
                    val cc = c0 + c
                    if (rr in 0 until size && cc in 0 until size) {
                        reserved[rr][cc] = true
                        matrix[rr][cc] = r in 0..6 && c in 0..6 && (
                            r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)
                        )
                    }
                }
            }
        }

        placeFinder(0, 0)
        placeFinder(0, size - 7)
        placeFinder(size - 7, 0)

        // Alignment pattern for versions >= 2
        if (version >= 2) {
            val pos = size - 7
            for (r in -2..2) {
                for (c in -2..2) {
                    val rr = pos + r
                    val cc = pos + c
                    reserved[rr][cc] = true
                    matrix[rr][cc] = kotlin.math.max(kotlin.math.abs(r), kotlin.math.abs(c)) != 1
                }
            }
        }

        // Timing patterns
        for (i in 8 until size - 8) {
            if (!reserved[6][i]) {
                reserved[6][i] = true
                matrix[6][i] = i % 2 == 0
            }
            if (!reserved[i][6]) {
                reserved[i][6] = true
                matrix[i][6] = i % 2 == 0
            }
        }

        // Dark module & format reservation
        reserved[size - 8][8] = true
        matrix[size - 8][8] = true
        for (i in 0 until 9) {
            if (i != 6) {
                reserved[8][i] = true
                reserved[i][8] = true
            }
        }
        for (i in 0 until 8) {
            reserved[8][size - 1 - i] = true
            reserved[size - 1 - i][8] = true
        }

        // Data placement (mask 0: (r + c) % 2 == 0)
        val stream = ArrayList<Int>(allBytes.size * 8 + 8)
        for (b in allBytes) {
            for (k in 7 downTo 0) stream.add((b shr k) and 1)
        }
        var bitIdx = 0
        var up = true
        var col = size - 1
        while (col > 0) {
            if (col == 6) col--
            val rows = if (up) (size - 1 downTo 0) else (0 until size)
            for (r in rows) {
                for (dc in 0..1) {
                    val cc = col - dc
                    if (!reserved[r][cc]) {
                        val rawBit = if (bitIdx < stream.size) stream[bitIdx++] else 0
                        val masked = if ((r + cc) % 2 == 0) rawBit xor 1 else rawBit
                        matrix[r][cc] = masked == 1
                    }
                }
            }
            up = !up
            col -= 2
        }

        // Format info for EC Level L (01) + Mask 0 (000) -> 0b111011111000100
        val fmtBits = 0b111011111000100
        val coords1 = listOf(8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5, 8 to 7, 8 to 8, 7 to 8, 5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8)
        val coords2 = listOf(size - 1 to 8, size - 2 to 8, size - 3 to 8, size - 4 to 8, size - 5 to 8, size - 6 to 8, size - 7 to 8, 8 to size - 8, 8 to size - 7, 8 to size - 6, 8 to size - 5, 8 to size - 4, 8 to size - 3, 8 to size - 2, 8 to size - 1)
        for (i in 0 until 15) {
            val bit = ((fmtBits shr (14 - i)) and 1) == 1
            matrix[coords1[i].first][coords1[i].second] = bit
            matrix[coords2[i].first][coords2[i].second] = bit
        }
        return matrix
    }

    private fun reedSolomon(data: IntArray, ecCount: Int): IntArray {
        val gen = generatorPoly(ecCount)
        val res = IntArray(ecCount)
        for (b in data) {
            val factor = b xor res[0]
            System.arraycopy(res, 1, res, 0, ecCount - 1)
            res[ecCount - 1] = 0
            if (factor != 0) {
                for (i in 0 until ecCount) {
                    res[i] = res[i] xor gfMul(gen[i + 1], factor)
                }
            }
        }
        return res
    }

    private fun generatorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = gfPow(i)
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private val expTable = IntArray(512).also { exp ->
        var x = 1
        for (i in 0 until 255) {
            exp[i] = x
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) exp[i] = exp[i - 255]
    }

    private val logTable = IntArray(256).also { log ->
        for (i in 0 until 255) log[expTable[i]] = i
    }

    private fun gfPow(n: Int): Int = expTable[n % 255]

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return expTable[logTable[a] + logTable[b]]
    }
}
