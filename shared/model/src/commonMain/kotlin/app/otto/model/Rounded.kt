package app.otto.model

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

fun Double.rounded(decimals: Int, signed: Boolean = false): String {
    val scaled = (this * 10.0.pow(decimals)).roundToLong()
    val sign = if (scaled < 0) "-" else if (signed && scaled > 0) "+" else ""
    val digits = abs(scaled).toString().padStart(decimals + 1, '0')
    if (decimals == 0) return "$sign$digits"
    return "$sign${digits.dropLast(decimals)}.${digits.takeLast(decimals)}"
}
