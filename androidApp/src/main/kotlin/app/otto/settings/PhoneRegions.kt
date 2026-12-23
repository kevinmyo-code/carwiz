package app.otto.settings

import android.content.Context
import android.content.pm.PackageManager
import android.telephony.TelephonyManager
import java.util.Locale

fun phoneRegions(context: Context, locale: Locale): Set<String> = setOfNotNull(regionOf(locale), simCountry(context))

private fun simCountry(context: Context): String? =
    if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) context.getSystemService(TelephonyManager::class.java).simCountryIso else null
