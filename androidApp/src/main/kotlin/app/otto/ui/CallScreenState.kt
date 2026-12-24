package app.otto.ui

import app.otto.cartools.BluetoothAsk
import app.otto.voice.AccountStop
import app.otto.voice.AudioMode
import app.otto.voice.CallBreak
import app.otto.voice.CallControls
import app.otto.voice.CallFace
import app.otto.voice.CallState
import app.otto.voice.CardDeck
import app.otto.voice.ChatTap
import app.otto.voice.HoldCause
import app.otto.voice.TranscriptLine
import kotlin.time.Duration

data class CallScreenState(
    val call: CallState,
    val transcript: List<TranscriptLine>,
    val mode: AudioMode,
    val length: () -> Duration,
    val photoTrouble: PhotoTrouble? = null,
    val hold: HoldCause? = null,
    val muted: Boolean = false,
    val voiceMode: AudioMode = AudioMode.Speaker,
    val bluetooth: BluetoothAsk = BluetoothAsk.Nothing,
    val deck: CardDeck = CardDeck.Empty,
    val chatOpen: Boolean = false,
    val stop: AccountStop? = null,
    val broken: CallBreak? = null,
) {
    private val controls: CallControls get() = CallControls(call, mode, hold, muted, voiceMode, chatOpen)

    val heldCause: HoldCause? get() = controls.heldCause

    val resumesOnTap: Boolean get() = controls.resumesOnTap

    val bluetoothInSettings: Boolean get() = bluetooth == BluetoothAsk.InSettings && !call.over

    val showsMuted: Boolean get() = controls.showsMuted

    val chatShown: Boolean get() = controls.chatShown

    val typing: Boolean get() = controls.typing

    val focus: Boolean get() = controls.focus

    val face: CallFace get() = controls.face

    val speakerTap: AudioMode get() = controls.speakerTap

    val chatTap: ChatTap get() = controls.chatTap
}
