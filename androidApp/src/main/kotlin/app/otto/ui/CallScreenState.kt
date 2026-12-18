package app.otto.ui

import app.otto.cartools.BluetoothAsk
import app.otto.voice.AccountStop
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
    val chatOpen: Boolean = false,
    val stop: AccountStop? = null,
) {
    val heldCause: HoldCause? get() = hold?.takeIf { mode.spoken && !call.over }

    val resumesOnTap: Boolean get() = when (heldCause) {
        HoldCause.Loss, HoldCause.Refused -> true
        HoldCause.LossTransient, null -> false
    }

    val bluetoothInSettings: Boolean get() = bluetooth == BluetoothAsk.InSettings && !call.over

    val showsMuted: Boolean get() = muted && mode.spoken && !call.over

    val chatShown: Boolean get() = chatOpen || mode == AudioMode.ChatOnly

    val typing: Boolean get() = chatShown || showsMuted

    val focus: Boolean get() = !chatShown

    val speakerTap: AudioMode get() = when {
        resumesOnTap -> mode
        mode == AudioMode.Speaker -> AudioMode.Handset
        else -> AudioMode.Speaker
    }

    val chatTap: ChatTap get() = if (mode == AudioMode.ChatOnly) ChatTap.Voice(voiceMode) else ChatTap.Chat(open = !chatOpen)
}

sealed interface ChatTap {
    data class Voice(val mode: AudioMode) : ChatTap

    data class Chat(val open: Boolean) : ChatTap
}
