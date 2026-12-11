package app.otto.obd

import app.otto.model.Vin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class CarReadTest {
    private val vin = Reading.Read(Vin.parse("1D4GP00R55B123456")!!)
    private val kLineCar = cheapClone + mapOf("0100" to "BUS INIT: ...OK\r41 00 BE 3E B8 11", "ATDPN" to "A3")

    private suspend fun <T> TestScope.read(
        replies: Map<String, String>,
        delays: Map<String, Duration> = emptyMap(),
        afterProtocolClose: Map<String, String> = emptyMap(),
        read: suspend Car.() -> T,
    ): T = FakeAdapter(backgroundScope, replies, delays, afterProtocolClose = afterProtocolClose).elm327 {
        (startUp() as StartUp.Ready).car.read()
    }

    private fun codes(vararg text: String) = Reading.Read(text.map { DtcCode.parse(it)!! })

    @Test
    fun vinFromCanMultiFrameReply() = runTest {
        val replies = obdLinkCx + ("0902" to "014\r0:490201314434\r1:47503030523535\r2:42313233343536")
        assertEquals(vin, read(replies) { vin() })
    }

    @Test
    fun vinFromTwoControlUnitsAnsweringAtOnce() = runTest {
        val replies = cheapClone + (
            "0902" to "014\r014\r0: 49 02 01 31 44 34\r0: 49 02 01 31 44 34\r" +
                "1: 47 50 30 30 52 35 35\r1: 47 50 30 30 52 35 35\r2: 42 31 32 33 34 35 36\r2: 42 31 32 33 34 35 36"
            )
        assertEquals(vin, read(replies) { vin() })
    }

    @Test
    fun twoDifferentVinsAreNotRead() = runTest {
        val replies = cheapClone + (
            "0902" to "014\r0: 49 02 01 31 44 34\r1: 47 50 30 30 52 35 35\r2: 42 31 32 33 34 35 36\r" +
                "014\r0: 49 02 01 31 44 34\r1: 47 50 30 30 52 35 35\r2: 42 31 32 33 34 35 37"
            )
        assertEquals(Reading.NotRead.Garbled, read(replies) { vin() })
    }

    @Test
    fun vinFromKLineLines() = runTest {
        val replies = kLineCar + (
            "0902" to "49 02 01 00 00 00 31\r49 02 02 44 34 47 50\r49 02 03 30 30 52 35\r" +
                "49 02 04 35 42 31 32\r49 02 05 33 34 35 36"
            )
        assertEquals(vin, read(replies) { vin() })
    }

    @Test
    fun cutOffVinIsNotRead() = runTest {
        val replies = obdLinkCx + ("0902" to "014\r0:490201314434\r1:47503030523535")
        assertEquals(Reading.NotRead.Garbled, read(replies) { vin() })
    }

    @Test
    fun fillerFromAnUnprogrammedModuleIsNotAVin() = runTest {
        val replies = obdLinkCx + ("0902" to "014\r0:490201303030\r1:30303030303030\r2:30303030303030")
        assertEquals(Reading.NotRead.Garbled, read(replies) { vin() })
    }

    @Test
    fun carWithoutVinServiceIsNoData() = runTest {
        assertEquals(Reading.NotRead.NoData, read(obdLinkCx + ("0902" to "NO DATA")) { vin() })
    }

    @Test
    fun canCodeCountDecidesHowManyPairsAreCodes() = runTest {
        assertEquals(codes("P0133"), read(obdLinkCx + ("03" to "43010133")) { codes(CodeKind.Stored) })
    }

    @Test
    fun cloneThatLeavesCanPaddingStillReadsOneCode() = runTest {
        val replies = cheapClone + ("03" to "43 01 01 33 00 00 00")
        assertEquals(codes("P0133"), read(replies) { codes(CodeKind.Stored) })
    }

    @Test
    fun canMultiFrameCodesOfEveryLetter() = runTest {
        val replies = obdLinkCx + ("03" to "00A\r0:430401334123\r1:9123C100000000")
        assertEquals(codes("P0133", "C0123", "B1123", "U0100"), read(replies) { codes(CodeKind.Stored) })
    }

    @Test
    fun codesFromTwoControlUnitsAreJoined() = runTest {
        val replies = cheapClone + ("03" to "43 02 01 33 04 20\r43 01 07 00")
        assertEquals(codes("P0133", "P0420", "P0700"), read(replies) { codes(CodeKind.Stored) })
    }

    @Test
    fun noStoredCodesIsAnEmptyRead() = runTest {
        assertEquals(codes(), read(obdLinkCx + ("03" to "4300")) { codes(CodeKind.Stored) })
    }

    @Test
    fun kLineCodesSkipZeroPairsAndRepeatedServiceBytes() = runTest {
        val replies = kLineCar + ("03" to "43 01 33 04 20 03 01\r43 01 71 00 00 00 00")
        assertEquals(codes("P0133", "P0420", "P0301", "P0171"), read(replies) { codes(CodeKind.Stored) })
    }

    @Test
    fun lowercaseCloneReplyIsRead() = runTest {
        val replies = cheapClone + ("03" to "43 02 01 33 04 2a")
        assertEquals(codes("P0133", "P042A"), read(replies) { codes(CodeKind.Stored) })
    }

    @Test
    fun pendingCodesUseServiceSeven() = runTest {
        val replies = obdLinkCx + mapOf("03" to "4300", "07" to "47010301")
        assertEquals(codes("P0301"), read(replies) { codes(CodeKind.Pending) })
    }

    @Test
    fun permanentCodesUseServiceTen() = runTest {
        assertEquals(codes("P0420"), read(obdLinkCx + ("0A" to "4A010420")) { codes(CodeKind.Permanent) })
    }

    @Test
    fun olderCarWithoutPermanentCodesIsNoDataNotNoCodes() = runTest {
        assertEquals(Reading.NotRead.NoData, read(obdLinkCx + ("0A" to "NO DATA")) { codes(CodeKind.Permanent) })
        assertEquals(Reading.NotRead.NoData, read(obdLinkCx + ("0A" to "7F0A11")) { codes(CodeKind.Permanent) })
    }

    @Test
    fun codesNeedAKnownProtocolButTheVinDoesNot() = runTest {
        val replies = cheapClone + mapOf(
            "ATDPN" to "?",
            "03" to "43 01 01 33",
            "0902" to "014\r0: 49 02 01 31 44 34\r1: 47 50 30 30 52 35 35\r2: 42 31 32 33 34 35 36",
        )
        assertEquals(Reading.NotRead.ProtocolUnknown to vin, read(replies) { codes(CodeKind.Stored) to vin() })
    }

    @Test
    fun timedOutReadLeavesTheNextReadWorking() = runTest {
        val replies = obdLinkCx + mapOf("03" to "43010133", "07" to "47010301")
        val (stored, pending) = read(replies, delays = mapOf("03" to 10.minutes)) {
            codes(CodeKind.Stored) to codes(CodeKind.Pending)
        }
        assertEquals(Reading.NotRead.TimedOut, stored)
        assertEquals(codes("P0301"), pending)
    }

    @Test
    fun busErrorIsAnAdapterError() = runTest {
        assertEquals(
            Reading.NotRead.AdapterError("CAN ERROR"),
            read(obdLinkCx + ("03" to "CAN ERROR")) { codes(CodeKind.Stored) },
        )
    }

    @Test
    fun dormantKLineIsWokenAfterThreeFailedReads() = runTest {
        val replies = kLineCar + mapOf("0101" to "NO DATA", "0902" to "NO DATA", "03" to "NO DATA")
        val woken = mapOf("0100" to "41 00 BE 3E B8 11", "03" to "43 01 33 00 00 00 00")
        val reads = read(replies, afterProtocolClose = woken) {
            listOf(readiness(), vin(), codes(CodeKind.Stored))
        }
        assertEquals(listOf(Reading.NotRead.NoData, Reading.NotRead.NoData, codes("P0133")), reads)
    }

    @Test
    fun canCarThatAnswersNoDataIsNotReinitialised() = runTest {
        val replies = obdLinkCx + mapOf("0101" to "NO DATA", "0902" to "NO DATA", "03" to "NO DATA")
        val reinitialised = mapOf("03" to "43010133")
        val reads = read(replies, afterProtocolClose = reinitialised) {
            listOf(readiness(), vin(), codes(CodeKind.Stored))
        }
        assertEquals(listOf(Reading.NotRead.NoData, Reading.NotRead.NoData, Reading.NotRead.NoData), reads)
    }

    @Test
    fun checkEngineLightAndSparkMonitors() = runTest {
        val expected = Readiness(
            checkEngineLightOn = true,
            storedCodeCount = 1,
            monitors = mapOf(
                Monitor.Misfire to MonitorState.Complete,
                Monitor.FuelSystem to MonitorState.Complete,
                Monitor.Components to MonitorState.Complete,
                Monitor.Catalyst to MonitorState.Complete,
                Monitor.EvaporativeSystem to MonitorState.Incomplete,
                Monitor.OxygenSensor to MonitorState.Complete,
                Monitor.OxygenSensorHeater to MonitorState.Complete,
            ),
        )
        assertEquals(Reading.Read(expected), read(obdLinkCx + ("0101" to "4101810775 04")) { readiness() })
    }

    @Test
    fun dieselMonitors() = runTest {
        val expected = Readiness(
            checkEngineLightOn = false,
            storedCodeCount = 0,
            monitors = mapOf(
                Monitor.Misfire to MonitorState.Complete,
                Monitor.FuelSystem to MonitorState.Complete,
                Monitor.Components to MonitorState.Complete,
                Monitor.NmhcCatalyst to MonitorState.Complete,
                Monitor.BoostPressure to MonitorState.Incomplete,
            ),
        )
        assertEquals(Reading.Read(expected), read(obdLinkCx + ("0101" to "4101000F0908")) { readiness() })
    }

    @Test
    fun readinessFromTwoControlUnitsIsMerged() = runTest {
        val replies = cheapClone + ("0101" to "41 01 82 01 01 00\r41 01 01 00 01 01")
        val expected = Readiness(
            checkEngineLightOn = true,
            storedCodeCount = 3,
            monitors = mapOf(Monitor.Misfire to MonitorState.Complete, Monitor.Catalyst to MonitorState.Incomplete),
        )
        assertEquals(Reading.Read(expected), read(replies) { readiness() })
    }
}
