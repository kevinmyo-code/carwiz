package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ChannelResult
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.produce
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReplySentences(
    private val guard: ToneGuard,
    private val opener: () -> DoubledOpener? = { null },
    private val toneGuarded: (Tone, Tone) -> Unit,
) {
    private val splitter = SentenceSplitter()
    private val text = StringBuilder()
    private val toneFrom = mutableListOf<Pair<Int, Tone>>()
    private val heldOpeners = mutableListOf<SplitSentence>()
    private var splitTo = 0
    private var opened = false
    private var run: SpeechRun? = null
    private var stall: Job? = null

    fun of(scope: CoroutineScope, reply: Flow<ReplyText>): ReceiveChannel<SpeechRun> = scope.produce(capacity = Channel.UNLIMITED) {
        val deltas = reply.buffer(Channel.UNLIMITED).produceIn(this)
        while (true) {
            val next = receiveOrStall(deltas)
            if (next == null) {
                closeRun()
                continue
            }
            if (next.isClosed) {
                next.exceptionOrNull()?.let { throw it }
                break
            }
            take(next.getOrThrow())
        }
        splitter.flush()?.let { handOver(it) }
        heldOpeners.forEach { write(it, it.words) }
        closeRun()
    }

    private suspend fun receiveOrStall(deltas: ReceiveChannel<ReplyText>): ChannelResult<ReplyText>? = select {
        deltas.onReceiveCatching { it }
        stall?.let { it.onJoin { null } }
    }

    private suspend fun ProducerScope<SpeechRun>.take(delta: ReplyText) {
        if (delta.words.isNotEmpty()) toneFrom += text.length to delta.tone
        text.append(delta.words)
        splitter.feed(delta.words).forEach { handOver(it) }
    }

    private suspend fun ProducerScope<SpeechRun>.handOver(sentence: String) {
        val start = text.indexOf(sentence, splitTo)
        splitTo = start + sentence.length
        val split = SplitSentence(sentence, start, splitTo)
        val words = opener().takeUnless { opened }?.cutFrom(sentence) ?: sentence
        if (words.isEmpty()) {
            heldOpeners += split
            return
        }
        heldOpeners.clear()
        write(split, words)
    }

    private suspend fun ProducerScope<SpeechRun>.write(sentence: SplitSentence, words: String) {
        runIn(guarded(sentence.words, toneFor(sentence.start))).write(words, sentence.end)
        stall?.cancel()
        stall = launch { delay(WRITING_STALL) }
    }

    private suspend fun ProducerScope<SpeechRun>.runIn(tone: Tone): SpeechRun {
        run?.let { if (it.tone.afterOpening == tone) return it }
        closeRun()
        opened = true
        return SpeechRun(tone).also {
            run = it
            send(it)
        }
    }

    private fun closeRun() {
        stall?.cancel()
        stall = null
        run?.close()
        run = null
    }

    private fun toneFor(sentenceStart: Int): Tone {
        val tone = toneFrom.last { it.first <= sentenceStart }.second
        return if (opened) tone.afterOpening else tone
    }

    private fun guarded(sentence: String, tone: Tone): Tone {
        val droppedBefore = guard.dropped
        return guard.toneOf(sentence, tone).also { if (guard.dropped && !droppedBefore) toneGuarded(tone, it) }
    }

    private class SplitSentence(val words: String, val start: Int, val end: Int)

    companion object {
        val WRITING_STALL = 500.milliseconds
    }
}
