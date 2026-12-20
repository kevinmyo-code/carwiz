package app.otto.backend

import app.otto.voice.DailyLimitReached
import app.otto.voice.UsageLimit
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
    private var wall = Instant.parse("2026-12-20T12:00:00Z")
    private val keys = BackendVoiceKeys(http, "https://otto.test/", clock, now = { wall })

    private fun minted(n: Int) = """{"expires_in":3600,"cartesia":{"token":"cartesia-$n"},"vertex":{"token":"vertex-$n","project":"otto-test","region":"global"},"bedrock":{"key":"bedrock-$n","region":"us-east-2"},"gemini_live":{"token":"auth_tokens/live-$n"},"voice_keys_today":$n,"daily_voice_key_limit":24}"""

    @Test
    fun theKeysArePostedForAndRead() = runTest {
        http.answer(201, minted(1))

        assertEquals(
            VoiceKeys("cartesia-1", VertexGrant("vertex-1", "otto-test", "global"), BedrockGrant("bedrock-1", "us-east-2"), "auth_tokens/live-1"),
            keys.current(),
        )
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
        assertEquals("vertex-2", keys.vertex().token)
        assertEquals(2, http.sent.size)
    }

    @Test
    fun theBedrockRegionIsKnownFromExpiredKeysWithoutFetchingNewOnes() = runTest {
        http.answer(201, minted(1))

        assertEquals("us-east-2", keys.bedrockRegion())
        clock += 120.minutes
        wall += 120.minutes
        assertEquals("us-east-2", keys.bedrockRegion())
        assertEquals(1, http.sent.size)
    }

    @Test
    fun keysHeldWhileThePhoneSleptAreFetchedAgain() = runTest {
        http.answer(201, minted(1))
        http.answer(201, minted(2))

        keys.current()
        clock += 1.minutes
        wall += 60.minutes
        assertEquals("cartesia-2", keys.current().cartesiaToken)
    }

    @Test
    fun theDailyCapIsTheDailyLimitWithTheTimeItResets() = runTest {
        http.answer(429, """{"error":"today's talk minutes are used","why":"talk_limit","resets_at":"2026-12-19T00:00:00Z"}""")

        assertEquals(Instant.parse("2026-12-19T00:00:00Z"), assertFailsWith<DailyLimitReached> { keys.current() }.resetsAt)
    }

    @Test
    fun eachRefusalReasonNamesItsLimit() = runTest {
        http.answer(429, """{"why":"spend_limit","resets_at":"2027-01-01T00:00:00Z"}""")
        http.answer(429, """{"why":"all_installs_limit","resets_at":"2026-12-21T00:00:00Z"}""")
        http.answer(429, """{"why":"daily_limit"}""")

        assertEquals(UsageLimit.ThisMonthsSpend, assertFailsWith<DailyLimitReached> { keys.current() }.limit)
        assertEquals(UsageLimit.TodaysKeys, assertFailsWith<DailyLimitReached> { keys.current() }.limit)
        assertEquals(UsageLimit.TodaysKeys, assertFailsWith<DailyLimitReached> { keys.current() }.limit)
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
    fun keysFromADeployWithOnlyOneModelCarryOnlyThatModelsKey() = runTest {
        http.answer(201, """{"expires_in":600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"}}""")

        assertEquals(VoiceKeys("c", vertex = null, bedrock = BedrockGrant("b", "us-east-2"), geminiLive = null), keys.current())
        assertEquals(BedrockGrant("b", "us-east-2"), keys.bedrock())
    }

    @Test
    fun aBrainWhoseKeyTheBackendDidNotSendFailsLoudlyAndNamesTheSecrets() = runTest {
        http.answer(201, """{"expires_in":600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"}}""")

        val refused = assertFailsWith<BackendRefused> { keys.vertex() }
        assertEquals(
            "the backend sent no vertex key for the voice picked in Settings, so its deploy needs GOOGLE_TOKEN_MINTER_KEY, VERTEX_PROJECT, and VERTEX_CALLER_SERVICE_ACCOUNT",
            refused.message,
        )
    }

    @Test
    fun theGeminiLiveTokenIsReadAndAMissingOneNamesTheGeminiAndVertexSecrets() = runTest {
        http.answer(201, minted(1))
        assertEquals("auth_tokens/live-1", keys.geminiLive())

        clock += 60.minutes
        http.answer(201, """{"expires_in":600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"}}""")
        assertEquals(
            "the backend sent no gemini_live key for the voice picked in Settings, so its deploy needs GEMINI_API_KEY, GOOGLE_TOKEN_MINTER_KEY, VERTEX_PROJECT, and VERTEX_CALLER_SERVICE_ACCOUNT",
            assertFailsWith<BackendRefused> { keys.geminiLive() }.message,
        )
    }

    @Test
    fun keysWithAMissingFieldFailLoudly() = runTest {
        http.answer(201, """{"expires_in":3600,"cartesia":{"token":"c"},"vertex":{"token":"v","project":"otto-test"}}""")

        assertEquals("the backend sent voice keys with no vertex region", assertFailsWith<BackendRefused> { keys.current() }.message)
    }
}
