package app.otto.voice

import kotlinx.coroutines.flow.Flow

fun interface Microphone {
    fun windows(): Flow<AudioWindow>
}
