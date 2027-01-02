package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

enum class UnitCategory(val label: String, val units: List<UnitDef>) {
    LENGTH(
        "Comprimento",
        listOf(
            UnitDef("m", "Metro", 1.0),
            UnitDef("km", "Quilômetro", 1000.0),
            UnitDef("cm", "Centímetro", 0.01),
            UnitDef("mm", "Milímetro", 0.001),
            UnitDef("mi", "Milha", 1609.344),
            UnitDef("yd", "Jarda", 0.9144),
            UnitDef("ft", "Pé", 0.3048),
            UnitDef("in", "Polegada", 0.0254)
        )
    ),
    AREA(
        "Área",
        listOf(
            UnitDef("m²", "Metro²", 1.0),
            UnitDef("km²", "Quilômetro²", 1_000_000.0),
            UnitDef("cm²", "Centímetro²", 0.0001),
            UnitDef("ha", "Hectare", 10_000.0),
            UnitDef("ft²", "Pé²", 0.09290304),
            UnitDef("ac", "Acre", 4046.8564224)
        )
    ),
    VOLUME(
        "Volume",
        listOf(
            UnitDef("L", "Litro", 1.0),
            UnitDef("mL", "Mililitro", 0.001),
            UnitDef("m³", "Metro cúbico", 1000.0),
            UnitDef("gal", "Galão (US)", 3.785411784),
            UnitDef("cup", "Xícara (US)", 0.2365882365),
            UnitDef("fl oz", "Onça líquida", 0.0295735296)
        )
    ),
    WEIGHT(
        "Massa",
        listOf(
            UnitDef("kg", "Quilograma", 1.0),
            UnitDef("g", "Grama", 0.001),
            UnitDef("mg", "Miligrama", 1e-6),
            UnitDef("lb", "Libra", 0.45359237),
            UnitDef("oz", "Onça", 0.028349523125),
            UnitDef("t", "Tonelada", 1000.0)
        )
    ),
    TEMPERATURE(
        "Temperatura",
        listOf(
            UnitDef("°C", "Celsius", 1.0),
            UnitDef("°F", "Fahrenheit", 1.0),
            UnitDef("K", "Kelvin", 1.0)
        )
    ),
    SPEED(
        "Velocidade",
        listOf(
            UnitDef("km/h", "km/h", 1.0 / 3.6),
            UnitDef("m/s", "m/s", 1.0),
            UnitDef("mph", "mph", 0.44704),
            UnitDef("kn", "Nó", 0.514444444)
        )
    ),
    PRESSURE(
        "Pressão",
        listOf(
            UnitDef("kPa", "Quilopascal", 1000.0),
            UnitDef("Pa", "Pascal", 1.0),
            UnitDef("bar", "Bar", 100_000.0),
            UnitDef("atm", "Atmosfera", 101_325.0),
            UnitDef("psi", "PSI", 6894.75729)
        )
    ),
    ENERGY(
        "Energia",
        listOf(
            UnitDef("kJ", "Quilojoule", 1000.0),
            UnitDef("J", "Joule", 1.0),
            UnitDef("kcal", "Quilocaloria", 4184.0),
            UnitDef("cal", "Caloria", 4.184),
            UnitDef("kWh", "Quilowatt-hora", 3_600_000.0),
            UnitDef("BTU", "BTU", 1055.05585)
        )
    ),
    POWER(
        "Potência",
        listOf(
            UnitDef("W", "Watt", 1.0),
            UnitDef("kW", "Quilowatt", 1000.0),
            UnitDef("MW", "Megawatt", 1_000_000.0),
            UnitDef("hp", "Horsepower", 745.699872),
            UnitDef("cv", "Cavalo-vapor", 735.49875)
        )
    ),
    DENSITY(
        "Densidade",
        listOf(
            UnitDef("kg/m³", "kg/m³", 1.0),
            UnitDef("g/cm³", "g/cm³", 1000.0),
            UnitDef("g/L", "g/L", 1.0),
            UnitDef("lb/ft³", "lb/ft³", 16.0184634)
        )
    ),
    DATA(
        "Dados",
        listOf(
            UnitDef("MB", "Megabyte", 1_000_000.0),
            UnitDef("GB", "Gigabyte", 1_000_000_000.0),
            UnitDef("TB", "Terabyte", 1_000_000_000_000.0),
            UnitDef("KB", "Kilobyte", 1_000.0),
            UnitDef("MiB", "Mebibyte", 1_048_576.0),
            UnitDef("GiB", "Gibibyte", 1_073_741_824.0),
            UnitDef("B", "Byte", 1.0)
        )
    )
}

data class UnitDef(
    val symbol: String,
    val name: String,
    val toBaseFactor: Double
)

object UnitConverterEngine {

    fun convert(
        value: Double,
        category: UnitCategory,
        from: UnitDef,
        to: UnitDef
    ): Double {
        if (from.symbol == to.symbol) return value
        return if (category == UnitCategory.TEMPERATURE) {
            val celsius = when (from.symbol) {
                "°C" -> value
                "°F" -> (value - 32.0) * 5.0 / 9.0
                "K" -> value - 273.15
                else -> value
            }
            when (to.symbol) {
                "°C" -> celsius
                "°F" -> celsius * 9.0 / 5.0 + 32.0
                "K" -> celsius + 273.15
                else -> celsius
            }
        } else {
            val baseValue = value * from.toBaseFactor
            baseValue / to.toBaseFactor
        }
    }

    fun formatValue(value: Double, decimals: Int): String {
        if (!value.isFinite()) return "—"
        val normalized = if (abs(value) < 1e-12) 0.0 else value
        val absVal = abs(normalized)
        return if (absVal >= 1e11 || (absVal > 0 && absVal < 1e-6)) {
            "%.${decimals.coerceIn(1, 6)}E".format(java.util.Locale.US, normalized).replace("+", "")
        } else {
            val exact = BigDecimal.valueOf(normalized)
            var rounded = exact.setScale(decimals.coerceIn(0, 6), RoundingMode.HALF_UP)
            // Um valor pequeno não pode virar "0" só por causa das casas escolhidas
            if (rounded.signum() == 0 && exact.signum() != 0) {
                rounded = exact.round(java.math.MathContext(3, RoundingMode.HALF_UP))
            }
            rounded.stripTrailingZeros().toPlainString()
        }
    }
}
