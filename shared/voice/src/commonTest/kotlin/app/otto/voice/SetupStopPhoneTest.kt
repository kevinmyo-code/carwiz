package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertTrue

class SetupStopPhoneTest {
    @Test
    fun thePermissionPromptIsDescribedWithoutNamingAPhone() {
        val step = SetupStop.PermissionMissing.nextStep
        assertTrue("Android" !in step && "iPhone" !in step, step)
    }

    @Test
    fun theIphoneHasItsOwnSettingsStep() {
        val steps = SetupStop.entries.filter { it.waitsForPermission }.map { it.nextStep }
        assertTrue(steps.any { "iPhone" in it && "Android" !in it && "Nearby devices" !in it }, steps.joinToString("\n"))
    }
}
