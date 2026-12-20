package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class BmwFaultReadTest {
    private val dCanAddressing = listOf(
        "ATSH6F1", "ATCEA12", "ATCRA612", "ATFCSH6F1", "ATFCSD12300000", "ATFCSM1", "ATAL",
        "ATSH7DF", "ATCEA", "ATCRA", "ATFCSM0", "ATNL",
    ).associateWith { "OK" }
    private val e90 = obdLinkCx + dCanAddressing + mapOf(
        "0902" to vinReply("WBAPH5C55BA123456"),
        "03" to "43010011",
        "07" to "4700",
        "0A" to "4A00",
        "0101" to "4101810775 04",
    )
    private val camshaftStuck = DtcCode.parse("P0011")!!

    private suspend fun TestScope.scanned(replies: Map<String, String>, dme: Map<String, String>): Pair<CarScan, FakeAdapter> {
        val adapter = FakeAdapter(backgroundScope, replies, bmwDme = dme)
        return (adapter.oneScan() as ScanOutcome.Scanned).scan to adapter
    }

    private suspend fun TestScope.storedCodesAfterAScan(replies: Map<String, String>, dme: Map<String, String>): Reading<List<DtcCode>> =
        FakeAdapter(backgroundScope, replies, bmwDme = dme).openAdapter { start ->
            val adapter = (start as AdapterStart.Open).adapter
            adapter.scan()
            adapter.codes(CodeKind.Stored)
        }

    private fun fault(code: String, status: Int) = BmwFault(BmwCode.parse(code)!!, status)

    @Test
    fun anEngineComputerOnKwpGivesItsOneFault() = runTest {
        val (scan) = scanned(e90, mapOf("1802FFFF" to "58012A8224"))
        assertEquals(Reading.Read(BmwFaults.Read(BmwFaultService.Kwp2000, listOf(fault("2A82", 0x24)))), scan.bmwEngine)
    }

    @Test
    fun anEngineComputerOnKwpGivesTwoFaultsOverSeveralFrames() = runTest {
        val (scan) = scanned(e90, mapOf("1802FFFF" to "008\r0:58022A8224\r1:2D5A20"))
        val expected = BmwFaults.Read(BmwFaultService.Kwp2000, listOf(fault("2A82", 0x24), fault("2D5A", 0x20)))
        assertEquals(Reading.Read(expected), scan.bmwEngine)
    }

    @Test
    fun aReplyThatStartsWithTheTesterAddressStillReads() = runTest {
        val (scan) = scanned(e90, mapOf("1802FFFF" to "F158012A7C20"))
        assertEquals(Reading.Read(BmwFaults.Read(BmwFaultService.Kwp2000, listOf(fault("2A7C", 0x20)))), scan.bmwEngine)
    }

    @Test
    fun anEngineComputerThatRefusesKwpIsAskedOnUds() = runTest {
        val dme = mapOf("1802FFFF" to "7F1811", "19020C" to "00B\r0:5902FF1301\r1:042F164020\r2:2F")
        val (scan) = scanned(e90, dme)
        val expected = BmwFaults.Read(BmwFaultService.Uds, listOf(fault("130104", 0x2F), fault("164020", 0x2F)))
        assertEquals(Reading.Read(expected), scan.bmwEngine)
    }

    @Test
    fun anEngineComputerWithNoFaultsReadsAsAnEmptyList() = runTest {
        val (scan) = scanned(e90, mapOf("1802FFFF" to "5800"))
        assertEquals(Reading.Read(BmwFaults.Read(BmwFaultService.Kwp2000, emptyList())), scan.bmwEngine)
    }

    @Test
    fun anEngineComputerThatRefusesBothAsksIsRefused() = runTest {
        val (scan) = scanned(e90, mapOf("1802FFFF" to "7F1811", "19020C" to "7F1911"))
        assertEquals(Reading.Read(BmwFaults.DmeRefused), scan.bmwEngine)
    }

    @Test
    fun aSilentEngineComputerMeansTheCarIsNotOnDCan() = runTest {
        val (scan) = scanned(e90, emptyMap())
        assertEquals(Reading.Read(BmwFaults.DmeSilent), scan.bmwEngine)
    }

    @Test
    fun anAdapterThatRejectsExtendedAddressingCannotReachTheEngineComputer() = runTest {
        val (scan, adapter) = scanned(e90 + ("ATCEA12" to "?"), mapOf("1802FFFF" to "58012A8224"))
        assertEquals(Reading.Read(BmwFaults.AdapterCannotAddress), scan.bmwEngine)
        assertTrue("1802FFFF" !in adapter.sent)
    }

    @Test
    fun aCarThatIsNotABmwIsNeverAskedForBmwFaults() = runTest {
        val (scan, adapter) = scanned(e90 + ("0902" to vinReply("1D4GP00R55B123456")), mapOf("1802FFFF" to "58012A8224"))
        assertNull(scan.bmwEngine)
        assertTrue(adapter.sent.none { it.startsWith("ATCEA") || it == "1802FFFF" })
    }

    @Test
    fun aBmwOnAnOlderProtocolIsNeverAskedForBmwFaults() = runTest {
        val (scan, adapter) = scanned(e90 + ("ATDPN" to "A3"), mapOf("1802FFFF" to "58012A8224"))
        assertNull(scan.bmwEngine)
        assertTrue("1802FFFF" !in adapter.sent)
    }

    @Test
    fun genericReadsWorkAfterTheBmwRead() = runTest {
        assertEquals(Reading.Read(listOf(camshaftStuck)), storedCodesAfterAScan(e90, mapOf("1802FFFF" to "58012A8224")))
    }

    @Test
    fun genericReadsWorkAfterTheAdapterRejectedExtendedAddressing() = runTest {
        assertEquals(Reading.Read(listOf(camshaftStuck)), storedCodesAfterAScan(e90 + ("ATCEA12" to "?"), emptyMap()))
    }

    @Test
    fun genericReadsWorkAfterASilentEngineComputer() = runTest {
        assertEquals(Reading.Read(listOf(camshaftStuck)), storedCodesAfterAScan(e90, emptyMap()))
    }
}

private fun vinReply(vin: String): String {
    val hex = vin.map { it.code.hexByte() }
    return "014\r0:490201${hex.take(3).joinToString("")}\r1:${hex.subList(3, 10).joinToString("")}\r2:${hex.subList(10, 17).joinToString("")}"
}
