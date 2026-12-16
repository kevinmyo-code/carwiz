package app.otto.ui

import app.otto.cartools.BluetoothAsk
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.CardDeck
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
) {
    val heldCause: HoldCause? get() = hold?.takeIf { mode.spoken && !call.over }

    val resumesOnTap: Boolean get() = when (heldCause) {
        HoldCause.Loss, HoldCause.Refused -> true
        HoldCause.LossTransient, null -> false
    }

    val bluetoothInSettings: Boolean get() = bluetooth == BluetoothAsk.InSettings && !call.over

    val showsMuted: Boolean get() = muted && mode.spoken && !call.over

    val typing: Boolean get() = mode == AudioMode.ChatOnly || showsMuted

    val focus: Boolean get() = mode != AudioMode.ChatOnly

    val speakerTap: AudioMode get() = when {
        resumesOnTap -> mode
        mode == AudioMode.Speaker -> AudioMode.Handset
        else -> AudioMode.Speaker
    }

    val chatTap: AudioMode get() = if (mode == AudioMode.ChatOnly) voiceMode else AudioMode.ChatOnly
}
