package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.voice.AudioMode
import app.otto.voice.OttoCall
import app.otto.voice.Photo
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CallViewModel(
    private val newCall: (AudioMode) -> OttoCall,
    private val log: VoiceLog,
    private val forgetLeftoverShot: () -> Unit,
) : ViewModel() {
    private val live = MutableStateFlow<OttoCall?>(null)
    private var running: Job? = null
    private val photoTrouble = MutableStateFlow<PhotoTrouble?>(null)
    private var pick: PhotoPick = PhotoPick.None

    @OptIn(ExperimentalCoroutinesApi::class)
    val screen: StateFlow<CallScreenState?> = live
        .flatMapLatest { call -> call?.let { combine(it.state, it.transcript, it.mode, photoTrouble, ::CallScreenState) } ?: flowOf(null) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun start(mode: AudioMode) {
        if (live.value != null) return
        forgetLeftoverShot()
        val call = newCall(mode)
        photoTrouble.value = null
        forgetPick()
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

    fun choosingPhoto() {
        pick = PhotoPick.Open
    }

    fun photoNotChosen(trouble: PhotoTrouble? = null) {
        cameBack()
        if (trouble == null) return
        log.write("photo not chosen: $trouble")
        photoTrouble.value = trouble
    }

    fun photoChosen(read: suspend () -> Photo) {
        cameBack()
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
        val call = live.value?.takeUnless { it.state.value.over }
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
        live.value?.switchTo(mode)
    }

    fun leave() {
        val call = live.value
        if (pick != PhotoPick.Open || call == null) {
            end()
            return
        }
        val from = call.mode.value
        call.switchTo(AudioMode.ChatOnly)
        val limit = viewModelScope.launch {
            delay(PHOTO_PICK_LIMIT)
            log.write("call ended: the photo pick stayed open past $PHOTO_PICK_LIMIT")
            end()
        }
        pick = PhotoPick.Away(from, limit)
    }

    private fun cameBack() {
        val away = forgetPick() ?: return
        live.value?.switchTo(away.from)
    }

    private fun forgetPick(): PhotoPick.Away? {
        val away = pick as? PhotoPick.Away
        pick = PhotoPick.None
        away?.limit?.cancel()
        return away
    }

    fun end() {
        forgetPick()
        running?.cancel()
        running = null
    }

    fun hangUp() {
        end()
        live.value = null
    }

    private sealed interface PhotoPick {
        data object None : PhotoPick

        data object Open : PhotoPick

        class Away(val from: AudioMode, val limit: Job) : PhotoPick
    }

    companion object {
        val PHOTO_PICK_LIMIT = 2.minutes
    }
}
