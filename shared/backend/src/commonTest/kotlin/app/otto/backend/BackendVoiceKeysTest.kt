package app.otto.backend

import app.otto.voice.DailyLimitReached
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.TestTimeSource
import kotlinx.coroutines.test.runTest

class BackendVoiceKeysTest {
    private val http = FakeHttp()
    private val clock = TestTimeSource()
    private val keys = BackendVoiceKeys(http, "https://otto.test/", clock)

    private fun minted(n: Int) = """{"expires_in":3600,"cartesia":{"token":"cartesia-$n"},"vertex":{"token":"vertex-$n","project":"otto-test","region":"global"},"bedrock":{"key":"bedrock-$n","region":"us-east-2"},"voice_keys_today":$n,"daily_voice_key_limit":24}"""

    @Test
    fun theKeysArePostedForAndRead() = runTest {
        http.answer(201, minted(1))

        assertEquals(VoiceKeys("cartesia-1", "vertex-1", "otto-test", "global"), keys.current())
        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/voice_tokens", sent.method to sent.url)
    }

    @Test
    fun theKeysAreReusedUntilFiveMinutesBeforeTheyExpire() = runTest {
        http.answer(201, minted(1))
        http.answer(201, minted(2))

        keys.current()
        clock += 54.minutes
        assertEquals("cartesia-1", keys.current().cartesiaToken)
        clock += 2.minutes
        assertEquals("vertex-2", keys.current().vertexToken)
        assertEquals(2, http.sent.size)
    }

    @Test
    fun theDailyCapIsTheDailyLimitWithTheTimeItResets() = runTest {
        http.answer(429, """{"error":"today's talk minutes are used","why":"talk_limit","resets_at":"2026-12-19T00:00:00Z"}""")

        assertEquals(Instant.parse("2026-12-19T00:00:00Z"), assertFailsWith<DailyLimitReached> { keys.current() }.resetsAt)
    }

    @Test
    fun aDailyCapWithNoReadableResetTimeIsStillTheDailyLimit() = runTest {
        http.answer(429, """{"error":"today's voice key limit is reached","resets_at":"tomorrow"}""")
        http.answer(429, "Too Many Requests")

        assertEquals(null, assertFailsWith<DailyLimitReached> { keys.current() }.resetsAt)
        assertEquals(null, assertFailsWith<DailyLimitReached> { keys.current() }.resetsAt)
    }

    @Test
    fun aRefusalNamesTheStatusAndTheBackendsReasonAndIsNotKept() = runTest {
        http.answer(503, """{"error":"the backend has no direct voice secrets: CARTESIA_API_KEY"}""")
        http.answer(201, minted(1))

        val refused = assertFailsWith<BackendRefused> { keys.current() }
        assertEquals("the backend answered 503 to voice keys: {\"error\":\"the backend has no direct voice secrets: CARTESIA_API_KEY\"}", refused.message)
        assertEquals("cartesia-1", keys.current().cartesiaToken)
    }

    @Test
    fun keysWithAMissingFieldFailLoudly() = runTest {
        http.answer(201, """{"expires_in":3600,"cartesia":{"token":"c"},"vertex":{"token":"v","project":"otto-test"}}""")

        assertEquals("the backend sent voice keys with no vertex region", assertFailsWith<BackendRefused> { keys.current() }.message)
    }
}
