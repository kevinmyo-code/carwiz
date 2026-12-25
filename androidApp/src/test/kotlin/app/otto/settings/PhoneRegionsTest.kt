package app.otto.settings

import android.content.Context
import android.content.pm.PackageManager
import android.telephony.TelephonyManager
import androidx.test.core.app.ApplicationProvider
import app.otto.model.Units
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class PhoneRegionsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun simFrom(country: String) {
        shadowOf(context.packageManager).setSystemFeature(PackageManager.FEATURE_TELEPHONY, true)
        shadowOf(context.getSystemService(TelephonyManager::class.java)).setSimCountryIso(country)
    }

    @Test
    fun aPhoneInAmericanEnglishWithASingaporeSimIsInBothRegions() {
        simFrom("sg")
        assertEquals(setOf("US", "sg"), phoneRegions(context, Locale.US))
    }

    @Test
    fun theRegionPreferenceCountsAsTheLocalesRegion() {
        simFrom("")
        assertEquals(setOf("SG", ""), phoneRegions(context, Locale.forLanguageTag("en-US-u-rg-sgzzzz")))
    }

    @Test
    fun aPhoneInAmericanEnglishWithASingaporeSimGetsMetricUnits() {
        simFrom("sg")
        assertEquals(Units.Metric, unitsOn(context, Locale.US))
    }

    @Test
    fun aPhoneInAmericanEnglishWithAnAmericanSimKeepsMiles() {
        simFrom("us")
        assertEquals(Units.UsCustomary, unitsOn(context, Locale.US))
    }

    @Test
    fun aTabletWithNoSimSlotHasOnlyTheLocalesRegion() {
        shadowOf(context.packageManager).setSystemFeature(PackageManager.FEATURE_TELEPHONY, false)
        assertEquals(setOf("SG"), phoneRegions(context, Locale.forLanguageTag("en-SG")))
    }
}
