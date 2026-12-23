package app.otto.voice

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

internal class CallInbox {
    private val relayed = Channel<TurnEvent.Queued>(Channel.UNLIMITED)
    private val waiting = Channel<TurnEvent.Queued>(Channel.UNLIMITED) { lost -> relayed.trySend(lost) }

    fun send(event: TurnEvent.Queued): Boolean = waiting.trySend(event).isSuccess

    fun merged(heard: Flow<TurnEvent>, sent: Flow<ModelMessage.FromUser>): Flow<TurnEvent> = channelFlow {
        val sending = launch { sent.collect { send(TurnEvent.Sent(it)) } }
        val holding = launch { relay(::send) }
        heard.collect { send(it) }
        sending.cancel()
        holding.cancel()
    }

    private suspend fun relay(to: suspend (TurnEvent) -> Unit) {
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
