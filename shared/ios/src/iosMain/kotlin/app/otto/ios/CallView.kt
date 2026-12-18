package app.otto.ios

import app.otto.voice.AccountStop
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.Photo
import app.otto.voice.TranscriptLine

class CallView(val state: CallState, val lines: List<CallLine>, val mode: AudioMode, val muted: Boolean, val voiceMode: AudioMode, val deck: DeckView, val stop: AccountStop?)

class CallLine(val fromOtto: Boolean, val text: String, val photo: Photo?) {
    internal constructor(line: TranscriptLine) : this(
        line.who == TranscriptLine.Who.Otto,
        line.text,
        line.photo,
    )
}
