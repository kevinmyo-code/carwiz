package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.cartools.BluetoothAccess
import app.otto.cartools.BluetoothRequest
import app.otto.voice.AudioMode
import app.otto.voice.CallAsk
import app.otto.voice.CallCar
import app.otto.voice.CurrentCall
import app.otto.voice.OttoCall
import app.otto.voice.Photo
import app.otto.voice.SetupRetry
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CallViewModel(
    private val current: CurrentCall,
    private val bluetooth: BluetoothRequest,
    private val setup: SetupRetry,
    private val log: VoiceLog,
    private val clipsReady: suspend () -> Unit = {},
) : ViewModel() {
    private var starting: Job? = null
    private val photoTrouble = MutableStateFlow<PhotoTrouble?>(null)
    private val onScreen = MutableStateFlow(current.onACall)
    private var carAsked: CallCar = CallCar.Garage
    private var askedAbout: CallAsk? = null
    var notificationsNotAsked: Boolean = false
        private set

    val shown: StateFlow<Boolean> = onScreen.asStateFlow()

    private val held = MutableStateFlow<HeldStart?>(null)

    val heldStart: StateFlow<HeldStart?> = held.asStateFlow()

    private val chatShown = MutableStateFlow(false)

    val chatOpen: StateFlow<Boolean> = chatShown.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val screen: StateFlow<CallScreenState?> = current.call
        .flatMapLatest { call ->
            call?.let { screenOf(it) } ?: flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch { current.call.collectLatest { call -> call?.hungUp?.first { it }?.let { hangUp() } } }
    }

    private fun screenOf(call: OttoCall): Flow<CallScreenState> =
        combine(call.state, call.transcript, call.mode, call.onHold, photoTrouble) { state, lines, mode, hold, trouble ->
            CallScreenState(state, lines, mode, call::length, trouble, hold)
        }.combine(combine(call.muted, call.voiceMode, bluetooth.ask, ::Triple)) { screen, (muted, voiceMode, ask) ->
            screen.copy(muted = muted, voiceMode = voiceMode, bluetooth = ask)
        }.combine(call.deck) { screen, deck -> screen.copy(deck = deck) }
            .combine(call.stop) { screen, stop -> screen.copy(stop = stop) }
            .combine(call.broken) { screen, broken -> screen.copy(broken = broken) }

    fun start(mode: AudioMode, car: CallCar = CallCar.Garage, ask: CallAsk? = null) {
        photoTrouble.value = null
        bluetooth.newCall()
        appear()
        starting?.cancel()
        starting = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            clipsReady()
            current.start(mode, car, ask)
        }
    }

    fun hold(start: HeldStart) {
        held.value = start
    }

    fun dropHeldStart() {
        held.value = null
    }

    fun askedToCall(car: CallCar, ask: CallAsk?, onlyForMic: Boolean = false) {
        notificationsNotAsked = onlyForMic
        carAsked = car
        askedAbout = ask
    }

    fun startAskedCall(mode: AudioMode) = start(mode, carAsked, askedAbout)

    fun showLiveCall() {
        if (current.onACall) appear()
    }

    fun askInLiveCall(ask: CallAsk) {
        type(ask.words)
        showLiveCall()
    }

    fun showChat(open: Boolean) {
        chatShown.value = open
    }

    private fun appear() {
        if (!onScreen.value) chatShown.value = false
        onScreen.value = true
    }

    fun hide() {
        onScreen.value = false
    }

    fun type(text: String) {
        current.call.value?.type(text)
    }

    fun bluetoothPrompted() {
        log.write("bluetooth permission prompt shown")
        bluetooth.prompted()
    }

    fun bluetoothUnanswered() {
        log.write("bluetooth permission prompt ended with no answer")
        bluetooth.unanswered()
    }

    fun bluetoothAnswered(access: BluetoothAccess) {
        log.write("bluetooth permission: $access")
        bluetooth.answered(access)
        if (access != BluetoothAccess.Allowed) return setup.refused()
        setup.allowed()
        current.call.value?.bluetoothAllowed()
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

    fun mute(on: Boolean) {
        current.call.value?.mute(on)
    }

    fun hangUp() {
        starting?.cancel()
        onScreen.value = false
        current.close()
    }
}
