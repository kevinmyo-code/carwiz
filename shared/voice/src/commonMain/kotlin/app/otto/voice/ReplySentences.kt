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
internal class ReplySentences(private val guard: ToneGuard, private val toneGuarded: (Tone, Tone) -> Unit) {
    private val splitter = SentenceSplitter()
    private val text = StringBuilder()
    private val toneFrom = mutableListOf<Pair<Int, Tone>>()
    private var splitTo = 0
    private var writtenTo = 0
    private var opened = false
    private var run: SpeechRun? = null
    private var stall: Job? = null

    fun of(scope: CoroutineScope, reply: Flow<ReplyText>): ReceiveChannel<SpeechRun> = scope.produce(capacity = Channel.UNLIMITED) {
        val deltas = reply.buffer(Channel.UNLIMITED).produceIn(this)
        while (true) {
            val next = receiveOrStall(deltas)
            if (next == null) {
                writeUnfinishedSentence()
                closeRun()
                continue
            }
            if (next.isClosed) {
                next.exceptionOrNull()?.let { throw it }
                break
            }
            take(next.getOrThrow())
        }
        splitter.flush()?.let { finish(it) }
        closeRun()
    }

    private suspend fun receiveOrStall(deltas: ReceiveChannel<ReplyText>): ChannelResult<ReplyText>? = select {
        deltas.onReceiveCatching { it }
        stall?.let { it.onJoin { null } }
    }

    private suspend fun ProducerScope<SpeechRun>.take(delta: ReplyText) {
        if (delta.words.isNotEmpty()) toneFrom += text.length to delta.tone
        text.append(delta.words)
        splitter.feed(delta.words).forEach { finish(it) }
        writeWholeWords()
        if (run?.started == false) awaitStall()
    }

    private suspend fun ProducerScope<SpeechRun>.finish(sentence: String) {
        val start = text.indexOf(sentence, splitTo)
        val end = start + sentence.length
        splitTo = end
        val from = wordFrom(maxOf(start, writtenTo))
        if (from < end) {
            val words = text.substring(from, end)
            runIn(guarded(words, toneFor(start)))
            write(words, end)
        }
        run?.endSentence()
    }

    private suspend fun ProducerScope<SpeechRun>.writeWholeWords() {
        val from = unfinishedWords() ?: return
        val run = runIn(toneFor(wordFrom(splitTo)))
        val end = text.indexOfLast { it.isWhitespace() } + 1
        if (end <= from) return
        val words = text.substring(from, end)
        if (run.started || readsAsFirstPiece(words)) write(words, end)
    }

    private fun ProducerScope<SpeechRun>.writeUnfinishedSentence() {
        val from = unfinishedWords() ?: return
        write(text.substring(from), text.length)
    }

    private fun unfinishedWords(): Int? {
        val from = wordFrom(maxOf(splitTo, writtenTo))
        return from.takeIf { it < text.length && !toneFor(wordFrom(splitTo)).light }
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

    private fun ProducerScope<SpeechRun>.write(words: String, end: Int) {
        checkNotNull(run).write(words, end)
        writtenTo = end
        awaitStall()
    }

    private fun ProducerScope<SpeechRun>.awaitStall() {
        stall?.cancel()
        stall = launch { delay(WRITING_STALL) }
    }

    private fun closeRun() {
        stall?.cancel()
        stall = null
        run?.close()
        run = null
    }

    private fun wordFrom(index: Int): Int {
        var at = index
        while (at < text.length && text[at].isWhitespace()) at++
        return at
    }

    private fun toneFor(sentenceStart: Int): Tone {
        val tone = toneFrom.last { it.first <= sentenceStart }.second
        return if (opened) tone.afterOpening else tone
    }

    private fun guarded(sentence: String, tone: Tone): Tone {
        val droppedBefore = guard.dropped
        return guard.toneOf(sentence, tone).also { if (guard.dropped && !droppedBefore) toneGuarded(tone, it) }
    }

    companion object {
        val WRITING_STALL = 500.milliseconds
        const val FIRST_PIECE_WORDS = 4
        private const val PHRASE_ENDS = SentenceSplitter.SENTENCE_ENDS + SentenceSplitter.CLAUSE_MARKS
        private val WHITESPACE = Regex("\\s+")

        fun readsAsFirstPiece(words: String): Boolean {
            val trimmed = words.trim().trimEnd { it in SentenceSplitter.CLOSERS }
            if (trimmed.isEmpty()) return false
            return trimmed.last() in PHRASE_ENDS || trimmed.split(WHITESPACE).size >= FIRST_PIECE_WORDS
        }
    }
}
