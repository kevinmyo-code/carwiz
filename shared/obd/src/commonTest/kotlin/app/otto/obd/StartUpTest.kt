package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class StartUpTest {
    @Test
    fun obdLinkIsKnownByItsStnChip() = runTest {
        val start = assertIs<StartUp.Ready>(FakeAdapter(backgroundScope, obdLinkCx).elm327 { startUp() })
        assertTrue(start.profile.isStn)
        assertEquals("STN2120 v5.10.3", start.profile.stnIdentity)
        assertEquals("ELM327 v1.4b", start.profile.identity)
        assertEquals(AdapterSetting.entries.toSet(), start.profile.accepted)
        assertEquals(ObdProtocol.Can11Bit500k, start.car.protocol)
    }

    @Test
    fun cloneWithFakeVersionIsNotTakenForAnStnChip() = runTest {
        val start = assertIs<StartUp.Ready>(FakeAdapter(backgroundScope, cheapClone).elm327 { startUp() })
        assertFalse(start.profile.isStn)
        assertEquals("ELM327 v2.1", start.profile.identity)
    }

    @Test
    fun commandsTheCloneRejectsAreRecordedAndStartUpGoesOn() = runTest {
        val start = assertIs<StartUp.Ready>(FakeAdapter(backgroundScope, cheapClone).elm327 { startUp() })
        assertEquals(
            setOf(
                AdapterSetting.EchoOff,
                AdapterSetting.SpacesOff,
                AdapterSetting.HeadersOff,
                AdapterSetting.AutomaticProtocol,
            ),
            start.profile.accepted,
        )
        assertEquals(ObdProtocol.Can11Bit500k, start.car.protocol)
    }

    @Test
    fun settingsAnAdapterRejectedBeforeAreNotSentAgain() = runTest {
        val first = assertIs<StartUp.Ready>(FakeAdapter(backgroundScope, cheapClone).elm327 { startUp() })
        val adapter = FakeAdapter(backgroundScope, cheapClone)
        val again = assertIs<StartUp.Ready>(adapter.elm327 { startUp(known = first.profile) })
        assertFalse("ATL0" in adapter.sent || "ATST96" in adapter.sent, adapter.sent.toString())
        assertTrue("ATE0" in adapter.sent && "ATH0" in adapter.sent, adapter.sent.toString())
        assertEquals(setOf(AdapterSetting.LinefeedsOff, AdapterSetting.LongerCarWait), again.profile.rejected)
        assertEquals(first.profile, again.profile)
    }

    @Test
    fun settingThatGotNoClearReplyIsTriedAgain() = runTest {
        val slow = FakeAdapter(backgroundScope, obdLinkCx, delays = mapOf("ATST96" to 10.minutes))
        val first = assertIs<StartUp.Ready>(slow.elm327 { startUp() })
        assertEquals(SettingReply.Unclear, first.profile.replies[AdapterSetting.LongerCarWait])
        val adapter = FakeAdapter(backgroundScope, obdLinkCx)
        val again = assertIs<StartUp.Ready>(adapter.elm327 { startUp(known = first.profile) })
        assertTrue("ATST96" in adapter.sent)
        assertEquals(AdapterSetting.entries.toSet(), again.profile.accepted)
    }

    @Test
    fun cloneThatKeepsEchoingStillStartsUp() = runTest {
        val start = FakeAdapter(backgroundScope, cheapClone, echo = true).elm327 { startUp() }
        assertIs<StartUp.Ready>(start)
        assertEquals("ELM327 v2.1", start.profile.identity)
    }

    @Test
    fun stiThatNeverAnswersOnlyTurnsOffStnDetection() = runTest {
        val adapter = FakeAdapter(backgroundScope, cheapClone, delays = mapOf("STI" to 10.minutes))
        val start = assertIs<StartUp.Ready>(adapter.elm327 { startUp() })
        assertFalse(start.profile.isStn)
    }

    @Test
    fun lateReplyIsNotReadAsTheAnswerToTheNextCommand() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx, delays = mapOf("STI" to 2500.milliseconds, "0100" to 1.seconds))
        val start = assertIs<StartUp.Ready>(adapter.elm327 { startUp() })
        assertFalse(start.profile.isStn)
        assertEquals(ObdProtocol.Can11Bit500k, start.car.protocol)
    }

    @Test
    fun theReplyToACancelledCommandIsNotReadAsTheAnswerToTheNextCommand() = runTest {
        val adapter = FakeAdapter(
            backgroundScope,
            mapOf("ATI" to "ELM327 v1.4b", "ATDPN" to "A6"),
            delays = mapOf("ATI" to 500.milliseconds, "ATDPN" to 1.seconds),
        )
        val answer = adapter.elm327 {
            coroutineScope {
                val asking = launch { send("ATI", Elm327.AT_REPLY) }
                delay(100)
                asking.cancelAndJoin()
                send("ATDPN", Elm327.AT_REPLY)
            }
        }
        assertEquals(listOf("A6"), answer)
    }

    @Test
    fun slowFirstProtocolSearchStillFindsTheCar() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx, delays = mapOf("0100" to 8.seconds))
        assertIs<StartUp.Ready>(adapter.elm327 { startUp() })
    }

    @Test
    fun silentAdapterIsReportedAsSilent() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx, delays = mapOf("ATZ" to 10.minutes))
        assertEquals(StartUp.AdapterSilent, adapter.elm327 { startUp() })
    }

    @Test
    fun ignitionOffLeavesTheAdapterReadyButNoCar() = runTest {
        val replies = obdLinkCx + ("0100" to "SEARCHING...\rUNABLE TO CONNECT")
        val start = assertIs<StartUp.NoCar>(FakeAdapter(backgroundScope, replies).elm327 { startUp() })
        assertEquals(Reading.NotRead.AdapterError("UNABLE TO CONNECT"), start.reason)
        assertTrue(start.profile.isStn)
    }

    @Test
    fun carThatDoesNotAnswerIsNoData() = runTest {
        val replies = cheapClone + ("0100" to "NO DATA")
        val start = assertIs<StartUp.NoCar>(FakeAdapter(backgroundScope, replies).elm327 { startUp() })
        assertEquals(Reading.NotRead.NoData, start.reason)
    }

    @Test
    fun canBusErrorIsAnAdapterError() = runTest {
        val replies = cheapClone + ("0100" to "CAN ERROR")
        val start = assertIs<StartUp.NoCar>(FakeAdapter(backgroundScope, replies).elm327 { startUp() })
        assertEquals(Reading.NotRead.AdapterError("CAN ERROR"), start.reason)
    }

    @Test
    fun kLineCarWithBusInitIsFound() = runTest {
        val replies = cheapClone + mapOf(
            "0100" to "SEARCHING...\rBUS INIT: ...OK\r41 00 BE 3E B8 11",
            "ATDPN" to "A3",
        )
        val start = assertIs<StartUp.Ready>(FakeAdapter(backgroundScope, replies).elm327 { startUp() })
        assertEquals(ObdProtocol.Iso9141, start.car.protocol)
    }

    @Test
    fun failedKLineInitIsAnAdapterError() = runTest {
        val replies = cheapClone + ("0100" to "SEARCHING...\rBUS INIT: ...ERROR")
        val start = assertIs<StartUp.NoCar>(FakeAdapter(backgroundScope, replies).elm327 { startUp() })
        assertEquals(Reading.NotRead.AdapterError("BUS INIT: ...ERROR"), start.reason)
    }

    @Test
    fun rejectedProtocolQueryLeavesTheProtocolUnknown() = runTest {
        val replies = cheapClone + ("ATDPN" to "?")
        val start = assertIs<StartUp.Ready>(FakeAdapter(backgroundScope, replies).elm327 { startUp() })
        assertEquals(null, start.car.protocol)
    }
}
