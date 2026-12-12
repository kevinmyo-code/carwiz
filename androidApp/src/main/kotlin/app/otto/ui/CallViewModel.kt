package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.voice.AudioMode
import app.otto.voice.CurrentCall
import app.otto.voice.Photo
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CallViewModel(private val current: CurrentCall, private val log: VoiceLog, private val now: () -> Instant = Clock.System::now) : ViewModel() {
    private val photoTrouble = MutableStateFlow<PhotoTrouble?>(null)
    private val onScreen = MutableStateFlow(current.onACall)

    val shown: StateFlow<Boolean> = onScreen.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val screen: StateFlow<CallScreenState?> = current.call
        .flatMapLatest { call ->
            val startedAt = now()
            call?.let { combine(it.state, it.transcript, it.mode, photoTrouble) { state, lines, mode, trouble -> CallScreenState(state, lines, mode, trouble, startedAt) } } ?: flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun start(mode: AudioMode) {
        photoTrouble.value = null
        onScreen.value = true
        current.start(mode)
    }

    fun showLiveCall() {
        if (current.onACall) onScreen.value = true
    }

    fun hide() {
        onScreen.value = false
    }

    fun type(text: String) {
        current.call.value?.type(text)
    }

    fun photoFailed(trouble: PhotoTrouble) {
        log.write("photo not chosen: $trouble")
        photoTrouble.value = trouble
    }

    fun photoChosen(read: suspend () -> Photo) {
        viewModelScope.launch {
            try {
                send(read())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.write("photo not sent: $e")
                photoTrouble.value = PhotoTrouble.Unreadable
            }
        }
    }

    private fun send(photo: Photo) {
        val call = current.call.value?.takeUnless { it.state.value.over }
        if (call == null) {
            log.write("photo not sent: the call is over")
            photoTrouble.value = PhotoTrouble.CallOver
            return
        }
        log.write("photo sent: $photo")
        photoTrouble.value = null
        call.show(photo)
    }

    fun switchTo(mode: AudioMode) {
        current.call.value?.switchTo(mode)
    }

    fun hangUp() = current.close()
}
