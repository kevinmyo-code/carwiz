package app.otto.backend

import kotlin.time.Duration
import kotlin.time.TimeSource
import kotlinx.coroutines.CompletableDeferred

class FakeProver(private val clock: TimeSource = TimeSource.Monotonic) : AppProver {
    private val started = clock.markNow()
    private val answers = ArrayDeque<suspend () -> AppProof>()
    val nonces = mutableListOf<String>()
    val askedAt = mutableListOf<Duration>()

    fun answers(proof: AppProof) = answers.addLast { proof }

    fun throws(failure: Exception) = answers.addLast { throw failure }

    fun waitsFor(proof: CompletableDeferred<AppProof>) = answers.addLast { proof.await() }

    override suspend fun prove(nonce: String): AppProof {
        nonces += nonce
        askedAt += started.elapsedNow()
        return answers.removeFirst()()
    }
}
