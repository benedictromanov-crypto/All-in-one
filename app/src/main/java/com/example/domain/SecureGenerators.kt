package com.example.domain

import java.security.SecureRandom
import kotlin.math.log2

data class PasswordOptions(
    val length: Int = 16,
    val includeUpper: Boolean = true,
    val includeLower: Boolean = true,
    val includeDigits: Boolean = true,
    val includeSymbols: Boolean = true
)

enum class PasswordStrength(val label: String, val score: Float) {
    FAIR("Fraca", 0.35f),
    GOOD("Boa", 0.6f),
    STRONG("Forte", 0.82f),
    FORTRESS("Excelente", 1f)
}

object SecureGenerators {
    private val random = SecureRandom()

    private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    private const val DIGITS = "0123456789"
    private const val SYMBOLS = "!@#\$%^&*-_=+?"

    fun generatePassword(options: PasswordOptions): String {
        val pools = mutableListOf<String>()
        if (options.includeUpper) pools += UPPER
        if (options.includeLower) pools += LOWER
        if (options.includeDigits) pools += DIGITS
        if (options.includeSymbols) pools += SYMBOLS
        if (pools.isEmpty()) pools += LOWER

        val alphabet = pools.joinToString("")
        val length = options.length.coerceIn(6, 40)
        val chars = CharArray(length)

        // Guarantee at least one character from each enabled pool when possible
        var index = 0
        for (pool in pools) {
            if (index < length) {
                chars[index++] = pool[random.nextInt(pool.length)]
            }
        }
        while (index < length) {
            chars[index++] = alphabet[random.nextInt(alphabet.length)]
        }

        // Fisher-Yates shuffle with SecureRandom
        for (i in chars.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return String(chars)
    }

    fun evaluateStrength(options: PasswordOptions): PasswordStrength {
        var poolSize = 0
        if (options.includeUpper) poolSize += UPPER.length
        if (options.includeLower) poolSize += LOWER.length
        if (options.includeDigits) poolSize += DIGITS.length
        if (options.includeSymbols) poolSize += SYMBOLS.length
        if (poolSize == 0) poolSize = LOWER.length

        val entropyBits = options.length * log2(poolSize.toDouble())
        return when {
            entropyBits >= 95 -> PasswordStrength.FORTRESS
            entropyBits >= 68 -> PasswordStrength.STRONG
            entropyBits >= 48 -> PasswordStrength.GOOD
            else -> PasswordStrength.FAIR
        }
    }

    fun rollDie(sides: Int): Int = random.nextInt(sides.coerceAtLeast(2)) + 1

    fun flipCoin(): String = if (random.nextBoolean()) "Heads" else "Tails"

    fun pickInRange(min: Int, max: Int): Int {
        val low = minOf(min, max)
        val high = maxOf(min, max)
        val span = (high.toLong() - low.toLong() + 1L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        return low + random.nextInt(span.coerceAtLeast(1))
    }
}
