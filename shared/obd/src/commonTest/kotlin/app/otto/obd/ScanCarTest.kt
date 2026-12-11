package app.otto.obd

import app.otto.model.Vin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest

class ScanCarTest {
    private val vinReply = "0902" to "014\r0:490201314434\r1:47503030523535\r2:42313233343536"

    @Test
    fun scanReadsTheVinEveryKindOfCodeAndTheMonitors() = runTest {
        val replies = obdLinkCx + vinReply + mapOf(
            "03" to "43010133",
            "07" to "47010301",
            "0A" to "4A00",
            "0101" to "4101810775 04",
        )
        val outcome = FakeAdapter(backgroundScope, replies).scanCar()
        val scan = (outcome as ScanOutcome.Scanned).scan
        assertEquals(Reading.Read(Vin.parse("1D4GP00R55B123456")!!), scan.vin)
        assertEquals(Reading.Read(listOf(DtcCode.parse("P0133")!!)), scan.stored)
        assertEquals(Reading.Read(listOf(DtcCode.parse("P0301")!!)), scan.pending)
        assertEquals(Reading.Read(emptyList()), scan.permanent)
        assertEquals(true, (scan.readiness as Reading.Read).value.checkEngineLightOn)
        assertEquals("STN2120 v5.10.3", outcome.profile.stnIdentity)
    }

    @Test
    fun scanUsesTheProfileItIsGiven() = runTest {
        val known = AdapterProfile("ELM327 v2.1", null, AdapterSetting.entries.associateWith { SettingReply.Rejected })
        val adapter = FakeAdapter(backgroundScope, cheapClone)
        val outcome = adapter.scanCar(known = known)
        assertEquals(known, (outcome as ScanOutcome.Scanned).profile)
        assertEquals(listOf("ATZ"), adapter.sent.takeWhile { it != "ATI" })
    }

    @Test
    fun aReadThatFailsStaysAFailureInTheScan() = runTest {
        val replies = obdLinkCx + vinReply + mapOf("03" to "4300", "07" to "4700", "0A" to "NO DATA", "0101" to "CAN ERROR")
        val scan = (FakeAdapter(backgroundScope, replies).scanCar() as ScanOutcome.Scanned).scan
        assertEquals(Reading.NotRead.NoData, scan.permanent)
        assertEquals(Reading.NotRead.AdapterError("CAN ERROR"), scan.readiness)
    }

    @Test
    fun adapterThatNeverAnswersIsSilent() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx, delays = mapOf("ATZ" to 10.minutes))
        assertEquals(ScanOutcome.AdapterSilent, adapter.scanCar())
    }

    @Test
    fun adapterThatCannotReachTheCarIsNoCar() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx + ("0100" to "UNABLE TO CONNECT"))
        val noCar = assertIs<ScanOutcome.NoCar>(adapter.scanCar())
        assertTrue(noCar.profile.isStn)
    }

    @Test
    fun linkThatDropsMidScanIsLostNotTimedOut() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx + vinReply, dropsOn = "03")
        assertEquals(ScanOutcome.LinkLost, adapter.scanCar())
    }
}
