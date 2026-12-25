package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CurrentCall(
    private val scope: CoroutineScope,
    private val newCall: (AudioMode, CallCar) -> OttoCall,
    private val log: VoiceLog,
    private val forgetLeftoverShot: () -> Unit,
    private val keep: suspend (PastCall) -> Unit,
    private val now: () -> Instant,
    private val training: () -> Boolean = { false },
    private val appVersion: String? = null,
) {
    private val live = MutableStateFlow<OttoCall?>(null)
    private var running: Job? = null

    val call: StateFlow<OttoCall?> = live.asStateFlow()

    val onACall: Boolean get() = live.value?.state?.value?.over == false

    @OptIn(ExperimentalCoroutinesApi::class)
    val calling: Flow<Boolean> = live.flatMapLatest { call -> call?.state?.map { !it.over } ?: flowOf(false) }.distinctUntilChanged()

    fun alerted(raised: RaisedAlert): AlertInCall = live.value?.takeIf { onACall }?.alerted(raised) ?: AlertInCall.NotSpoken

    fun carMoved() {
        live.value?.takeIf { onACall }?.carMoved()
    }

    fun start(mode: AudioMode, car: CallCar = CallCar.Garage, ask: CallAsk? = null) {
        if (onACall) return
        forgetLeftoverShot()
        val call = newCall(mode, car)
        val started = now().asSaved()
        val trainingAtStart = training()
        live.value = call
        log.write("call started in $mode" + if (ask == null) "" else " with an ask")
        running = scope.launch {
            try {
                call.run(ask)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.write("call dropped: $e")
            } finally {
                val copy = if (trainingAtStart && training()) TrainingCopy.Due else TrainingCopy.Withheld
                withContext(NonCancellable) { keep(PastCall.of(call, started, copy, appVersion)) }
            }
        }
    }

    fun end() {
        val job = running ?: return
        running = null
        if (job.isActive) log.write("call ended")
        job.cancel()
    }

    fun close() {
        end()
        live.value = null
    }
}

private fun Instant.asSaved(): Instant = Instant.fromEpochMilliseconds(toEpochMilliseconds())
