package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals

class BmwFaultsTest {
    private fun fault(status: Int) = BmwFault(BmwCode.parse("130108")!!, status)

    private fun failingNow(service: BmwFaultService, status: Int): Boolean = fault(status).let { BmwFaults.Read(service, listOf(it)).failingNow(it) }

    @Test
    fun aUdsFaultWhoseTestFailsNowIsFailingNow() {
        assertEquals(true, failingNow(BmwFaultService.Uds, 0x09))
    }

    @Test
    fun aUdsFaultThatIsOnlyConfirmedIsNotFailingNow() {
        assertEquals(false, failingNow(BmwFaultService.Uds, 0x08))
    }

    @Test
    fun aKwpFaultIsNeverSaidToBeFailingNowBecauseItsStatusLayoutIsUnconfirmed() {
        assertEquals(false, failingNow(BmwFaultService.Kwp2000, 0x01))
    }
}
