package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.voice.AudioMode
import app.otto.voice.OttoCall
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CallViewModel(private val newCall: (AudioMode) -> OttoCall, private val log: VoiceLog) : ViewModel() {
    private val live = MutableStateFlow<OttoCall?>(null)
    private var running: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    val screen: StateFlow<CallScreenState?> = live
        .flatMapLatest { call -> call?.let { combine(it.state, it.transcript, it.mode, ::CallScreenState) } ?: flowOf(null) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun start(mode: AudioMode) {
        if (live.value != null) return
        val call = newCall(mode)
        live.value = call
        running = viewModelScope.launch {
            try {
                call.run()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.write("call dropped: $e")
            }
        }
    }

    fun type(text: String) {
        live.value?.type(text)
    }

    fun switchTo(mode: AudioMode) {
        live.value?.switchTo(mode)
    }

    fun end() {
        running?.cancel()
        running = null
    }

    fun hangUp() {
        end()
        live.value = null
    }
}
