package app.otto.backend

import app.otto.garage.OfferedCar
import app.otto.garage.SealedCar
import app.otto.garage.SentState
import app.otto.garage.TransferAnswer
import app.otto.garage.TransferLink
import app.otto.garage.TransferRefusal
import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class BackendCarTransfersTest {
    private val http = FakeHttp()
    private val transfers = BackendCarTransfers(http, "https://otto.test/", DebugLog.Off)

    @Test
    fun aSealedCarIsPostedWithItsClaimAndTheCodeIsRead() = runTest {
        http.answer(201, """{"code":"abc","expires_at":"2026-12-28T18:00:00Z"}""")

        val offered = assertIs<TransferAnswer.Done<OfferedCar>>(transfers.offer("claim", byteArrayOf(1, 2, 3))).value

        assertEquals("abc" to Instant.parse("2026-12-28T18:00:00Z"), offered.code to offered.until)
        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/car_transfers", sent.method to sent.url)
        assertEquals("""{"claim":"claim","sealed":"AQID"}""", sent.json)
    }

    @Test
    fun theBuyersPhoneReadsTheSealedCar() = runTest {
        http.answer(200, """{"sealed":"AQID","app_confirmed":true,"sent_at":"2026-12-22T18:00:00Z","expires_at":"2026-12-28T18:00:00Z"}""")

        val car = assertIs<TransferAnswer.Done<SealedCar>>(transfers.open("abc", "claim")).value

        assertContentEquals(byteArrayOf(1, 2, 3), car.sealed)
        assertTrue(car.sellerAppConfirmed)
        assertEquals("https://otto.test/car_transfers/abc/open", http.sent.single().url)
    }

    @Test
    fun theSellerSeesWhetherTheCarArrived() = runTest {
        listOf("waiting" to SentState.Waiting, "taken" to SentState.Taken, "received" to SentState.Received).forEach { (wire, state) ->
            http.answer(200, """{"state":"$wire","expires_at":"2026-12-28T18:00:00Z"}""")
            assertEquals(TransferAnswer.Done(state), transfers.state("abc"))
        }
    }

    @Test
    fun takingConfirmingAndCancellingNeedNoBody() = runTest {
        repeat(3) { http.answer(204, "") }

        assertEquals(List(3) { TransferAnswer.Done(Unit) }, listOf(transfers.take("abc", "claim"), transfers.received("abc", "claim"), transfers.cancel("abc")))
    }

    @Test
    fun eachRefusalKeepsItsMeaning() = runTest {
        listOf(404 to TransferRefusal.Gone, 409 to TransferRefusal.Taken, 429 to TransferRefusal.NoAnswer, 403 to TransferRefusal.NoAnswer, 401 to TransferRefusal.NoAnswer, 500 to TransferRefusal.NoAnswer).forEach { (status, why) ->
            http.answer(status, "{}")
            assertEquals(TransferAnswer.Refused(why), transfers.take("abc", "claim"), "$status")
        }
    }

    @Test
    fun aRefusalThatNamesItsReasonKeepsIt() = runTest {
        listOf("own_transfer" to TransferRefusal.Own, "too_many_open" to TransferRefusal.TooMany, "too_many_transfers" to TransferRefusal.NoAnswer, "all_installs_limit" to TransferRefusal.NoAnswer).forEach { (error, why) ->
            http.answer(429, """{"error":"$error"}""")
            assertEquals(TransferAnswer.Refused(why), transfers.open("abc", "claim"), error)
        }
    }

    @Test
    fun anAnswerThatCannotBeReadIsNoAnswer() = runTest {
        listOf("Created", "[]", "{}", """{"sealed":"%%","app_confirmed":true,"sent_at":"2026-12-22T18:00:00Z"}""", """{"sealed":"AQID","app_confirmed":true,"sent_at":"yesterday"}""").forEach { body ->
            http.answer(200, body)
            assertEquals(TransferAnswer.Refused(TransferRefusal.NoAnswer), transfers.open("abc", "claim"), body)
        }
    }

    @Test
    fun theKeyIsInThePartOfTheLinkThatABrowserKeepsToItself() {
        assertEquals("https://otto.test/car/abc#secret", transfers.address(TransferLink("abc", "secret")))
    }
}
