package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CurrentCall(
    private val scope: CoroutineScope,
    private val newCall: (AudioMode) -> OttoCall,
    private val log: VoiceLog,
    private val forgetLeftoverShot: () -> Unit,
) {
    private val live = MutableStateFlow<OttoCall?>(null)
    private var running: Job? = null

    val call: StateFlow<OttoCall?> = live.asStateFlow()

    val onACall: Boolean get() = live.value?.state?.value?.over == false

    fun start(mode: AudioMode) {
        if (onACall) return
        forgetLeftoverShot()
        val call = newCall(mode)
        live.value = call
        log.write("call started in $mode")
        running = scope.launch {
            try {
                call.run()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.write("call dropped: $e")
            }
        }
    }

    fun end() {
        val job = running ?: return
        running = null
        if (job.isActive) log.write("call ended")
        job.cancel()
    }

    fun hangUp() {
        end()
        live.value = null
    }
}
