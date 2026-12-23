package app.otto.settings

import app.otto.model.Units
import java.util.Locale

private const val REGION_OVERRIDE = "rg"
private const val REGION_LENGTH = 2

fun unitsFor(locale: Locale): Units = Units.ofRegion(regionOf(locale))

internal fun regionOf(locale: Locale): String =
    locale.getUnicodeLocaleType(REGION_OVERRIDE)?.take(REGION_LENGTH)?.uppercase(Locale.ROOT) ?: locale.country
