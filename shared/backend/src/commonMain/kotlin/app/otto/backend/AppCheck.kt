package app.otto.backend

import app.otto.voice.VoiceLog
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

class AppCheck(
    private val http: Http,
    backend: String,
    private val platform: Platform,
    private val prover: AppProver,
    private val work: CoroutineScope,
    private val log: VoiceLog,
) {
    private val url = "${backend.trimEnd('/')}/app_checks"
    private val starting = Mutex()
    private var running: Job? = null

    suspend fun start(offer: AppCheckOffer) {
        joinOrLaunch(offer)
    }

    suspend fun finish(offer: AppCheckOffer) = joinOrLaunch(offer).join()

    private suspend fun joinOrLaunch(offer: AppCheckOffer): Job = starting.withLock {
        running?.takeIf { it.isActive } ?: work.launch { check(offer) }.also { running = it }
    }

    private suspend fun check(offer: AppCheckOffer) {
        val proof = proof(offer.nonce)
        val sent = if (proof is AppProof.Missing) "unproven=${proof.why}" else "proven"
        val ended = try {
            outcome(http.send(HttpRequest(HttpMethod.Post, url, json = body(offer.challenge, proof).toString())))
        } catch (failed: Exception) {
            currentCoroutineContext().ensureActive()
            "not_sent reason=${failed::class.simpleName}"
        }
        log.write("app_check $sent $ended")
    }

    private suspend fun proof(nonce: String): AppProof {
        for (wait in TRY_AGAIN_AFTER) {
            val proof = attempt(nonce)
            if (proof !is AppProof.Missing || !proof.tryAgain) return proof
            delay(wait)
        }
        return attempt(nonce)
    }

    private suspend fun attempt(nonce: String): AppProof = try {
        withTimeoutOrNull(PROOF_TIMEOUT) { prover.prove(nonce) } ?: AppProof.Missing(PROVER_TIMED_OUT, tryAgain = false)
    } catch (thrown: Exception) {
        currentCoroutineContext().ensureActive()
        log.write("app_check prover_threw reason=${thrown::class.simpleName}")
        AppProof.Missing(PROVER_THREW, tryAgain = false)
    }

    private fun body(challenge: String, proof: AppProof): JsonObject = buildJsonObject {
        put("platform", platform.wire)
        put("challenge", challenge)
        when (proof) {
            is AppProof.PlayIntegrity -> put("integrity_token", proof.token)
            is AppProof.AppAttest -> {
                put("key_id", proof.keyId)
                put("attestation", proof.attestation)
            }
            is AppProof.Missing -> put("unproven", proof.why)
        }
    }

    private fun outcome(answer: HttpAnswer): String {
        if (answer.status != JUDGED) return "refused reason=http_${answer.status}"
        val said = try {
            ((Json.parseToJsonElement(answer.body) as? JsonObject)?.get("outcome") as? JsonPrimitive)?.contentOrNull
        } catch (unreadable: SerializationException) {
            null
        }
        return "outcome=${said?.takeIf { it in OUTCOMES } ?: "unreadable"}"
    }

    companion object {
        val TRY_AGAIN_AFTER = listOf(5.seconds, 10.seconds, 20.seconds)
        val PROOF_TIMEOUT = 60.seconds
        private const val PROVER_THREW = "prover_threw"
        private const val PROVER_TIMED_OUT = "prover_timed_out"
        private const val JUDGED = 200
        private val OUTCOMES = setOf("passed", "failed", "undecided")
    }
}
