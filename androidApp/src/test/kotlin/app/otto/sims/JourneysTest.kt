package app.otto.sims

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
class JourneysTest(private val name: String) {
    @Test
    fun theJourneyPassesWithItsScriptedModel() {
        val journey = SimScenarios.all(SimScenarios.journeys()).single { it.name == name }
        assertTrue(journey.scripted, "$name scripts no model rounds, so CI cannot run it")
        val model = ScriptedTurns(journey)
        val record = runBlocking { SimWorld(journey).call(model) }
        val failures = record.failures + model.unplayed()
        assertTrue(failures.isEmpty(), "${failures.joinToString("\n")}\n${record.json()}")
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun journeys(): List<String> = SimScenarios.all(SimScenarios.journeys()).map { it.name }
    }
}
