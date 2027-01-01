package com.example.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.Period
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

data class CalcFieldResult(
    val headline: String,
    val details: List<Pair<String, String>>
)

object CalculatorsEngine {

    fun percentage(base: Double, percent: Double): CalcFieldResult {
        val part = base * (percent / 100.0)
        val plus = base + part
        val minus = base - part
        return CalcFieldResult(
            headline = "${fmt(percent)}% de ${fmt(base)} = ${fmt(part)}",
            details = listOf(
                "Valor percentual" to fmt(part),
                "Com acréscimo (+${fmt(percent)}%)" to fmt(plus),
                "Com desconto (-${fmt(percent)}%)" to fmt(minus)
            )
        )
    }

    fun ruleOfThree(a: Double, b: Double, c: Double, inverse: Boolean = false): CalcFieldResult {
        val x = if (!inverse) {
            if (abs(a) < 1e-12) return CalcFieldResult("Divisor A não pode ser zero", emptyList())
            (b * c) / a
        } else {
            if (abs(c) < 1e-12) return CalcFieldResult("Valor C não pode ser zero", emptyList())
            (a * b) / c
        }
        return CalcFieldResult(
            headline = "X = ${fmt(x)}",
            details = listOf(
                "Tipo" to if (inverse) "Inversamente proporcional" else "Diretamente proporcional",
                "Equação" to "${fmt(a)} → ${fmt(b)} | ${fmt(c)} → ${fmt(x)}"
            )
        )
    }

    fun quadraticEquation(a: Double, b: Double, c: Double): CalcFieldResult {
        if (abs(a) < 1e-12) {
            if (abs(b) < 1e-12) return CalcFieldResult("Sem incógnita válida", emptyList())
            val root = -c / b
            return CalcFieldResult("Equação linear: x = ${fmt(root)}", listOf("Raiz única" to fmt(root)))
        }
        val delta = b * b - 4 * a * c
        return when {
            delta > 0 -> {
                val x1 = (-b + sqrt(delta)) / (2 * a)
                val x2 = (-b - sqrt(delta)) / (2 * a)
                CalcFieldResult(
                    headline = "x₁ = ${fmt(x1)}  |  x₂ = ${fmt(x2)}",
                    details = listOf("Discriminante (Δ)" to fmt(delta), "x₁" to fmt(x1), "x₂" to fmt(x2))
                )
            }
            abs(delta) < 1e-12 -> {
                val x = -b / (2 * a)
                CalcFieldResult("Raiz dupla: x = ${fmt(x)}", listOf("Δ" to "0", "x" to fmt(x)))
            }
            else -> {
                val real = -b / (2 * a)
                val imag = sqrt(-delta) / (2 * a)
                CalcFieldResult(
                    headline = "Raízes complexas: ${fmt(real)} ± ${fmt(imag)}i",
                    details = listOf("Δ" to fmt(delta), "Parte real" to fmt(real), "Parte imaginária" to "${fmt(imag)}i")
                )
            }
        }
    }

    fun fractionOp(n1: Long, d1: Long, n2: Long, d2: Long, op: String): CalcFieldResult {
        if (d1 == 0L || d2 == 0L) return CalcFieldResult("Denominador não pode ser zero", emptyList())
        val (rn, rd) = when (op) {
            "+" -> (n1 * d2 + n2 * d1) to (d1 * d2)
            "-" -> (n1 * d2 - n2 * d1) to (d1 * d2)
            "×" -> (n1 * n2) to (d1 * d2)
            "÷" -> {
                if (n2 == 0L) return CalcFieldResult("Divisão por zero", emptyList())
                (n1 * d2) to (d1 * n2)
            }
            else -> (n1 * d2 + n2 * d1) to (d1 * d2)
        }
        val g = gcd(abs(rn), abs(rd)).coerceAtLeast(1L)
        val sn = (if (rd < 0) -rn else rn) / g
        val sd = abs(rd) / g
        val dec = sn.toDouble() / sd.toDouble()
        return CalcFieldResult(
            headline = "$sn/$sd (${fmt(dec)})",
            details = listOf("Fração simplificada" to "$sn/$sd", "Valor decimal" to fmt(dec))
        )
    }

