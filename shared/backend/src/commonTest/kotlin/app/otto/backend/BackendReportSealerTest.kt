package app.otto.backend

import app.otto.garage.SealAnswer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class BackendReportSealerTest {
    private val http = FakeHttp()
    private val sealer = BackendReportSealer(http, "https://otto.test/")

    @Test
    fun theFingerprintIsPostedAndTheSealIsRead() = runTest {
        http.answer(201, """{"seal":"eyJh--0f"}""")

        assertEquals("eyJh--0f", assertIs<SealAnswer.Sealed>(sealer.seal("ab12")).seal.value)
        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/report_seals", sent.method to sent.url)
        assertEquals("""{"sha256":"ab12"}""", sent.json)
    }

    @Test
    fun aRefusalOrASealThatWouldBreakTheFileIsNoSeal() = runTest {
        listOf(404 to "", 429 to """{"error":"too_many_reports"}""", 201 to "Created", 201 to "{}", 201 to """{"seal":"two\nlines"}""", 201 to """{"seal":""}""").forEach { (status, body) ->
            http.answer(status, body)
            assertIs<SealAnswer.NotSealed>(sealer.seal("ab12"), "$status $body")
        }
    }

    @Test
    fun theCheckPageIsOnTheSameServer() {
        assertEquals("https://otto.test/report", sealer.checkPage)
    }
}
