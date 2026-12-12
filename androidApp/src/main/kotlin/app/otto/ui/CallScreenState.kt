package app.otto.ui

import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.TranscriptLine
import kotlin.time.Instant

data class CallScreenState(
    val call: CallState,
    val transcript: List<TranscriptLine>,
    val mode: AudioMode,
    val photoTrouble: PhotoTrouble? = null,
    val startedAt: Instant? = null,
)
