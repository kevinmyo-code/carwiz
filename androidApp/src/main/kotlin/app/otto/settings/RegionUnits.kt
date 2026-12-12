package app.otto.settings

import app.otto.model.Units
import java.util.Locale

private val UNITS_BY_REGION = mapOf("US" to Units.UsCustomary, "GB" to Units.Imperial)

fun unitsFor(locale: Locale): Units = UNITS_BY_REGION[locale.country] ?: Units.Metric
