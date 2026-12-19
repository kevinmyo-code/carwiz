package app.otto.voice

import kotlinx.coroutines.flow.StateFlow

interface CallCoordination {
    val state: StateFlow<CallState>

    val stop: StateFlow<AccountStop?>

    val transcript: StateFlow<List<TranscriptLine>>

    suspend fun call()

    fun type(text: String)

    fun inject(words: String)

    fun show(photo: Photo)

    fun notice(turn: ModelMessage.AppNoticed.BluetoothAllowed)

    fun alerted(raised: RaisedAlert, promised: Boolean): Boolean

    fun hold()

    fun resume()
}
