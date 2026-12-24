package app.otto.backend

import app.otto.voice.AccountStop
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class BackendAccountStopsTest {
    private val http = FakeHttp()
    private val log = mutableListOf<String>()

    @Test
    fun aStopIsPostedWithItsServiceAndReasonAndNothingElse() = runTest {
        http.answer(204)

        BackendAccountStops(http, "https://otto.test/", this) { log += it }.stopped(AccountStop.CartesiaCredits)
        testScheduler.advanceUntilIdle()

        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/account_stops", sent.method to sent.url)
        assertEquals("""{"service":"cartesia","reason":"credits"}""", sent.json)
        assertEquals(emptyList<String>(), log)
    }

    @Test
    fun anAppTheBackendCannotConfirmIsNoVendorsAccountSoNothingIsSent() = runTest {
        BackendAccountStops(http, "https://otto.test", this) { log += it }.stopped(AccountStop.AppUnconfirmed)
        testScheduler.advanceUntilIdle()

        assertEquals(emptyList(), http.sent)
    }

    @Test
    fun aReportThatFailsIsLoggedAndDoesNotThrowIntoTheCall() = runTest {
        http.answer(403)
        val stops = BackendAccountStops(http, "https://otto.test", this) { log += it }

        stops.stopped(AccountStop.BedrockQuota)
        testScheduler.advanceUntilIdle()
        http.unreachable = true
        stops.stopped(AccountStop.AnthropicCredits)
        testScheduler.advanceUntilIdle()

        assertEquals(
            listOf("account_stop report refused account=bedrock reason=quota status=403", "account_stop report failed account=anthropic reason=credits why=the connection dropped"),
            log,
        )
    }
}
