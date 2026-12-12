package app.otto.ui

import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.TranscriptLine

data class CallScreenState(val call: CallState, val transcript: List<TranscriptLine>, val mode: AudioMode, val photoTrouble: PhotoTrouble? = null)
