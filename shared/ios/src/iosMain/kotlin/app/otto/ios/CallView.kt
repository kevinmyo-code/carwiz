package app.otto.ios

import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.Caption
import app.otto.voice.TranscriptLine
import kotlin.time.DurationUnit

class CallView(val state: CallState, val lines: List<CallLine>, val mode: AudioMode, val muted: Boolean, val voiceMode: AudioMode, val deck: DeckView)

class CallLine(val fromOtto: Boolean, val text: String, val photo: Boolean, val newestSentence: String, val holdSeconds: Double) {
    internal constructor(line: TranscriptLine) : this(
        line.who == TranscriptLine.Who.Otto,
        line.text,
        line.photo != null,
        Caption.newestSentence(line.text),
        Caption.holds(line.who).toDouble(DurationUnit.SECONDS),
    )
}
