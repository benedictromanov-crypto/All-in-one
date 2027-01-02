package com.example.domain

import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToLong

/** Quebra o texto em linhas de até [width] caracteres sem cortar palavras. */
fun wrapText(text: String, width: Int): List<String> {
    if (text.length <= width) return listOf(text)
    val lines = mutableListOf<String>()
    var line = ""
    for (word in text.split(" ").flatMap { if (it.length > width) it.chunked(width) else listOf(it) }) {
        line = when {
            line.isEmpty() -> word
            line.length + 1 + word.length <= width -> "$line $word"
            else -> {
                lines += line
                word
            }
        }
    }
    if (line.isNotEmpty()) lines += line
    return lines
}

/** Aceita "1,5", "1.5", "1.000,50" e "R$ 10". Retorna null se não for número. */
fun parseDecimal(raw: String): Double? {
    var text = raw.replace("R$", "").replace(" ", "").trim()
    if (text.contains(',')) {
        text = text.replace(".", "").replace(',', '.')
    } else if (text.count { it == '.' } > 1) {
        text = text.replace(".", "")
    }
    return text.toDoubleOrNull()?.takeIf { it.isFinite() }
}

/** Dias (ou semanas) seguidos cumpridos. O período atual em aberto não quebra a sequência. */
fun habitStreak(completedDates: List<String>, frequency: String, today: LocalDate): Long {
    val days = completedDates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
    if (days.isEmpty()) return 0L
    var count = 0L
    if (frequency == "WEEKLY") {
        val weeks = days.map { it.with(DayOfWeek.MONDAY) }.toSet()
        var week = today.with(DayOfWeek.MONDAY)
        if (week !in weeks) week = week.minusWeeks(1)
        while (week in weeks) {
            count++
            week = week.minusWeeks(1)
        }
        return count
    }
    fun isOff(date: LocalDate) =
        frequency == "WEEKDAYS" && (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY)
    var date = today
    if (date !in days) date = date.minusDays(1)
    while (date in days || isOff(date)) {
        if (date in days) count++
        date = date.minusDays(1)
    }
    return count
}

/** Traduz os códigos salvos no banco para a tela. */
fun ptLabel(code: String): String = when (code) {
    "LOW" -> "Baixa"
    "MEDIUM" -> "Média"
    "HIGH" -> "Alta"
    "URGENT" -> "Urgente"
    "NONE" -> "Não repete"
    "DAILY" -> "Diário"
    "WEEKDAYS" -> "Dias úteis"
    "WEEKLY" -> "Semanal"
    "MONTHLY" -> "Mensal"
    "YEARLY" -> "Anual"
    "BACKLOG" -> "Planejamento"
    "IN_PROGRESS" -> "Em andamento"
    "REVIEW" -> "Revisão"
    "DONE" -> "Concluído"
    else -> code
}

object ExtraTools {

    private val romanTable = listOf(
        1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC",
        50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I"
    )

    fun toRoman(value: Int): String? {
        if (value !in 1..3999) return null
        var rest = value
        return buildString {
            for ((amount, symbol) in romanTable) {
                while (rest >= amount) {
                    append(symbol)
                    rest -= amount
                }
            }
        }
    }

    fun fromRoman(text: String): Int? {
        val upper = text.trim().uppercase(Locale.ROOT)
        var index = 0
        var total = 0
        for ((amount, symbol) in romanTable) {
            while (upper.startsWith(symbol, index) && total <= 3999) {
                total += amount
                index += symbol.length
            }
        }
        // Só aceita a forma canônica (rejeita "IIII", "IC"...)
        return total.takeIf { index == upper.length && toRoman(total) == upper }
    }

    /** Converte um inteiro da base [radix] para binário, octal, decimal e hexadecimal. */
    fun convertBases(text: String, radix: Int): List<Pair<String, String>>? {
        val number = text.trim().toLongOrNull(radix) ?: return null
        return listOf(
            "Binário" to number.toString(2),
            "Octal" to number.toString(8),
            "Decimal" to number.toString(10),
            "Hexadecimal" to number.toString(16).uppercase(Locale.ROOT)
        )
    }

    fun hashes(text: String): List<Pair<String, String>> =
        listOf("SHA-256", "SHA-1", "SHA-512", "MD5").map { algorithm ->
            algorithm to MessageDigest.getInstance(algorithm)
                .digest(text.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        }

    /** Divide conta + gorjeta em centavos; a sobra vai para as primeiras pessoas. */
    fun splitBill(total: Double, tipPercent: Double, people: Int): CalcFieldResult {
        if (total <= 0 || tipPercent < 0) return CalcFieldResult("Informe um valor de conta válido", emptyList())
        if (people < 1) return CalcFieldResult("Informe pelo menos 1 pessoa", emptyList())
        val cents = (total * (1 + tipPercent / 100.0) * 100).roundToLong()
        val each = cents / people
        val extra = cents % people
        fun money(value: Long) = "R$ " + String.format(Locale("pt", "BR"), "%,.2f", value / 100.0)
        val headline = if (extra == 0L) {
            "${money(each)} por pessoa"
        } else {
            "$extra pagam ${money(each + 1)} e ${people - extra} pagam ${money(each)}"
        }
        return CalcFieldResult(
            headline = headline,
            details = listOf(
                "Total com gorjeta" to money(cents),
                "Gorjeta" to money(cents - (total * 100).roundToLong())
            )
        )
    }
}
