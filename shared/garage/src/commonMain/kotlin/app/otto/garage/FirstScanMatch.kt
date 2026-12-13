package app.otto.garage

import app.otto.model.CarDetails

internal fun CarDetails.toldMatches(decoded: CarDetails): Boolean {
    if (model == null && year == null) return false
    return listOfNotNull(
        make?.let { sameName(it, decoded.make) },
        model?.let { sameName(it, decoded.model) },
        year?.let { it == decoded.year },
    ).all { it }
}

private fun sameName(told: String, decoded: String?): Boolean = decoded != null && told.nameKey() == decoded.nameKey()

private fun String.nameKey(): String = lowercase().filter(Char::isLetterOrDigit)
