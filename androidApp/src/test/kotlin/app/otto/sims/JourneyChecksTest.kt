package app.otto.sims

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlinx.coroutines.runBlocking

class JourneyChecksTest {
    private fun failures(name: String, edit: (String) -> String): List<String> {
        val folder = SimScenarios.journeys()
        val journey = SimScenarios.parse(name, edit(File(folder, "$name.json").readText()), folder)
        return runBlocking { SimWorld(journey).call(ScriptedTurns(journey)) }.failures
    }

    @Test
    fun aLookupThatCameBackFailsATurnThatExpectsNothingToldBack() {
        val failures = failures("misfire_comes_back") { it.replace("\"told_back\": [\"consult\"]", "\"told_back\": []") }
        assertContains(failures, "turn 9: the app told back [consult], not [nothing]")
    }

    @Test
    fun aMileageThePhotoDidNotShowFailsTheOdometerCheck() {
        val failures = failures("photos_and_logbook") { it.replace("\"odometer_miles\": 91234", "\"odometer_miles\": 91235") }
        assertContains(failures, "after: the newest odometer reading is 91234 mi, not 91235 mi")
    }
}
