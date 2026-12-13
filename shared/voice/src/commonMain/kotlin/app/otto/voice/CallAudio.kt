package app.otto.voice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class CallAudio(val microphone: Microphone, val speaker: Speaker, val routing: AudioRouting, val holds: Flow<CallHold> = emptyFlow())
