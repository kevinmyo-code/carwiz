package app.otto.backend

import app.otto.voice.DailyLimitReached
import app.otto.voice.UsageLimit
import app.otto.voice.VoiceLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.TestTimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class BackendVoiceKeysTest {
    private val http = FakeHttp()
    private val clock = TestTimeSource()
    private var wall = Instant.parse("2026-12-20T12:00:00Z")
    private val noCheck = AppCheck(http, "https://otto.test/", Platform.Android, { error("no answer here offers a check") }, registrations(), VoiceLog {})

    private fun TestScope.voiceKeys() = BackendVoiceKeys(http, "https://otto.test/", noCheck, backgroundScope, clock, now = { wall })

    private fun minted(n: Int) = """{"expires_in":3600,"cartesia":{"token":"cartesia-$n"},"bedrock":{"key":"bedrock-$n","region":"us-east-2"},"voice_keys_today":$n,"daily_voice_key_limit":24}"""

    @Test
    fun theKeysArePostedForAndRead() = runTest {
        val keys = voiceKeys()
        http.answer(201, minted(1))

        assertEquals(
            VoiceKeys("cartesia-1", BedrockGrant("bedrock-1", "us-east-2"), anthropicToken = null),
            keys.current(),
        )
        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/voice_tokens", sent.method to sent.url)
    }

    @Test
    fun theKeysAreReusedUntilFiveMinutesBeforeTheyExpire() = runTest {
        val keys = voiceKeys()
        http.answer(201, minted(1))

        keys.current()
        clock += 54.minutes
        assertEquals("cartesia-1", keys.current().cartesiaToken)
        assertEquals(1, http.sent.size)
    }

    @Test
    fun keysInTheirLastFiveMinutesAreGivenAtOnceWhileNewOnesComeBehindThem() = runTest {
        val keys = voiceKeys()
        http.answer(201, minted(1))
        http.answer(201, minted(2))
        keys.current()
        clock += 56.minutes
        http.takes = 190.milliseconds

        assertEquals("bedrock-1", keys.bedrock().key)
        assertEquals("cartesia-1", keys.current().cartesiaToken)
        assertEquals(0, testScheduler.currentTime)
        advanceTimeBy(191.milliseconds)

        assertEquals("bedrock-2", keys.bedrock().key)
        assertEquals(2, http.sent.size)
    }

    @Test
    fun keysInTheirLastMinuteAreTooOldToUseSoTheCallerWaits() = runTest {
        val keys = voiceKeys()
        http.answer(201, minted(1))
        http.answer(201, minted(2))
        keys.current()
        clock += 59.minutes

        assertEquals("cartesia-2", keys.current().cartesiaToken)
    }

    @Test
    fun aCallerThatGivesUpLeavesTheFetchRunningForTheNextOne() = runTest {
        val keys = voiceKeys()
        http.answer(201, minted(1))
        http.takes = 200.milliseconds

        val droppedGuess = launch { keys.current() }
        delay(150.milliseconds)
        droppedGuess.cancel()

        assertEquals("cartesia-1", keys.current().cartesiaToken)
        assertEquals(200, testScheduler.currentTime)
        assertEquals(1, http.sent.size)
    }

    @Test
    fun aLimitReachedBehindTheKeysStopsTheNextAsk() = runTest {
        val keys = voiceKeys()
        http.answer(201, minted(1))
        repeat(2) { http.answer(429, """{"why":"talk_limit","resets_at":"2026-12-21T00:00:00Z"}""") }
        keys.current()
        clock += 56.minutes

        assertEquals("cartesia-1", keys.current().cartesiaToken)
        runCurrent()

        assertEquals(UsageLimit.TodaysTalk, assertFailsWith<DailyLimitReached> { keys.current() }.limit)
    }

    @Test
    fun aBackendThatFailsBehindTheKeysCostsNothingWhileTheyStillWork() = runTest {
        val keys = voiceKeys()
        http.answer(201, minted(1))
        http.answer(502, "")
        http.answer(201, minted(2))
        keys.current()
        clock += 56.minutes

        repeat(2) {
            assertEquals("cartesia-1", keys.current().cartesiaToken)
            runCurrent()
        }
        assertEquals("cartesia-2", keys.current().cartesiaToken)
    }

    @Test
    fun theBedrockRegionIsKnownFromExpiredKeysWithoutFetchingNewOnes() = runTest {
        val keys = voiceKeys()
        http.answer(201, minted(1))

        assertEquals("us-east-2", keys.bedrockRegion())
        clock += 120.minutes
        wall += 120.minutes
        assertEquals("us-east-2", keys.bedrockRegion())
        assertEquals(1, http.sent.size)
    }

    @Test
    fun theModelHostsCanBeAskedForWithoutTakingAKey() = runTest {
        http.answer(200, """{"bedrock":{"region":"us-east-2"},"anthropic":{"ready":true}}""")

        assertEquals(ModelHosts("us-east-2", anthropicReady = true), voiceKeys().modelHosts())
        assertEquals(HttpRequest(HttpMethod.Get, "https://otto.test/voice_tokens"), http.sent.single())
    }

    @Test
    fun anthropicIsReadyOnlyWhenTheBackendSaysSo() = runTest {
        for (unready in listOf("", ""","anthropic":{"ready":false}""", ""","anthropic":{}""", ""","anthropic":null""", ""","anthropic":{"ready":{}}""")) {
            http.answer(200, """{"bedrock":{"region":"us-east-2"}$unready}""")

            assertEquals(ModelHosts("us-east-2", anthropicReady = false), voiceKeys().modelHosts(), unready)
        }
    }

    @Test
    fun aBackendThatNamesNoRegionIsARefusal() = runTest {
        val nameless = listOf("", "<html>", "[]", "{}", """{"bedrock":{}}""", """{"bedrock":{"region":" "}}""").map { HttpAnswer(200, it) }
        val refusals = listOf(403, 404, 503).map { HttpAnswer(it, """{"bedrock":{"region":"us-east-2"}}""") }
        for (answer in nameless + refusals) {
            http.answer(answer.status, answer.body)
            assertFailsWith<BackendRefused>("${answer.status} ${answer.body}") { voiceKeys().modelHosts() }
        }
    }

    @Test
    fun keysHeldWhileThePhoneSleptAreFetchedAgain() = runTest {
        val keys = voiceKeys()
        http.answer(201, minted(1))
        http.answer(201, minted(2))

        keys.current()
        clock += 1.minutes
        wall += 60.minutes
        assertEquals("cartesia-2", keys.current().cartesiaToken)
    }

    @Test
    fun theDailyCapIsTheDailyLimitWithTheTimeItResets() = runTest {
        val keys = voiceKeys()
        http.answer(429, """{"error":"today's talk minutes are used","why":"talk_limit","resets_at":"2026-12-19T00:00:00Z"}""")

        assertEquals(Instant.parse("2026-12-19T00:00:00Z"), assertFailsWith<DailyLimitReached> { keys.current() }.resetsAt)
    }

    @Test
    fun eachRefusalReasonNamesItsLimit() = runTest {
        val keys = voiceKeys()
        http.answer(429, """{"why":"spend_limit","resets_at":"2027-01-01T00:00:00Z"}""")
        http.answer(429, """{"why":"all_installs_limit","resets_at":"2026-12-21T00:00:00Z"}""")
        http.answer(429, """{"why":"daily_limit"}""")

        assertEquals(UsageLimit.ThisMonthsSpend, assertFailsWith<DailyLimitReached> { keys.current() }.limit)
        assertEquals(UsageLimit.TodaysKeys, assertFailsWith<DailyLimitReached> { keys.current() }.limit)
        assertEquals(UsageLimit.TodaysKeys, assertFailsWith<DailyLimitReached> { keys.current() }.limit)
    }

    @Test
    fun aDailyCapWithNoReadableResetTimeIsStillTheDailyLimit() = runTest {
        val keys = voiceKeys()
        http.answer(429, """{"error":"today's voice key limit is reached","resets_at":"tomorrow"}""")
        http.answer(429, "Too Many Requests")

        assertEquals(null, assertFailsWith<DailyLimitReached> { keys.current() }.resetsAt)
        assertEquals(null, assertFailsWith<DailyLimitReached> { keys.current() }.resetsAt)
    }

    @Test
    fun aRefusalNamesTheStatusAndTheBackendsReasonAndIsNotKept() = runTest {
        val keys = voiceKeys()
        http.answer(503, """{"error":"the backend has no direct voice secrets: CARTESIA_API_KEY"}""")
        http.answer(201, minted(1))

        val refused = assertFailsWith<BackendRefused> { keys.current() }
        assertEquals("the backend answered 503 to voice keys: {\"error\":\"the backend has no direct voice secrets: CARTESIA_API_KEY\"}", refused.message)
        assertEquals("cartesia-1", keys.current().cartesiaToken)
    }

    @Test
    fun keysFromAnOlderDeployIgnoreTheGeminiKeysItStillSends() = runTest {
        val keys = voiceKeys()
        http.answer(201, """{"expires_in":600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"},"vertex":{"token":"v"},"gemini_live":{"token":"g"}}""")

        assertEquals(VoiceKeys("c", BedrockGrant("b", "us-east-2"), anthropicToken = null), keys.current())
    }

    @Test
    fun theAnthropicTokenIsReadWhenTheBackendHasOne() = runTest {
        http.answer(201, """{"expires_in":600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"},"anthropic":{"token":"a"}}""")

        assertEquals(VoiceKeys("c", BedrockGrant("b", "us-east-2"), anthropicToken = "a"), voiceKeys().current())
    }

    @Test
    fun aMissingBedrockKeyFailsLoudlyAndNamesTheSecrets() = runTest {
        val keys = voiceKeys()
        http.answer(201, """{"expires_in":600,"cartesia":{"token":"c"}}""")

        assertEquals(
            "the backend sent no bedrock key, so its deploy needs BEDROCK_TOKEN_ACCESS_KEY_ID and BEDROCK_TOKEN_SECRET_ACCESS_KEY",
            assertFailsWith<BackendRefused> { keys.bedrock() }.message,
        )
    }

    @Test
    fun keysWithAMissingFieldFailLoudly() = runTest {
        val keys = voiceKeys()
        http.answer(201, """{"expires_in":3600,"cartesia":{"token":"c"},"bedrock":{"key":"b"}}""")

        assertEquals("the backend sent voice keys with no bedrock region", assertFailsWith<BackendRefused> { keys.current() }.message)

        http.answer(201, """{"expires_in":3600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"},"anthropic":{"token":" "}}""")
        assertEquals("the backend sent voice keys with no anthropic token", assertFailsWith<BackendRefused> { keys.current() }.message)
    }
}
