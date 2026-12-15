package app.otto.voice

import kotlinx.coroutines.channels.Channel

internal class CallInbox {
    private val relayed = Channel<TurnEvent.Queued>(Channel.UNLIMITED)
    private val waiting = Channel<TurnEvent.Queued>(Channel.UNLIMITED) { lost -> relayed.trySend(lost) }

    fun send(event: TurnEvent.Queued): Boolean = waiting.trySend(event).isSuccess

    suspend fun relay(to: suspend (TurnEvent) -> Unit) {
        for (event in waiting) {
            relayed.trySend(event)
            to(event)
        }
    }

    fun handled(event: TurnEvent) {
        if (event is TurnEvent.Queued) relayed.tryReceive()
    }

    fun close(): List<TurnEvent.Queued> {
        waiting.close()
        return (generateSequence { relayed.tryReceive().getOrNull() } + generateSequence { waiting.tryReceive().getOrNull() }).toList()
    }
}
