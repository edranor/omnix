package org.edranor.timbrix.shared.domain.utils

import kotlin.math.round

object FractionalMath {
    fun parseToDouble(value: String): Double? {
        val clean = value.replace(",", ".")
        val doubleVal = clean.toDoubleOrNull()
        if (doubleVal != null) return doubleVal

        // Try unicode fractions
        return when (clean) {
            "¼" -> 0.25
            "½" -> 0.5
            "¾" -> 0.75
            else -> null
        }
    }

    fun formatFraction(value: Double): String {
        val rounded = round(value * 100).toInt()
        val intPart = value.toInt()
        val fractionPart = rounded % 100

        val fractionString =
            when (fractionPart) {
                25 -> "1/4"
                50 -> "1/2"
                75 -> "3/4"
                else -> return value.toString().removeSuffix(".0")
            }

        return if (intPart > 0) "$intPart $fractionString" else fractionString
    }
}
