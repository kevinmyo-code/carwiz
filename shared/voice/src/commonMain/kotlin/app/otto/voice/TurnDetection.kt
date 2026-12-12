package app.otto.voice

import kotlinx.coroutines.flow.Flow

fun interface TurnDetection {
    fun events(windows: Flow<AudioWindow>, playing: () -> Boolean): Flow<TurnEvent>
}
