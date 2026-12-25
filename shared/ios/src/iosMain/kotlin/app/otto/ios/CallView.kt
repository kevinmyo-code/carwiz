package app.otto.ios

import app.otto.cartools.BluetoothAsk
import app.otto.voice.AccountStop
import app.otto.voice.CallBreak
import app.otto.voice.CallControls
import app.otto.voice.OttoCall
import app.otto.voice.Photo
import app.otto.voice.TranscriptLine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class CallView(val controls: CallControls, val lines: List<CallLine>, val deck: DeckView, val stop: AccountStop?, val broken: CallBreak?, val bluetoothInSettings: Boolean, val hungUp: Boolean)

class CallLine(val fromOtto: Boolean, val text: String, val photo: Photo?) {
    internal constructor(line: TranscriptLine) : this(
        line.who == TranscriptLine.Who.Otto,
        line.text,
        line.photo,
    )
}

internal fun OttoCall.views(bluetooth: Flow<BluetoothAsk>): Flow<CallView> =
    combine(state, mode, onHold, muted, voiceMode) { state, mode, hold, muted, voiceMode -> CallControls(state, mode, hold, muted, voiceMode) }
        .combine(transcript) { controls, lines -> controls to lines.map(::CallLine) }
        .combine(combine(deck, combine(stop, broken, ::Pair), combine(bluetooth, hungUp, ::Pair), ::Triple)) { (controls, lines), (deck, stopAndBreak, askAndEnd) ->
            val (ask, hungUp) = askAndEnd
            val (stop, broken) = stopAndBreak
            CallView(controls, lines, DeckView(deck), stop, broken, bluetoothInSettings = ask == BluetoothAsk.InSettings && !controls.call.over, hungUp = hungUp)
        }
