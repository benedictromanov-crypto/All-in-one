package com.example.domain

import java.time.LocalDate

data class CalcField(
    val label: String,
    val default: String,
    val isText: Boolean = false,
    val options: List<String> = emptyList()
)

class CalculatorSpec(
    val id: String,
    val title: String,
    val description: String,
    val group: String,
    val fields: List<CalcField>,
    private val compute: (Inputs) -> CalcFieldResult
) {
    class Inputs(private val fields: List<CalcField>, private val values: List<String>) {
        fun text(index: Int) = values[index].trim()
        fun num(index: Int): Double = parseDecimal(values[index])
            ?: throw IllegalArgumentException("Preencha \"${fields[index].label}\" com um número")
        fun int(index: Int): Int {
            val value = num(index)
            require(value % 1.0 == 0.0 && value in -1_000_000_000.0..1_000_000_000.0) {
                "\"${fields[index].label}\" precisa ser um número inteiro"
            }
            return value.toInt()
        }
    }

    fun calculate(values: List<String>): CalcFieldResult = try {
        compute(Inputs(fields, values))
    } catch (e: IllegalArgumentException) {
        CalcFieldResult(e.message ?: "Valores inválidos", emptyList())
    }
}

object CalculatorSpecs {
    const val MATH = "Matemática"
    const val FINANCE = "Dinheiro"
    const val TIME = "Tempo e datas"
    const val DAILY = "Dia a dia"

