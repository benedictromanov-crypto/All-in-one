package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/**
 * Recursive-descent arithmetic expression evaluator supporting:
 * +, -, × (*), ÷ (/), %, parentheses, unary +/-, and decimals.
 */
object ExpressionEvaluator {

    sealed interface EvalResult {
        data class Success(val value: Double, val formatted: String) : EvalResult
        data object Error : EvalResult
    }

    fun evaluate(rawExpression: String): EvalResult {
        val cleaned = rawExpression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", "")
            .replace(" ", "")
        if (cleaned.isEmpty()) return EvalResult.Error

        return try {
            val parser = Parser(cleaned)
            val result = parser.parseExpression()
            if (!parser.isAtEnd() || !result.isFinite()) {
                EvalResult.Error
            } else {
                EvalResult.Success(result, formatNumber(result))
            }
        } catch (_: Exception) {
            EvalResult.Error
        }
    }

    fun formatNumber(value: Double): String {
        if (!value.isFinite()) return "Error"
        val normalized = if (abs(value) < 1e-12) 0.0 else value
        val bd = BigDecimal.valueOf(normalized)
            .setScale(10, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        val absVal = abs(normalized)
        return if (absVal >= 1e12 || (absVal > 0 && absVal < 1e-7)) {
            "%.6E".format(normalized).replace("+", "")
        } else {
            val plain = bd.toPlainString()
            addGrouping(plain)
        }
    }

    private fun addGrouping(plain: String): String {
        val neg = plain.startsWith("-")
        val body = if (neg) plain.substring(1) else plain
        val parts = body.split(".")
        val intPart = parts[0]
        val grouped = buildString {
            for (i in intPart.indices) {
                if (i > 0 && (intPart.length - i) % 3 == 0) append(',')
                append(intPart[i])
            }
        }
        val sign = if (neg) "-" else ""
        return if (parts.size > 1) "$sign$grouped.${parts[1]}" else "$sign$grouped"
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= input.length

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun consume(): Char = input[pos++]

        fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                value = when (peek()) {
                    '+' -> {
                        consume()
                        value + parseTerm()
                    }
                    '-' -> {
                        consume()
                        value - parseTerm()
                    }
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {
            var value = parseUnary()
            while (true) {
                value = when (peek()) {
                    '*' -> {
                        consume()
                        value * parseUnary()
                    }
                    '/' -> {
                        consume()
                        val divisor = parseUnary()
                        if (abs(divisor) < 1e-15) throw ArithmeticException("Division by zero")
                        value / divisor
                    }
                    else -> return value
                }
            }
        }

        private fun parseUnary(): Double {
            return when (peek()) {
                '+' -> {
                    consume()
                    parseUnary()
                }
                '-' -> {
                    consume()
                    -parseUnary()
                }
                else -> parsePostfix()
            }
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (peek() == '%') {
                consume()
                value /= 100.0
            }
            return value
        }

        private fun parsePrimary(): Double {
            if (peek() == '(') {
                consume()
                val value = parseExpression()
                if (peek() != ')') throw IllegalArgumentException("Missing closing parenthesis")
                consume()
                return value
            }
            return parseNumber()
        }

        private fun parseNumber(): Double {
            val start = pos
            var hasDot = false
            while (true) {
                val ch = peek() ?: break
                when {
                    ch.isDigit() -> consume()
                    ch == '.' && !hasDot -> {
                        hasDot = true
                        consume()
                    }
                    else -> break
                }
            }
            if (pos == start) throw IllegalArgumentException("Expected number")
            return input.substring(start, pos).toDouble()
        }
    }
}
