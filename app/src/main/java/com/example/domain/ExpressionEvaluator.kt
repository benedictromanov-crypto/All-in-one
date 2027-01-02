package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.E
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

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
            .replace("π", "pi")
            .replace("√(", "sqrt(")
            .replace(",", ".")
            .replace(" ", "")
            .lowercase()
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
        if (!value.isFinite()) return "Erro"
        val normalized = if (abs(value) < 1e-12) 0.0 else value
        val bd = BigDecimal.valueOf(normalized)
            .setScale(10, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        val absVal = abs(normalized)
        return if (absVal >= 1e12 || (absVal > 0 && absVal < 1e-7)) {
            "%.6E".format(java.util.Locale.US, normalized).replace("+", "")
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
                if (i > 0 && (intPart.length - i) % 3 == 0) append(' ')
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
                    '+' -> { consume(); value + parseTerm() }
                    '-' -> { consume(); value - parseTerm() }
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {
            var value = parseUnary()
            while (true) {
                val next = peek()
                value = when {
                    next == '*' -> { consume(); value * parseUnary() }
                    next == '/' -> {
                        consume()
                        val divisor = parseUnary()
                        if (abs(divisor) < 1e-15) throw ArithmeticException("Division by zero")
                        value / divisor
                    }
                    // Multiplicação implícita: 2π, 2(3+1), 3sqrt(4)
                    next != null && (next == '(' || next.isLetter()) -> value * parsePower()
                    else -> return value
                }
            }
        }

        private fun parseUnary(): Double {
            return when (peek()) {
                '+' -> { consume(); parseUnary() }
                '-' -> { consume(); -parseUnary() }
                else -> parsePower()
            }
        }

        private fun parsePower(): Double {
            val base = parsePostfix()
            return if (peek() == '^') {
                consume()
                base.pow(parseUnary())
            } else {
                base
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
            val ch = peek() ?: throw IllegalArgumentException("Unexpected end")
            if (ch == '(') {
                consume()
                val value = parseExpression()
                if (peek() != ')') throw IllegalArgumentException("Missing )")
                consume()
                return value
            }
            if (ch.isLetter()) {
                val start = pos
                while (peek()?.isLetter() == true) consume()
                val ident = input.substring(start, pos)
                return when (ident) {
                    "pi" -> PI
                    "e" -> E
                    else -> {
                        if (peek() != '(') throw IllegalArgumentException("Unknown ident $ident")
                        consume()
                        val arg = parseExpression()
                        if (peek() != ')') throw IllegalArgumentException("Missing )")
                        consume()
                        when (ident) {
                            "sin" -> sin(Math.toRadians(arg))
                            "cos" -> cos(Math.toRadians(arg))
                            "tan" -> tan(Math.toRadians(arg))
                            "sqrt" -> {
                                if (arg < 0) throw IllegalArgumentException("Negative sqrt")
                                sqrt(arg)
                            }
                            "log" -> log10(arg)
                            "ln" -> ln(arg)
                            "abs" -> abs(arg)
                            else -> throw IllegalArgumentException("Unknown function $ident")
                        }
                    }
                }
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
            // Notação científica vinda de um resultado anterior (1.5e12)
            if (peek() == 'e') {
                var look = pos + 1
                if (input.getOrNull(look) == '-') look++
                if (input.getOrNull(look)?.isDigit() == true) {
                    pos = look
                    while (peek()?.isDigit() == true) consume()
                }
            }
            return input.substring(start, pos).toDouble()
        }
    }
}
