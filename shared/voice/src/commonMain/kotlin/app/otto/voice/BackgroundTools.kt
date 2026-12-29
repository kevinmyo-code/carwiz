package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal class BackgroundTools(private val log: VoiceLog) {
    private var call: CoroutineScope? = null
    private var back: () -> Unit = {}
    private val running = mutableMapOf<ModelEvent.ToolCall, Running>()
    private val owed = MutableStateFlow(Owed())

    val hasBack: Boolean get() = owed.value.back.isNotEmpty()
    val lookingUp: Boolean get() = owed.value.handedOff.isNotEmpty()

    fun runIn(call: CoroutineScope, back: () -> Unit) {
        this.call = CoroutineScope(call.coroutineContext + SupervisorJob(call.coroutineContext[Job]))
        this.back = back
    }

    fun answering(turn: CoroutineScope, call: ModelEvent.ToolCall, asked: String?, car: String?, start: (CoroutineScope) -> ToolAnswers.Answering): ToolAnswers.Answering {
        val scope = this.call?.takeIf { call.wait == ToolWait.Background } ?: return start(turn)
        running.entries.removeAll { it.value.answering.outcome.isCompleted }
        val job = running.getOrPut(call) { Running(call.name, start(scope), asked, car) }
        return ToolAnswers.Answering(turn.async { waitOrHandOff(scope, job) }, job.answering.consult)
    }

    fun scopeOr(turn: CoroutineScope): CoroutineScope = call ?: turn

    fun leave(tool: String, asked: String?, car: String?, outcome: Deferred<ToolOutcome>) {
        call?.let { handOff(it, Running(tool, ToolAnswers.Answering(outcome), asked, car)) }
    }

    fun keeps(consult: ToolAnswers.RunningConsult): Boolean = running.values.any { it.handedOff && it.answering.consult === consult }

    fun cutOff() {
        val cut = running.filterValues { !it.handedOff }
        cut.values.forEach { it.answering.outcome.cancel() }
        running.keys.removeAll(cut.keys)
    }

    fun tell(turn: ModelMessage.FromUser, car: String?): ModelMessage.AppRan? {
        val unprompted = turn == ModelMessage.AppNoticed.ToolsBack
        if (turn is ModelMessage.AppNoticed && !unprompted) return null
        val back = owed.getAndUpdate { it.copy(back = emptyMap()) }.back.values.toList().ifEmpty { return null }
        return if (unprompted) ToolsBackNotice.unprompted(back, car) else ToolsBackNotice.beforeAnswer(back, car)
    }

    private suspend fun waitOrHandOff(scope: CoroutineScope, job: Running): ToolOutcome {
        val done = withTimeoutOrNull(BACKGROUND_AFTER) { job.answering.outcome.await() }
        if (done != null) {
            owed.update { it.copy(handedOff = it.handedOff - job, back = it.back - job) }
            return done
        }
        handOff(scope, job)
        return ToolOutcome.Told(ToolsBackNotice.STILL_RUNNING)
    }

    private fun handOff(scope: CoroutineScope, job: Running) {
        if (job.handedOff) return
        job.handedOff = true
        owed.update { it.copy(handedOff = it.handedOff + job) }
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            val came = ToolBack(job.tool, job.asked, job.car, came(job))
            val before = owed.getAndUpdate { if (job in it.handedOff) it.copy(handedOff = it.handedOff - job, back = it.back + (job to came)) else it }
            if (job in before.handedOff) back()
        }
    }

    private suspend fun came(job: Running): ToolCame = try {
        when (val outcome = job.answering.outcome.await()) {
            is ToolOutcome.Apology -> ToolCame.Failed
            is Settled -> ToolCame.Answer("Tell the user: ${outcome.line}")
            else -> ToolCame.Answer(outcome.result)
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failed: Exception) {
        log.write("background tool failed tool=${job.tool} error=${failed::class.simpleName}")
        ToolCame.Failed
    }

    private class Running(val tool: String, val answering: ToolAnswers.Answering, val asked: String?, val car: String?) {
        var handedOff = false
    }

    private data class Owed(val handedOff: Set<Running> = emptySet(), val back: Map<Running, ToolBack> = emptyMap())

    companion object {
        val BACKGROUND_AFTER = 1.seconds
    }
}
