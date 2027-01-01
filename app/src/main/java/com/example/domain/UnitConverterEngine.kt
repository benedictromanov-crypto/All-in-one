package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

enum class UnitCategory(val label: String, val units: List<UnitDef>) {
    LENGTH(
        "Length",
        listOf(
            UnitDef("m", "Meter", 1.0),
            UnitDef("km", "Kilometer", 1000.0),
            UnitDef("cm", "Centimeter", 0.01),
            UnitDef("mm", "Millimeter", 0.001),
            UnitDef("mi", "Mile", 1609.344),
            UnitDef("yd", "Yard", 0.9144),
            UnitDef("ft", "Foot", 0.3048),
            UnitDef("in", "Inch", 0.0254)
        )
    ),
    WEIGHT(
        "Mass",
        listOf(
            UnitDef("kg", "Kilogram", 1.0),
            UnitDef("g", "Gram", 0.001),
            UnitDef("mg", "Milligram", 1e-6),
            UnitDef("lb", "Pound", 0.45359237),
            UnitDef("oz", "Ounce", 0.028349523125),
            UnitDef("t", "Metric Ton", 1000.0)
        )
    ),
    TEMPERATURE(
        "Temp",
        listOf(
            UnitDef("°C", "Celsius", 1.0),
            UnitDef("°F", "Fahrenheit", 1.0),
            UnitDef("K", "Kelvin", 1.0)
        )
    ),
    VOLUME(
        "Volume",
        listOf(
            UnitDef("L", "Liter", 1.0),
            UnitDef("mL", "Milliliter", 0.001),
            UnitDef("gal", "US Gallon", 3.785411784),
            UnitDef("qt", "US Quart", 0.946352946),
            UnitDef("cup", "US Cup", 0.2365882365),
            UnitDef("fl oz", "Fluid Oz", 0.0295735296)
        )
    ),
    DATA(
        "Data",
        listOf(
            UnitDef("MB", "Megabyte", 1_000_000.0),
            UnitDef("GB", "Gigabyte", 1_000_000_000.0),
            UnitDef("TB", "Terabyte", 1_000_000_000_000.0),
            UnitDef("KB", "Kilobyte", 1_000.0),
            UnitDef("MiB", "Mebibyte", 1_048_576.0),
            UnitDef("GiB", "Gibibyte", 1_073_741_824.0),
            UnitDef("B", "Byte", 1.0)
        )
    ),
    SPEED(
        "Speed",
        listOf(
            UnitDef("km/h", "km per hour", 1.0 / 3.6),
            UnitDef("m/s", "m per sec", 1.0),
            UnitDef("mph", "mi per hour", 0.44704),
            UnitDef("kn", "Knot", 0.514444444)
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
            "%.${decimals.coerceIn(1, 6)}E".format(normalized).replace("+", "")
        } else {
            BigDecimal.valueOf(normalized)
                .setScale(decimals.coerceIn(0, 6), RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
        }
    }
}
