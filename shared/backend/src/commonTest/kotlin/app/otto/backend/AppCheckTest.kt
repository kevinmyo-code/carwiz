package app.otto.backend

import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTime::class)
class AppCheckTest {
    private val http = FakeHttp()
    private val logged = mutableListOf<String>()
    private val offer = AppCheckOffer("the-challenge", "the-nonce")
    private val token = AppProof.PlayIntegrity("the-token")
    private val networkError = AppProof.Missing("network_error", tryAgain = true)

    private fun TestScope.check(prover: AppProver, platform: Platform = Platform.Android) =
        AppCheck(http, "https://otto.test/", platform, prover, backgroundScope, VoiceLog { logged += it })

    @Test
    fun aPlayIntegrityTokenIsPostedWithItsChallenge() = runTest {
        val prover = FakeProver().apply { answers(token) }
        http.answer(200, """{"outcome":"passed"}""")

        check(prover).finish(offer)

        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/app_checks", sent.method to sent.url)
        assertEquals("""{"platform":"android","challenge":"the-challenge","integrity_token":"the-token"}""", sent.json)
        assertEquals(listOf("the-nonce"), prover.nonces)
        assertEquals(listOf("app_check proven outcome=passed"), logged)
    }

    @Test
    fun anAppAttestKeyIsPostedWithItsAttestation() = runTest {
        http.answer(200, """{"outcome":"failed"}""")

        check(FakeProver().apply { answers(AppProof.AppAttest("a+key/id=", "b+attest/ation==")) }, Platform.Iphone).finish(offer)

        assertEquals("""{"platform":"ios","challenge":"the-challenge","key_id":"a+key/id=","attestation":"b+attest/ation=="}""", http.sent.single().json)
        assertEquals(listOf("app_check proven outcome=failed"), logged)
    }

    @Test
    fun aPhoneThatCanNeverProveItselfSaysWhyAtOnce() = runTest {
        http.answer(200, """{"outcome":"undecided"}""")

        check(FakeProver().apply { answers(AppProof.Missing("play_store_not_found", tryAgain = false)) }).finish(offer)

        assertEquals("""{"platform":"android","challenge":"the-challenge","unproven":"play_store_not_found"}""", http.sent.single().json)
        assertEquals(0, currentTime)
        assertEquals(listOf("app_check unproven=play_store_not_found outcome=undecided"), logged)
    }

    @Test
    fun aPassingTroubleIsTriedAgainAfterFiveTenAndTwentySecondsAndThenReported() = runTest {
        val prover = FakeProver(testTimeSource).apply { repeat(4) { answers(networkError) } }
        http.answer(200, """{"outcome":"undecided"}""")

        check(prover).finish(offer)

        assertEquals(listOf(0.seconds, 5.seconds, 15.seconds, 35.seconds), prover.askedAt)
        assertEquals(List(4) { "the-nonce" }, prover.nonces)
        assertEquals("""{"platform":"android","challenge":"the-challenge","unproven":"network_error"}""", http.sent.single().json)
    }

    @Test
    fun onlyAJudgedProofOrAPhoneThatCanMakeNoneSettlesTheCheck() = runTest {
        suspend fun end(proof: AppProof, status: Int, body: String): AppCheckEnd {
            http.answer(status, body)
            return check(FakeProver().apply { repeat(4) { answers(proof) } }).finish(offer)
        }
        val undecided = """{"outcome":"undecided"}"""

        assertEquals(AppCheckEnd.Settled, end(token, 200, """{"outcome":"passed"}"""))
        assertEquals(AppCheckEnd.Settled, end(token, 200, """{"outcome":"failed"}"""))
        assertEquals(AppCheckEnd.Settled, end(AppProof.Missing("play_store_not_found", tryAgain = false), 200, undecided))
        assertEquals(AppCheckEnd.Settled, end(AppProof.Missing("play_store_not_found", tryAgain = false), 503, "down"))
        assertEquals(AppCheckEnd.Interrupted, end(networkError, 200, undecided))
        assertEquals(AppCheckEnd.Interrupted, end(token, 200, undecided))
        assertEquals(AppCheckEnd.Interrupted, end(token, 200, "<html>"))
        assertEquals(AppCheckEnd.Interrupted, end(token, 429, """{"error":"too_many_app_checks"}"""))
        assertEquals(AppCheckEnd.Interrupted, end(token, 503, "down"))
    }

    @Test
    fun aProofThatComesOnASecondTryIsTheOnlyOnePosted() = runTest {
        http.answer(200, """{"outcome":"passed"}""")

        check(FakeProver().apply { answers(networkError); answers(token) }).finish(offer)

        assertEquals("""{"platform":"android","challenge":"the-challenge","integrity_token":"the-token"}""", http.sent.single().json)
    }