    fun average(valuesCsv: String): CalcFieldResult {
        val nums = valuesCsv.split(",", ";", " ").mapNotNull { it.trim().toDoubleOrNull() }
        if (nums.isEmpty()) return CalcFieldResult("Informe valores separados por vírgula", emptyList())
        val sum = nums.sum()
        val avg = sum / nums.size
        val sorted = nums.sorted()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2]
        else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        return CalcFieldResult(
            headline = "Média = ${fmt(avg)}",
            details = listOf(
                "Quantidade" to "${nums.size} itens",
                "Soma total" to fmt(sum),
                "Mediana" to fmt(median),
                "Mín / Máx" to "${fmt(sorted.first())} / ${fmt(sorted.last())}"
            )
        )
    }

    fun compoundInterest(
        principal: Double,
        monthlyRatePercent: Double,
        months: Int,
        monthlyContribution: Double = 0.0
    ): CalcFieldResult {
        val r = monthlyRatePercent / 100.0
        var total = principal
        for (i in 0 until months.coerceIn(0, 1200)) {
            total = total * (1.0 + r) + monthlyContribution
        }
        val invested = principal + monthlyContribution * months.coerceAtLeast(0)
        val interest = total - invested
        return CalcFieldResult(
            headline = "Montante: R$ ${money(total)}",
            details = listOf(
                "Total investido" to "R$ ${money(invested)}",
                "Juros acumulados" to "R$ ${money(interest)}",
                "Prazo" to "$months meses"
            )
        )
    }

    fun simpleInterest(principal: Double, monthlyRatePercent: Double, months: Int): CalcFieldResult {
        val interest = principal * (monthlyRatePercent / 100.0) * months.coerceAtLeast(0)
        val total = principal + interest
        return CalcFieldResult(
            headline = "Total: R$ ${money(total)}",
            details = listOf(
                "Capital inicial" to "R$ ${money(principal)}",
                "Juros simples" to "R$ ${money(interest)}"
            )
        )
    }

    fun installment(totalAmount: Double, monthlyRatePercent: Double, installments: Int): CalcFieldResult {
        val n = installments.coerceIn(1, 480)
        val i = monthlyRatePercent / 100.0
        val pmt = if (abs(i) < 1e-9) totalAmount / n
        else totalAmount * (i * (1 + i).pow(n)) / ((1 + i).pow(n) - 1)
        val totalPaid = pmt * n
        return CalcFieldResult(
            headline = "${n}x de R$ ${money(pmt)}",
            details = listOf(
                "Total pago" to "R$ ${money(totalPaid)}",
                "Juros totais" to "R$ ${money(totalPaid - totalAmount)}"
            )
        )
    }

    fun profitMargin(cost: Double, sellPrice: Double): CalcFieldResult {
        if (sellPrice <= 0) return CalcFieldResult("Preço de venda inválido", emptyList())
        val profit = sellPrice - cost
        val margin = (profit / sellPrice) * 100.0
        val markup = if (cost > 0) (profit / cost) * 100.0 else 0.0
        return CalcFieldResult(
            headline = "Margem: ${fmt(margin)}% (R$ ${money(profit)})",
            details = listOf(
                "Lucro bruto" to "R$ ${money(profit)}",
                "Margem sobre venda" to "${fmt(margin)}%",
                "Markup sobre custo" to "${fmt(markup)}%"
            )
        )
    }

    fun priceComparison(priceA: Double, qtyA: Double, priceB: Double, qtyB: Double): CalcFieldResult {
        if (qtyA <= 0 || qtyB <= 0) return CalcFieldResult("Quantidades devem ser maiores que zero", emptyList())
        val unitA = priceA / qtyA
        val unitB = priceB / qtyB
        val winner = when {
            unitA < unitB -> "Opção A compensa (${fmt(((unitB - unitA) / unitB) * 100)}% mais barata)"
            unitB < unitA -> "Opção B compensa (${fmt(((unitA - unitB) / unitA) * 100)}% mais barata)"
            else -> "Mesmo preço por unidade"
        }
        return CalcFieldResult(
            headline = winner,
            details = listOf(
                "Custo unitário A" to "R$ ${money(unitA)}",
                "Custo unitário B" to "R$ ${money(unitB)}"
            )
        )
    }

    fun dateDifference(startIso: String, endIso: String): CalcFieldResult {
        return try {
            val d1 = LocalDate.parse(startIso.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
            val d2 = LocalDate.parse(endIso.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
            val ordered = if (d1.isAfter(d2)) d2 to d1 else d1 to d2
            val days = ChronoUnit.DAYS.between(ordered.first, ordered.second)
            val period = Period.between(ordered.first, ordered.second)
            CalcFieldResult(
                headline = "$days dias",
                details = listOf(
                    "Detalhamento" to "${period.years} anos, ${period.months} meses e ${period.days} dias",
                    "Semanas aprox." to fmt(days / 7.0)
                )
            )
        } catch (_: Exception) {
            CalcFieldResult("Use formato AAAA-MM-DD", emptyList())
        }
    }

    fun timeDifference(startHm: String, endHm: String): CalcFieldResult {
        return try {
            val t1 = LocalTime.parse(startHm.trim())
            val t2 = LocalTime.parse(endHm.trim())
            var mins = ChronoUnit.MINUTES.between(t1, t2)
            if (mins < 0) mins += 24 * 60
            val h = mins / 60
            val m = mins % 60
            CalcFieldResult(
                headline = "${h}h ${m}min",
                details = listOf("Total em minutos" to "$mins min", "Total em horas" to fmt(mins / 60.0))
            )
        } catch (_: Exception) {
            CalcFieldResult("Use formato HH:MM", emptyList())
        }
    }

    fun ageCalculator(birthIso: String): CalcFieldResult {
        return try {
            val birth = LocalDate.parse(birthIso.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
            val today = LocalDate.now()
            val period = Period.between(birth, today)
            val nextBday = birth.withYear(today.year).let { if (it.isBefore(today)) it.plusYears(1) else it }
            val daysToNext = ChronoUnit.DAYS.between(today, nextBday)
            CalcFieldResult(
                headline = "${period.years} anos, ${period.months} meses e ${period.days} dias",
                details = listOf(
                    "Dias vividos" to "${ChronoUnit.DAYS.between(birth, today)} dias",
                    "Próximo aniversário" to "em $daysToNext dias"
                )
            )
        } catch (_: Exception) {
            CalcFieldResult("Use formato AAAA-MM-DD", emptyList())
        }
    }

    fun energyConsumption(watts: Double, hoursPerDay: Double, daysPerMonth: Int, kwhPrice: Double): CalcFieldResult {
        val kwh = (watts * hoursPerDay * daysPerMonth) / 1000.0
        val cost = kwh * kwhPrice
        return CalcFieldResult(
            headline = "R$ ${money(cost)}/mês (${fmt(kwh)} kWh)",
            details = listOf(
                "Consumo diário" to "${fmt((watts * hoursPerDay) / 1000.0)} kWh",
                "Consumo mensal" to "${fmt(kwh)} kWh",
                "Custo estimado" to "R$ ${money(cost)}"
            )
        )
    }

    fun fuelCalculator(distanceKm: Double, kmPerLiter: Double, pricePerLiter: Double): CalcFieldResult {
        if (kmPerLiter <= 0) return CalcFieldResult("Consumo km/L deve ser > 0", emptyList())
        val liters = distanceKm / kmPerLiter
        val cost = liters * pricePerLiter
        val costPerKm = if (distanceKm > 0) cost / distanceKm else 0.0
        return CalcFieldResult(
            headline = "${fmt(liters)} L — R$ ${money(cost)}",
            details = listOf(
                "Litros necessários" to "${fmt(liters)} L",
                "Custo total" to "R$ ${money(cost)}",
                "Custo por km" to "R$ ${money(costPerKm)}"
            )
        )
    }

    fun constructionPaint(areaM2: Double, coats: Int, yieldM2PerLiter: Double): CalcFieldResult {
        if (yieldM2PerLiter <= 0) return CalcFieldResult("Rendimento deve ser > 0", emptyList())
        val liters = (areaM2 * coats.coerceAtLeast(1) / yieldM2PerLiter) * 1.10
        return CalcFieldResult(
            headline = "${fmt(liters)} L necessários (com +10% margem)",
            details = listOf(
                "Área total aplicada" to "${fmt(areaM2 * coats)} m²",
                "Latas de 3,6 L" to "${kotlin.math.ceil(liters / 3.6).toInt()} un.",
                "Galões de 18 L" to "${kotlin.math.ceil(liters / 18.0).toInt()} un."
            )
        )
    }

    fun recipeScaler(originalServings: Double, desiredServings: Double, amount: Double): CalcFieldResult {
        if (originalServings <= 0) return CalcFieldResult("Porções originais inválidas", emptyList())
        val factor = desiredServings / originalServings
        return CalcFieldResult(
            headline = "${fmt(amount * factor)} (fator ${fmt(factor)}x)",
            details = listOf("Multiplicador" to "${fmt(factor)}x", "Quantidade ajustada" to fmt(amount * factor))
        )
    }

    private fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)
    private fun fmt(v: Double): String = ExpressionEvaluator.formatNumber(v)
    private fun money(v: Double): String = String.format(java.util.Locale("pt", "BR"), "%,.2f", v)
}
