package app.otto.sync

import kotlin.time.Duration
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

internal class SyncSchedule(
    private val appShown: Flow<Boolean>,
    private val edits: Flow<Unit>,
    private val editWait: Duration,
    private val pullEvery: Duration,
    private val firstRetry: Duration,
    private val longestRetry: Duration,
    private val waiting: suspend () -> Map<String, String?>?,
) {
    private val shown = MutableStateFlow<Boolean?>(null)
    private val cameUp = Channel<Unit>(Channel.CONFLATED)
    private val asked = Channel<Unit>(Channel.CONFLATED)
    private val edited = Channel<Unit>(Channel.CONFLATED)
    private var retry = firstRetry

    fun startOver() {
        retry = firstRetry
        shown.value = null
    }

    suspend fun watch(): Unit = coroutineScope {
        launch { edits.collect { edited.trySend(Unit) } }
        launch {
            appShown.collect { now ->
                if (now && shown.value == false) cameUp.trySend(Unit)
                shown.value = now
            }
        }
    }

    fun askNow() {
        asked.trySend(Unit)
    }

    fun roundStarts() {
        cameUp.tryReceive()
        asked.tryReceive()
    }

    suspend fun untilDue(after: SyncState) {
        val signals = listOf(
            whenDone { cameUp.receive() },
            whenDone { asked.receive() },
            whenDone { untilNewEdit(after) },
            whenDone { untilPull() },
        )
        if (after != SyncState.Waiting) {
            retry = firstRetry
            return merge(*signals.toTypedArray()).first()
        }
        val wait = retry
        retry = (retry * 2).coerceAtMost(longestRetry)
        merge(whenDone { untilRetry(wait) }, *signals.toTypedArray()).first()
    }

    private suspend fun untilNewEdit(after: SyncState) {
        var now = waiting().orEmpty()
        val leftByTheRound = if (after == SyncState.InStep) emptyMap() else now
        while (leftByTheRound.entries.containsAll(now.entries)) {
            edited.receive()
            now = waiting() ?: break
        }
        delay(editWait)
    }

    private suspend fun untilPull() {
        delay(pullEvery)
        shown.first { it == true }
    }

    private suspend fun untilRetry(wait: Duration) {
        delay(wait)
        if (shown.value != true && waiting()?.isEmpty() == true) awaitCancellation()
    }

    private fun whenDone(wait: suspend () -> Unit): Flow<Unit> = flow { emit(wait()) }
}
