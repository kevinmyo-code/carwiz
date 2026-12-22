package app.otto.sims

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlinx.coroutines.runBlocking

class JourneyChecksTest {
    private val folder = SimScenarios.journeys()

    private fun edited(name: String, edit: (String) -> String): SimScenario {
        val text = File(folder, "$name.json").readText()
        val changed = edit(text)
        check(changed != text) { "the edit left $name unchanged" }
        return SimScenarios.parse(name, changed, folder)
    }

    private fun failures(name: String, edit: (String) -> String): List<String> {
        val journey = edited(name, edit)
        return runBlocking { SimWorld(journey).call(ScriptedTurns(journey)) }.failures
    }

    private fun refusal(name: String, edit: (String) -> String): String =
        assertFailsWith<IllegalArgumentException> { edited(name, edit) }.message.orEmpty()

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

    @Test
    fun aTraceThatPlaysAValueTheCarNeverReportsIsRefused() {
        val refused = refusal("light_on_bmw") { it.replace("\"engine_load_percent\": 30", "\"throttle_percent\": 30") }
        assertContains(refused, "throttle_percent")
    }

    @Test
    fun aTurnThatCoversAFeatureTheListLacksIsRefused() {
        val refused = refusal("light_on_bmw") { it.replace("\"covers\": [\"off_topic\"]", "\"covers\": [\"oil_wizardry\"]") }
        assertContains(refused, "oil_wizardry is not a feature")
    }

    @Test
    fun aStepThatMovesTheAdapterIntoAGuestCarTheJourneyLacksIsRefused() {
        val refused = refusal("light_on_bmw") { it.replace("{\"for_s\": 10, \"live\"", "{\"for_s\": 10, \"adapter\": \"in_guest_car\", \"live\"") }
        assertContains(refused, "no \"guest_car\"")
    }
}