    fun all(today: LocalDate = LocalDate.now()): List<CalculatorSpec> = listOf(
        CalculatorSpec("percent", "Porcentagem", "Parte, acréscimo e desconto", MATH,
            listOf(CalcField("Valor", "1000"), CalcField("Porcentagem (%)", "10"))
        ) { CalculatorsEngine.percentage(it.num(0), it.num(1)) },
        CalculatorSpec("rule3", "Regra de três", "Direta ou inversa", MATH,
            listOf(
                CalcField("A", "10"), CalcField("está para B", "20"), CalcField("assim como C", "30"),
                CalcField("Proporção", "Direta", options = listOf("Direta", "Inversa"))
            )
        ) { CalculatorsEngine.ruleOfThree(it.num(0), it.num(1), it.num(2), it.text(3) == "Inversa") },
        CalculatorSpec("quadratic", "Equação do 2º grau", "ax² + bx + c = 0", MATH,
            listOf(CalcField("a", "1"), CalcField("b", "-5"), CalcField("c", "6"))
        ) { CalculatorsEngine.quadraticEquation(it.num(0), it.num(1), it.num(2)) },
        CalculatorSpec("fraction", "Frações", "Somar, subtrair, multiplicar e dividir", MATH,
            listOf(
                CalcField("Numerador 1", "1"), CalcField("Denominador 1", "2"),
                CalcField("Operação", "+", options = listOf("+", "-", "×", "÷")),
                CalcField("Numerador 2", "1"), CalcField("Denominador 2", "3")
            )
        ) {
            CalculatorsEngine.fractionOp(
                it.int(0).toLong(), it.int(1).toLong(), it.int(3).toLong(), it.int(4).toLong(), it.text(2)
            )
        },
        CalculatorSpec("average", "Média e mediana", "Lista de valores", MATH,
            listOf(CalcField("Valores separados por ; ou espaço", "7; 8,5; 9; 10", isText = true))
        ) { input ->
            val values = input.text(0).split(';', ' ', '\n').filter { it.isNotBlank() }
                .map { raw -> parseDecimal(raw) ?: throw IllegalArgumentException("\"$raw\" não é um número") }
            CalculatorsEngine.average(values.joinToString(";"))
        },

        CalculatorSpec("compound", "Juros compostos", "Com aporte mensal", FINANCE,
            listOf(
                CalcField("Valor inicial (R$)", "1000"), CalcField("Juros ao mês (%)", "1"),
                CalcField("Meses", "12"), CalcField("Aporte mensal (R$)", "200")
            )
        ) { CalculatorsEngine.compoundInterest(it.num(0), it.num(1), it.int(2), it.num(3)) },
        CalculatorSpec("simple", "Juros simples", "Total e juros no período", FINANCE,
            listOf(CalcField("Capital (R$)", "1000"), CalcField("Juros ao mês (%)", "2"), CalcField("Meses", "12"))
        ) { CalculatorsEngine.simpleInterest(it.num(0), it.num(1), it.int(2)) },
        CalculatorSpec("installment", "Parcelamento", "Valor da parcela e juros totais", FINANCE,
            listOf(CalcField("Valor financiado (R$)", "3000"), CalcField("Juros ao mês (%)", "2,5"), CalcField("Parcelas", "12"))
        ) { CalculatorsEngine.installment(it.num(0), it.num(1), it.int(2)) },
        CalculatorSpec("margin", "Margem de lucro", "Lucro, margem e markup", FINANCE,
            listOf(CalcField("Custo (R$)", "60"), CalcField("Preço de venda (R$)", "100"))
        ) { CalculatorsEngine.profitMargin(it.num(0), it.num(1)) },
        CalculatorSpec("compare", "Comparar preços", "Qual embalagem compensa", FINANCE,
            listOf(
                CalcField("Preço A (R$)", "8,90"), CalcField("Quantidade A", "500"),
                CalcField("Preço B (R$)", "15,90"), CalcField("Quantidade B", "1000")
            )
        ) { CalculatorsEngine.priceComparison(it.num(0), it.num(1), it.num(2), it.num(3)) },
        CalculatorSpec("split", "Dividir a conta", "Com gorjeta, sem perder centavos", FINANCE,
            listOf(CalcField("Total da conta (R$)", "150"), CalcField("Gorjeta (%)", "10"), CalcField("Pessoas", "3"))
        ) { ExtraTools.splitBill(it.num(0), it.num(1), it.int(2)) },

        CalculatorSpec("datediff", "Diferença entre datas", "Dias, meses e anos", TIME,
            listOf(
                CalcField("Data inicial (AAAA-MM-DD)", today.toString(), isText = true),
                CalcField("Data final (AAAA-MM-DD)", today.plusDays(30).toString(), isText = true)
            )
        ) { CalculatorsEngine.dateDifference(it.text(0), it.text(1)) },
        CalculatorSpec("timediff", "Diferença entre horários", "Inclui virada de dia", TIME,
            listOf(CalcField("Início (HH:MM)", "08:30", isText = true), CalcField("Fim (HH:MM)", "17:45", isText = true))
        ) { CalculatorsEngine.timeDifference(it.text(0), it.text(1)) },
        CalculatorSpec("age", "Idade exata", "E dias até o aniversário", TIME,
            listOf(CalcField("Nascimento (AAAA-MM-DD)", "2000-01-15", isText = true))
        ) { CalculatorsEngine.ageCalculator(it.text(0)) },

        CalculatorSpec("energy", "Consumo de energia", "Custo mensal de um aparelho", DAILY,
            listOf(
                CalcField("Potência (W)", "1500"), CalcField("Horas por dia", "1"),
                CalcField("Dias no mês", "30"), CalcField("Tarifa (R$/kWh)", "0,85")
            )
        ) { CalculatorsEngine.energyConsumption(it.num(0), it.num(1), it.int(2), it.num(3)) },
        CalculatorSpec("fuel", "Combustível", "Litros e custo da viagem", DAILY,
            listOf(CalcField("Distância (km)", "300"), CalcField("Consumo (km/L)", "12"), CalcField("Preço por litro (R$)", "6,00"))
        ) { CalculatorsEngine.fuelCalculator(it.num(0), it.num(1), it.num(2)) },
        CalculatorSpec("paint", "Tinta para parede", "Litros, latas e galões", DAILY,
            listOf(CalcField("Área (m²)", "40"), CalcField("Demãos", "2"), CalcField("Rendimento (m²/L)", "10"))
        ) { CalculatorsEngine.constructionPaint(it.num(0), it.int(1), it.num(2)) },
        CalculatorSpec("recipe", "Escalar receita", "Ajusta a quantidade pelas porções", DAILY,
            listOf(CalcField("Porções da receita", "4"), CalcField("Porções desejadas", "6"), CalcField("Quantidade do ingrediente", "200"))
        ) { CalculatorsEngine.recipeScaler(it.num(0), it.num(1), it.num(2)) }
    )
}
