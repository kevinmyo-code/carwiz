package app.otto.backend

import app.otto.voice.DailyLimitReached
import app.otto.voice.UsageLimit
import app.otto.voice.VoiceLog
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
    private val noCheck = AppCheck(http, "https://otto.test/", Platform.Android, { error("no answer here offers a check") }, registrations(), VoiceLog {})
    private val keys = BackendVoiceKeys(http, "https://otto.test/", noCheck, clock, now = { wall })

    private fun minted(n: Int) = """{"expires_in":3600,"cartesia":{"token":"cartesia-$n"},"bedrock":{"key":"bedrock-$n","region":"us-east-2"},"voice_keys_today":$n,"daily_voice_key_limit":24}"""

    @Test
    fun theKeysArePostedForAndRead() = runTest {
        http.answer(201, minted(1))

        assertEquals(
            VoiceKeys("cartesia-1", BedrockGrant("bedrock-1", "us-east-2")),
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
        assertEquals("bedrock-2", keys.bedrock().key)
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
    fun keysFromAnOlderDeployIgnoreTheGeminiKeysItStillSends() = runTest {
        http.answer(201, """{"expires_in":600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"},"vertex":{"token":"v"},"gemini_live":{"token":"g"}}""")

        assertEquals(VoiceKeys("c", BedrockGrant("b", "us-east-2")), keys.current())
    }

    @Test
    fun aMissingBedrockKeyFailsLoudlyAndNamesTheSecrets() = runTest {
        http.answer(201, """{"expires_in":600,"cartesia":{"token":"c"}}""")

        assertEquals(
            "the backend sent no bedrock key, so its deploy needs BEDROCK_TOKEN_ACCESS_KEY_ID and BEDROCK_TOKEN_SECRET_ACCESS_KEY",
            assertFailsWith<BackendRefused> { keys.bedrock() }.message,
        )
    }

    @Test
    fun keysWithAMissingFieldFailLoudly() = runTest {
        http.answer(201, """{"expires_in":3600,"cartesia":{"token":"c"},"bedrock":{"key":"b"}}""")

        assertEquals("the backend sent voice keys with no bedrock region", assertFailsWith<BackendRefused> { keys.current() }.message)
    }
}
