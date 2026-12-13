package app.otto.ui

import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.TranscriptLine
import kotlin.time.Duration

data class CallScreenState(
    val call: CallState,
    val transcript: List<TranscriptLine>,
    val mode: AudioMode,
    val length: () -> Duration,
    val photoTrouble: PhotoTrouble? = null,
    val onHold: Boolean = false,
)