    @Test
    fun startingACheckDoesNotWaitForItAndALaterCallerJoinsIt() = runTest {
        val proof = CompletableDeferred<AppProof>()
        val prover = FakeProver().apply { waitsFor(proof) }
        val check = check(prover)
        http.answer(200, """{"outcome":"passed"}""")

        check.start(offer)
        runCurrent()
        val joined = async { check.finish(AppCheckOffer("another-challenge", "another-nonce")) }
        runCurrent()
        assertFalse(joined.isCompleted)
        proof.complete(token)
        joined.await()

        assertEquals(listOf("the-nonce"), prover.nonces)
        assertEquals(1, http.sent.size)
    }

    @Test
    fun aCheckAfterOneThatEndedRunsAfresh() = runTest {
        val prover = FakeProver().apply { answers(token); answers(token) }
        val check = check(prover)
        repeat(2) { http.answer(200, """{"outcome":"passed"}""") }

        check.finish(offer)
        check.finish(AppCheckOffer("another-challenge", "another-nonce"))

        assertEquals(listOf("the-nonce", "another-nonce"), prover.nonces)
    }

    @Test
    fun aProverThatThrowsIsReportedToTheOwner() = runTest {
        for (failure in listOf(IllegalStateException("the-token leaked"), CancellationException("Google cancelled its own task"))) {
            http.answer(200, """{"outcome":"undecided"}""")

            check(FakeProver().apply { throws(failure) }).finish(offer)
        }

        assertEquals(List(2) { """{"platform":"android","challenge":"the-challenge","unproven":"prover_threw"}""" }, http.sent.map { it.json })
    }

    @Test
    fun allTheTriesTogetherTakeAMinuteAtMost() = runTest {
        http.answer(200, """{"outcome":"undecided"}""")
        val slow = AppProver {
            delay(20.seconds)
            networkError
        }

        assertEquals(AppCheckEnd.Interrupted, check(slow).finish(offer))

        assertEquals(60.seconds.inWholeMilliseconds, currentTime)
        assertEquals("""{"platform":"android","challenge":"the-challenge","unproven":"prover_timed_out"}""", http.sent.single().json)
    }

    @Test
    fun aProverThatNeverAnswersIsReportedSoTheNextCheckCanRun() = runTest {
        val prover = FakeProver().apply { waitsFor(CompletableDeferred()); answers(token) }
        val check = check(prover)
        repeat(2) { http.answer(200, """{"outcome":"undecided"}""") }

        assertEquals(AppCheckEnd.Interrupted, check.finish(offer))
        assertEquals(60.seconds.inWholeMilliseconds, currentTime)
        check.finish(offer)

        assertEquals(
            listOf(
                """{"platform":"android","challenge":"the-challenge","unproven":"prover_timed_out"}""",
                """{"platform":"android","challenge":"the-challenge","integrity_token":"the-token"}""",
            ),
            http.sent.map { it.json },
        )
    }

    @Test
    fun aPostThatFailsOrIsRefusedEndsTheCheckWithALogLine() = runTest {
        http.unreachable = true
        assertEquals(AppCheckEnd.Interrupted, check(FakeProver().apply { answers(token) }).finish(offer))
        http.unreachable = false
        for (answer in listOf(HttpAnswer(400, """{"error":"the-challenge has expired"}"""), HttpAnswer(429, "slow down"), HttpAnswer(200, "the-challenge"))) {
            http.answer(answer.status, answer.body)
            check(FakeProver().apply { answers(token) }).finish(offer)
        }

        assertTrue(logged.first().startsWith("app_check proven not_sent reason="), logged.first())
        assertEquals(
            listOf("app_check proven refused reason=http_400", "app_check proven refused reason=http_429", "app_check proven outcome=unreadable"),
            logged.drop(1),
        )
    }

    @Test
    fun aCallerThatGivesUpLeavesTheCheckRunningToItsPost() = runTest {
        val proof = CompletableDeferred<AppProof>()
        val check = check(FakeProver().apply { waitsFor(proof) })
        http.answer(200, """{"outcome":"passed"}""")
        val waiting = launch { check.finish(offer) }
        runCurrent()

        waiting.cancel()
        waiting.join()
        proof.complete(token)
        runCurrent()

        assertEquals(1, http.sent.size)
        assertEquals(listOf("app_check proven outcome=passed"), logged)
    }

    @Test
    fun nothingSecretReachesTheLog() = runTest {
        val secrets = listOf("the-challenge", "the-nonce", "the-token", "the-key", "the-attestation")
        val everything = secrets.joinToString(" ")
        for (proof in listOf(token, AppProof.AppAttest("the-key", "the-attestation"))) {
            for (answer in listOf(HttpAnswer(200, """{"outcome":"$everything"}"""), HttpAnswer(400, everything))) {
                http.answer(answer.status, answer.body)
                check(FakeProver().apply { answers(proof) }).finish(offer)
            }
        }
        http.answer(400, everything)
        check(FakeProver().apply { throws(IllegalStateException(everything)) }).finish(offer)

        assertEquals(6, logged.size)
        assertEquals(emptyList(), logged.filter { line -> secrets.any { it in line } })
    }
}
