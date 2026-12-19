package app.otto.model

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

private const val GROUP = 3

fun Double.rounded(decimals: Int, signed: Boolean = false, grouped: Boolean = false): String {
    val scaled = (this * 10.0.pow(decimals)).roundToLong()
    val sign = if (scaled < 0) "-" else if (signed && scaled > 0) "+" else ""
    val digits = abs(scaled).toString().padStart(decimals + 1, '0')
    val whole = digits.dropLast(decimals).let { if (grouped) it.grouped() else it }
    if (decimals == 0) return "$sign$whole"
    return "$sign$whole.${digits.takeLast(decimals)}"
}

private fun String.grouped(): String = reversed().chunked(GROUP).joinToString(",").reversed()
