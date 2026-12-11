package com.example.market

import java.util.Locale
import kotlin.math.roundToInt

object PriceUnitConverter {
    /**
     * Converts a price quoted in INR per [fromUnit] ("kg", "quintal", "quintals", "tonne", "tonnes")
     * into INR per quintal (100 kg).
     */
    fun toPerQuintal(price: Double, fromUnit: String): Double {
        return when (fromUnit.lowercase(Locale.US).trim()) {
            "kg" -> price * 100.0
            "tonne", "tonnes" -> price / 10.0
            else -> price // quintal / quintals
        }
    }

    /**
     * Converts a price per quintal (100 kg) into the requested display unit ("kg", "quintal", "tonne").
     */
    fun fromPerQuintal(pricePerQuintal: Double, toUnit: String): Double {
        return when (toUnit.lowercase(Locale.US).trim()) {
            "kg" -> pricePerQuintal / 100.0
            "tonne", "tonnes" -> pricePerQuintal * 10.0
            else -> pricePerQuintal
        }
    }

    /**
     * Converts quantity in ("kg", "quintals", "quintal", "tonnes", "tonne") to quintals.
     */
    fun quantityToQuintals(quantity: Double, quantityUnit: String): Double {
        return when (quantityUnit.lowercase(Locale.US).trim()) {
            "kg" -> quantity / 100.0
            "tonne", "tonnes" -> quantity * 10.0
            else -> quantity
        }
    }

    /**
     * Calculates total estimated value in INR for a given lot quantity and price per quintal.
     */
    fun computeLotValueInr(quantity: Double, quantityUnit: String, pricePerQuintal: Double): Double {
        val qtyQuintals = quantityToQuintals(quantity.coerceAtLeast(0.0), quantityUnit)
        return qtyQuintals * pricePerQuintal.coerceAtLeast(0.0)
    }

    fun formatInr(amount: Double, unit: String? = null): String {
        val formatted = if (amount < 100.0 && amount % 1.0 != 0.0) {
            String.format(Locale.US, "%.2f", amount)
        } else {
            amount.roundToInt().toString()
        }
        return if (unit.isNullOrBlank()) "₹$formatted" else "₹$formatted/$unit"
    }
}
