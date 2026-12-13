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
        assertTrue(log.any { it == "tool_args name=save_car_details args=make:given,not_known:engine,fuel,odometer_miles:given" }, log.joinToString("\n"))
        assertTrue(log.none { "Honda" in it || "48200" in it }, log.joinToString("\n"))
    }
}
