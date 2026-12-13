package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class NewStandardTest {
    private val udsCar = cheapClone + mapOf(
        "0100" to "SEARCHING...\rUNABLE TO CONNECT",
        "ATTP6" to "OK",
        "ATTP7" to "OK",
        "22F810" to "NO DATA",
    )
    private val udsAnswer = mapOf("22F810" to "62F81001")

    @Test
    fun carThatAnswersOnlyOnUdsIsTheNewStandard() = runTest {
        val adapter = FakeAdapter(backgroundScope, udsCar, onProtocol = mapOf("ATTP6" to udsAnswer))
        val start = assertIs<StartUp.NewStandard>(adapter.elm327 { startUp() })
        assertEquals("ELM327 v2.1", start.profile.identity)
        assertEquals(listOf("0100", "ATTP6", "22F810"), adapter.sent.dropWhile { it != "0100" })
    }

    @Test
    fun carOn29BitCanIsFoundOnTheSecondTry() = runTest {
        val adapter = FakeAdapter(backgroundScope, udsCar, onProtocol = mapOf("ATTP7" to udsAnswer))
        assertIs<StartUp.NewStandard>(adapter.elm327 { startUp() })
        assertEquals(listOf("0100", "ATTP6", "22F810", "ATTP7", "22F810"), adapter.sent.dropWhile { it != "0100" })
    }

    @Test
    fun cloneThatRejectsAProtocolSkipsToTheNext() = runTest {
        val replies = udsCar + ("ATTP6" to "?")
        val adapter = FakeAdapter(backgroundScope, replies, onProtocol = mapOf("ATTP6" to udsAnswer, "ATTP7" to udsAnswer))
        assertIs<StartUp.NewStandard>(adapter.elm327 { startUp() })
        assertEquals(listOf("0100", "ATTP6", "ATTP7", "22F810"), adapter.sent.dropWhile { it != "0100" })
    }

    @Test
    fun carSilentOnBothStandardsIsNoCarAndTheProtocolSearchIsRestored() = runTest {
        val adapter = FakeAdapter(backgroundScope, udsCar)
        val start = assertIs<StartUp.NoCar>(adapter.elm327 { startUp() })
        assertEquals(Reading.NotRead.AdapterError("UNABLE TO CONNECT"), start.reason)
        assertEquals(listOf("0100", "ATTP6", "22F810", "ATTP7", "22F810", "ATSP0"), adapter.sent.dropWhile { it != "0100" })
    }

    @Test
    fun failedUdsProbesDoNotRestartTheClassicCarSearch() = runTest {
        val adapter = FakeAdapter(backgroundScope, udsCar + ("22F810" to "CAN ERROR"))
        assertIs<StartUp.NoCar>(adapter.elm327 { startUp() })
        assertFalse("ATPC" in adapter.sent, adapter.sent.toString())
        assertEquals(1, adapter.sent.count { it == "0100" })
    }

    @Test
    fun aRefusalOfTheUdsQuestionIsNotTheNewStandard() = runTest {
        val adapter = FakeAdapter(backgroundScope, udsCar + ("22F810" to "7F2231"))
        assertIs<StartUp.NoCar>(adapter.elm327 { startUp() })
        assertEquals("ATSP0", adapter.sent.last())
    }

    @Test
    fun twoControllersAnsweringIsStillTheNewStandard() = runTest {
        val adapter = FakeAdapter(backgroundScope, udsCar, onProtocol = mapOf("ATTP6" to mapOf("22F810" to "62F81001\r62F81001")))
        assertIs<StartUp.NewStandard>(adapter.elm327 { startUp() })
    }

    @Test
    fun classicCarIsNeverAskedTheUdsQuestion() = runTest {
        val adapter = FakeAdapter(backgroundScope, cheapClone)
        assertIs<StartUp.Ready>(adapter.elm327 { startUp() })
        assertFalse(adapter.sent.any { it == "22F810" || it.startsWith("ATTP") }, adapter.sent.toString())
    }

    @Test
    fun scanOfANewStandardCarSaysSoAndKeepsTheProfile() = runTest {
        val adapter = FakeAdapter(backgroundScope, udsCar, onProtocol = mapOf("ATTP6" to udsAnswer))
        val outcome = assertIs<ScanOutcome.NewStandard>(adapter.oneScan())
        assertEquals("ELM327 v2.1", outcome.profile.identity)
    }
}
