package app.otto.voice

import app.otto.model.CarDetails

internal fun CarDetails.fits(known: List<CarDetails>): Boolean =
    make.sameNameOrUnsaid(known.map { it.make }) && model.sameNameOrUnsaid(known.map { it.model })

internal fun String?.sameNameOrUnsaid(known: List<String?>): Boolean {
    val said = this ?: return true
    val names = known.filterNotNull()
    return names.isEmpty() || names.any { isSameName(said, it) }
}

private fun isSameName(one: String, other: String): Boolean {
    val ones = wordsSoFar(one)
    val others = wordsSoFar(other)
    return ones.lastOrNull()?.let(others::contains) == true || others.lastOrNull()?.let(ones::contains) == true
}

private fun wordsSoFar(name: String): List<String> =
    name.lowercase().map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("").split(' ').filter { it.isNotEmpty() }.runningReduce(String::plus)
