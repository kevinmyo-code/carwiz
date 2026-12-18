package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class ToolArgumentsLogTest {
    private val now = Instant.parse("2026-12-13T09:00:00Z")

    private fun runs(call: ModelEvent.ToolCall, said: String): List<String> {
        lateinit var log: List<String>
        runTest {
            val parts = OttoCallParts(
                this,
                AudioMode.ChatOnly,
                tools = SavingCarTools(gtiWithACatalystCode, gtiWithACatalystCode, now),
                rounds = listOf(listOf(call), emptyList()),
            )
            val calling = launch { parts.call.run() }
            delay(1_000)
            parts.call.type(said)
            delay(2_000)
            calling.cancel()
            log = parts.log
        }
        return log
    }

    @Test
    fun aServiceLogShowsTheItemAndWhetherItIsNotKnown() {
        val log = runs(ModelEvent.ToolCall("log_service", mapOf("item" to "brake_pads", "not_known" to "true")), "No idea.")
        assertTrue(log.any { it == "tool_args name=log_service args=item:brake_pads,not_known:true" }, log.joinToString("\n"))
    }

    @Test
    fun valuesThatCouldIdentifyTheUserAreLoggedOnlyAsGiven() {
        val save = ModelEvent.ToolCall("save_car_details", mapOf("make" to "Honda", "odometer_miles" to "48200", "not_known" to "engine, fuel"))
        val log = runs(save, "A Honda with 48,200 miles. No idea about the engine or fuel.")
        assertTrue(log.any { it == "tool_args name=save_car_details args=make:given,not_known:engine+fuel,odometer_miles:given" }, log.joinToString("\n"))
        assertTrue(log.none { "Honda" in it || "48200" in it }, log.joinToString("\n"))
    }

    @Test
    fun aDetailsValueOutsideItsAllowedSetIsLoggedAsOther() {
        val save = ModelEvent.ToolCall(
            "save_car_details",
            mapOf("fuel" to "Diesel from Jane", "not_known" to "engine, 1HGCM82633A004352", "odometer_confirmed" to "yes Bob"),
        )
        val log = runs(save, "No idea about the engine.")
        assertTrue(log.any { it == "tool_args name=save_car_details args=fuel:other,not_known:engine+other,odometer_confirmed:other" }, log.joinToString("\n"))
        assertTrue(log.none { "Jane" in it || "1HGCM" in it || "Bob" in it }, log.joinToString("\n"))
    }

    @Test
    fun aServiceValueOutsideItsAllowedSetIsLoggedAsOther() {
        val log = runs(ModelEvent.ToolCall("log_service", mapOf("item" to "brakes at Joe's", "not_known" to "ask Sue")), "No idea.")
        assertTrue(log.any { it == "tool_args name=log_service args=item:other,not_known:other" }, log.joinToString("\n"))
        assertTrue(log.none { "Joe" in it || "Sue" in it }, log.joinToString("\n"))
    }

    @Test
    fun secondsAreLoggedOnlyAsAWholeNumber() {
        val log = runs(ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "90 Tom")), "What just happened?")
        assertTrue(log.any { it == "tool_args name=summarize_live_data args=seconds:other" }, log.joinToString("\n"))
    }

    @Test
    fun theCallLogKeepsEveryArgumentWhileTheDebugLogShowsOnlyGiven() = runTest {
        val save = ModelEvent.ToolCall("save_car_details", mapOf("make" to "Honda", "odometer_miles" to "48200"))
        val parts = OttoCallParts(this, AudioMode.ChatOnly, tools = SavingCarTools(gtiWithACatalystCode, gtiWithACatalystCode, now), rounds = listOf(listOf(save), emptyList()))
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.type("It's a Honda with 48,200 miles.")
        delay(2_000)
        calling.cancel()
        val recorded = parts.call.logged().map { it.line }
        assertTrue("""tool_args name=save_car_details args={"make":"Honda","odometer_miles":"48200"}""" in recorded, recorded.joinToString("\n"))
        assertTrue(recorded.none { it.startsWith("tool_args") && "given" in it }, recorded.joinToString("\n"))
        assertTrue(parts.log.any { it == "tool_args name=save_car_details args=make:given,odometer_miles:given" }, parts.log.joinToString("\n"))
    }
}
