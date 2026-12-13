package app.otto.voice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

class CallAudio(
    val microphone: Microphone,
    val speaker: Speaker,
    val routing: AudioRouting,
    val holds: Flow<CallHold> = emptyFlow(),
    val bluetooth: StateFlow<Boolean> = MutableStateFlow(false),
    val bluetoothRefusals: Flow<Unit> = emptyFlow(),
)
