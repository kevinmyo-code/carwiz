package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class HandoverDeskTest {
    private val now = ms(1_797_966_000_000)
    private val server = FakeCarTransferServer(now)
    private val sellers = SyncedPhone()
    private val buyers = SyncedPhone()
    private val civic = wholeCivic.id

    private fun TestScope.desk(phone: SyncedPhone) =
        HandoverDesk(CarHandovers(phone.saved, server, KeyedCipher, object : Clock { override fun now(): Instant = now }, DebugLog.Off, EmptyCoroutineContext), backgroundScope)

    private suspend fun TestScope.sellerDesk(): HandoverDesk {
        sellers.holds(Garage(listOf(wholeCivic)))
        return desk(sellers).also {
            it.look(civic)
            runCurrent()
        }
    }

    private suspend fun TestScope.sentLink(): String {
        val desk = sellerDesk()
        desk.send(civic)
        runCurrent()
        val (code, key) = assertIs<SendState.Waiting>(desk.giving.value?.state).address.substringAfter("/car/").split("#")
        return "otto-car://car/$code/$key"
    }

    @Test
    fun aCarThatWasNeverSentIsReadyToSend() = runTest {
        assertEquals(Giving(civic, SendState.NotSent, busy = false), sellerDesk().giving.value)
    }

    @Test
    fun twoQuickTapsMakeOneLink() = runTest {
        val desk = sellerDesk()
        desk.send(civic)
        desk.send(civic)
        runCurrent()
        assertEquals(1, server.rows.size)
    }

    @Test
    fun aFailedSendKeepsTheScreenAndSaysWhy() = runTest {
        val desk = sellerDesk()
        server.offline = true
        desk.send(civic)
        runCurrent()
        assertEquals(Giving(civic, SendState.NotSent, busy = false, failed = TransferRefusal.NoAnswer), desk.giving.value)
    }

    @Test
    fun anOpenedLinkIsShownThenAddedThenPutAway() = runTest {
        val link = sentLink()
        val desk = desk(buyers)
        desk.opened(link)
        assertEquals(Taking.Opening, desk.taking.value)
        runCurrent()
        assertIs<Taking.Offered>(desk.taking.value)
        assertEquals(0, buyers.garage().cars.size)

        desk.add()
        runCurrent()
        val added = assertIs<Taking.Added>(desk.taking.value).car
        assertNotNull(buyers.garage().car(added))

        desk.close()
        assertNull(desk.taking.value)
    }

    @Test
    fun aLostConnectionWhileAddingKeepsTheOfferForAnotherTry() = runTest {
        val link = sentLink()
        val desk = desk(buyers)
        desk.opened(link)
        runCurrent()
        server.offline = true
        desk.add()
        runCurrent()
        assertEquals(true, assertIs<Taking.Offered>(desk.taking.value).failed)

        server.offline = false
        desk.add()
        runCurrent()
        assertIs<Taking.Added>(desk.taking.value)
    }

    @Test
    fun anAddUnderWayCannotBeClosed() = runTest {
        val link = sentLink()
        val desk = desk(buyers)
        desk.opened(link)
        runCurrent()
        desk.add()
        desk.close()
        runCurrent()
        assertIs<Taking.Added>(desk.taking.value)
    }

    @Test
    fun aCancelledLinkSaysItHasEnded() = runTest {
        val link = sentLink()
        server.rows.clear()
        val desk = desk(buyers)
        desk.opened(link)
        runCurrent()
        assertEquals(Taking.Ended(TakeEnd.Gone), desk.taking.value)
    }

    @Test
    fun openingTheScreenAgainWhileTheLinkIsMadeKeepsTheLink() = runTest {
        val desk = sellerDesk()
        desk.send(civic)
        desk.look(civic)
        desk.look(CarId("other"))
        desk.look(civic)
        runCurrent()
        assertIs<SendState.Waiting>(desk.giving.value?.state)
        assertNotNull(sellers.garage().car(civic)?.sent)
        assertEquals(1, server.rows.size)
    }

    @Test
    fun aSecondLinkDuringAnAddDoesNotStopTheAdd() = runTest {
        val link = sentLink()
        val desk = desk(buyers)
        desk.opened(link)
        runCurrent()
        desk.add()
        desk.opened(link)
        desk.openAgain()
        runCurrent()
        assertIs<Taking.Added>(desk.taking.value)
    }

    @Test
    fun aDamagedCarLinkSaysSoAndAnotherKindOfLinkIsLeftAlone() = runTest {
        val desk = desk(buyers)
        assertEquals(false, desk.opened("https://example.com"))
        assertNull(desk.taking.value)
        assertEquals(true, desk.opened("otto-car://car/short"))
        assertEquals(Taking.Ended(TakeEnd.Unreadable), desk.taking.value)
    }
}
