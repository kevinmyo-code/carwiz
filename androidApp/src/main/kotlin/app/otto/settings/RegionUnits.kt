package app.otto.settings

import app.otto.model.Units
import java.util.Locale

private val UNITS_BY_REGION = mapOf("US" to Units.UsCustomary, "GB" to Units.Imperial)

private const val REGION_OVERRIDE = "rg"
private const val REGION_LENGTH = 2

fun unitsFor(locale: Locale): Units = UNITS_BY_REGION[regionOf(locale)] ?: Units.Metric

private fun regionOf(locale: Locale): String =
    locale.getUnicodeLocaleType(REGION_OVERRIDE)?.take(REGION_LENGTH)?.uppercase(Locale.ROOT) ?: locale.country
