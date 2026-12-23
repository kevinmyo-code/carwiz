package app.otto.voice

import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

class ModelWithStandIn(
    private val first: LanguageModel,
    private val standIn: LanguageModel,
    private val log: VoiceLog,
    private val patience: Duration = 3.seconds,
) : LanguageModel {
    @Volatile
    private var standInHoldsTheCall = false

    override suspend fun warmUp() {
        if (standInHoldsTheCall) return standIn.warmUp()
        try {
            first.warmUp()
        } catch (away: ModelAway) {
            turnToStandIn(away)
            standIn.warmUp()
            standInWorked(away)
        }
    }

    override suspend fun prime(start: PromptStart) = (if (standInHoldsTheCall) standIn else first).prime(start)

    override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
        if (standInHoldsTheCall) return@flow emitAll(standIn.stream(request))
        val away = passOnUnlessAway(first.stream(request)) ?: return@flow
        turnToStandIn(away)
        standIn.stream(request).collect { event ->
            standInWorked(away)
            emit(event)
        }
    }

    private suspend fun FlowCollector<ModelEvent>.passOnUnlessAway(reply: Flow<ModelEvent>): ModelAway? {
        var began = false
        try {
            coroutineScope {
                val beganOrLate = CompletableDeferred<Unit>()
                val deadline = launch {
                    delay(patience)
                    if (beganOrLate.complete(Unit)) throw ModelAway(SLOW, ModelAway.Until.TheCall)
                }
                reply.collect { event ->
                    if (!began) {
                        if (!beganOrLate.complete(Unit)) awaitCancellation()
                        deadline.cancel()
                        began = true
                    }
                    emit(event)
                }
                deadline.cancel()
            }
        } catch (away: ModelAway) {
            if (began) throw away
            return away
        }
        return null
    }

    private suspend fun turnToStandIn(away: ModelAway) {
        currentCoroutineContext().ensureActive()
        if (!standInHoldsTheCall) log.write("model_stand_in why=${away.why} for=${away.until.wire}")
    }

    private fun standInWorked(away: ModelAway) {
        if (away.until == ModelAway.Until.TheCall) standInHoldsTheCall = true
    }

    private companion object {
        const val SLOW = "slow"
    }
}
