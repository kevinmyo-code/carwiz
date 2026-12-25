package app.otto.settings

import android.content.Context
import app.otto.model.Units
import java.util.Locale

private const val REGION_OVERRIDE = "rg"
private const val REGION_LENGTH = 2
private const val SINGAPORE = "SG"

fun unitsOn(context: Context, locale: Locale): Units =
    if (phoneRegions(context, locale).any { it.equals(SINGAPORE, ignoreCase = true) }) Units.Metric else unitsFor(locale)

fun unitsFor(locale: Locale): Units = Units.ofRegion(regionOf(locale))

internal fun regionOf(locale: Locale): String =
    locale.getUnicodeLocaleType(REGION_OVERRIDE)?.take(REGION_LENGTH)?.uppercase(Locale.ROOT) ?: locale.country
