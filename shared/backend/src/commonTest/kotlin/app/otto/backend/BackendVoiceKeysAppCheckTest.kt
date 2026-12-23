package app.otto.backend

import app.otto.voice.AccountRefused
import app.otto.voice.AccountStop
import app.otto.voice.DailyLimitReached
import app.otto.voice.VoiceLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class BackendVoiceKeysAppCheckTest {
    private val http = FakeHttp()
    private val prover = FakeProver()
    private val token = AppProof.PlayIntegrity("the-token")
    private val offered = """"app_check":{"challenge":"the-challenge","nonce":"the-nonce"}"""
    private val refusal = """{"error":"this app is not confirmed","why":"app_check",$offered}"""
    private val askedForKeys = "https://otto.test/voice_tokens"
    private val sentProof = "https://otto.test/app_checks"

    private fun keysWith(extra: String = "") = """{"expires_in":3600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"}$extra}"""

    private fun TestScope.voiceKeys() =
        BackendVoiceKeys(http, "https://otto.test", AppCheck(http, "https://otto.test", Platform.Android, prover, backgroundScope, VoiceLog {}), backgroundScope)

    private fun urls() = http.sent.map { it.url }

    @Test
    fun anOfferGivesTheKeysAtOnceAndProvesTheAppInTheBackground() = runTest {
        val proof = CompletableDeferred<AppProof>()
        prover.waitsFor(proof)
        http.answer(201, keysWith(",$offered"))
        http.answer(200, """{"outcome":"passed"}""")

        assertEquals("c", voiceKeys().current().cartesiaToken)
        assertFalse(proof.isCompleted)
        assertEquals(0, currentTime)
        assertEquals(listOf(askedForKeys), urls())

        proof.complete(token)
        runCurrent()
        assertEquals("""{"platform":"android","challenge":"the-challenge","integrity_token":"the-token"}""", http.sent.last().json)
    }

    @Test
    fun aCallThatStartsWhileHomesCheckStillRunsWaitsForThatOne() = runTest {
        val proof = CompletableDeferred<AppProof>()
        prover.waitsFor(proof)
        val voiceKeys = voiceKeys()
        http.answer(200, """{"bedrock":{"region":"us-east-2"},$offered}""")
        http.answer(403, refusal)
        http.answer(200, """{"outcome":"passed"}""")
        http.answer(201, keysWith())

        assertEquals("us-east-2", voiceKeys.modelHosts().bedrockRegion)
        val call = async { voiceKeys.current() }
        runCurrent()
        proof.complete(token)

        assertEquals("c", call.await().cartesiaToken)
        assertEquals(listOf("the-nonce"), prover.nonces)
        assertEquals(listOf(askedForKeys, askedForKeys, sentProof, askedForKeys), urls())
    }

    @Test
    fun keysWithNoOfferOrAnUnreadableOneStartNoCheck() = runTest {
        val unreadable = listOf("null", "7", "\"yes\"", "[]", "{}", """{"challenge":"c"}""", """{"challenge":"c","nonce":""}""", """{"challenge":{},"nonce":"n"}""")
        for (extra in unreadable.map { ""","app_check":$it""" } + "") {
            http.answer(201, keysWith(extra))

            assertEquals(VoiceKeys("c", BedrockGrant("b", "us-east-2"), anthropicToken = null), voiceKeys().current(), extra)
            runCurrent()
        }
        assertEquals(emptyList(), prover.nonces)
    }

    @Test
    fun aRefusedAppProvesItselfAndAsksOnceMore() = runTest {
        prover.answers(token)
        http.answer(403, refusal)
        http.answer(200, """{"outcome":"passed"}""")
        http.answer(201, keysWith())

        assertEquals("c", voiceKeys().current().cartesiaToken)
        assertEquals(listOf(askedForKeys, sentProof, askedForKeys), urls())
    }

    @Test
    fun anAppThatStaysRefusedStopsTheCallAfterTheSecondAsk() = runTest {
        prover.answers(token)
        http.answer(403, refusal)
        http.answer(200, """{"outcome":"failed"}""")
        http.answer(403, refusal)

        val refused = assertFailsWith<AccountRefused> { voiceKeys().current() }

        assertEquals(AccountStop.AppUnconfirmed, refused.stop)
        assertFalse("the-challenge" in refused.message.orEmpty())
        assertEquals(listOf(askedForKeys, sentProof, askedForKeys), urls())
    }

    @Test
    fun aRefusedPhoneWithNoProofStillAsksOnceMoreAndThenStops() = runTest {
        prover.answers(AppProof.Missing("play_store_not_found", tryAgain = false))
        http.answer(403, refusal)
        http.answer(200, """{"outcome":"undecided"}""")
        http.answer(403, refusal)

        assertEquals(AccountStop.AppUnconfirmed, assertFailsWith<AccountRefused> { voiceKeys().current() }.stop)
        assertEquals(listOf(askedForKeys, sentProof, askedForKeys), urls())
    }

    @Test
    fun aCheckThatDidNotGetThroughCostsOneTryAndTheNextOneCanStillPass() = runTest {
        prover.answers(token)
        prover.answers(token)
        val voiceKeys = voiceKeys()
        http.answer(403, refusal)
        http.answer(200, """{"outcome":"undecided"}""")
        http.answer(403, refusal)

        assertFailsWith<BackendRefused> { voiceKeys.current() }

        http.answer(403, refusal)
        http.answer(200, """{"outcome":"passed"}""")
        http.answer(201, keysWith())
        assertEquals("c", voiceKeys.current().cartesiaToken)
    }

    @Test
    fun aProofWhoseAnswerWasLostStillCountsWhenTheBackendKeptIt() = runTest {
        prover.answers(token)
        http.answer(403, refusal)
        http.answer(502, "bad gateway")
        http.answer(201, keysWith())

        assertEquals("c", voiceKeys().current().cartesiaToken)
    }

    @Test
    fun aRefusalWithNoReadableOfferStopsTheCall() = runTest {
        http.answer(403, """{"error":"this app is not confirmed","why":"app_check"}""")

        assertEquals(AccountStop.AppUnconfirmed, assertFailsWith<AccountRefused> { voiceKeys().current() }.stop)
        assertEquals(emptyList(), prover.nonces)
    }

    @Test
    fun aLimitReachedOnTheSecondAskIsStillThatLimit() = runTest {
        prover.answers(token)
        http.answer(403, refusal)
        http.answer(200, """{"outcome":"passed"}""")
        http.answer(429, """{"why":"daily_limit"}""")

        assertFailsWith<DailyLimitReached> { voiceKeys().current() }
    }

    @Test
    fun anyOther403IsAFailureOfTheBackendAsBefore() = runTest {
        for (body in listOf("""{"error":"no keys for a test device","why":"test_device"}""", "Forbidden", """{"why":{}}""")) {
            http.answer(403, body)

            assertEquals("the backend answered 403 to voice keys: $body", assertFailsWith<BackendRefused> { voiceKeys().current() }.message)
        }
        assertEquals(emptyList(), prover.nonces)
    }
}
