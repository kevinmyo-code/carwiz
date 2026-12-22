package app.otto.voice

import kotlin.concurrent.Volatile
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ChannelResult
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.produce
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.selects.onTimeout
import kotlinx.coroutines.selects.select

sealed interface ReplySentence {
    val tone: Tone
    val end: Int

    class Whole(val text: String, override val tone: Tone, override val end: Int) : ReplySentence

    class Written(override val tone: Tone, start: Int) : ReplySentence {
        val pieces = Channel<String>(Channel.UNLIMITED)

        @Volatile
        override var end: Int = start
            internal set
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReplySentences(private val guard: ToneGuard, private val toneGuarded: (Tone, Tone) -> Unit, private val writeFirst: Boolean) {
    private val splitter = SentenceSplitter()
    private val text = StringBuilder()
    private val toneFrom = mutableListOf<Pair<Int, Tone>>()
    private var splitTo = 0
    private var writtenTo = 0
    private var writing: ReplySentence.Written? = null
    private var opened = false
    private var firstPieceOut = false

    fun of(scope: CoroutineScope, reply: Flow<ReplyText>): ReceiveChannel<ReplySentence> = scope.produce(capacity = Channel.UNLIMITED) {
        val deltas = reply.buffer(Channel.UNLIMITED).produceIn(this)
        while (true) {
            val next = if (writing == null) deltas.receiveCatching() else receiveOrStall(deltas)
            if (next == null) {
                writing?.let { write(it, text.length) }
                stopWriting()
                continue
            }
            if (next.isClosed) {
                next.exceptionOrNull()?.let { throw it }
                break
            }
            take(next.getOrThrow())
        }
        splitter.flush()?.let { place(it) }
        stopWriting()
    }

    private suspend fun receiveOrStall(deltas: ReceiveChannel<ReplyText>): ChannelResult<ReplyText>? = select {
        deltas.onReceiveCatching { it }
        onTimeout(WRITING_STALL) { null }
    }

    private suspend fun ProducerScope<ReplySentence>.take(delta: ReplyText) {
        if (delta.words.isNotEmpty()) toneFrom += text.length to delta.tone
        text.append(delta.words)
        startWriting()
        splitter.feed(delta.words).forEach { place(it) }
        writeWholeWords()
    }

    private suspend fun ProducerScope<ReplySentence>.startWriting() {
        if (!writeFirst || opened || text.isBlank()) return
        val start = text.indexOfFirst { !it.isWhitespace() }
        val tone = toneAt(start)
        if (tone == Tone.Relaxed) return
        opened = true
        writtenTo = start
        writing = ReplySentence.Written(tone, start).also { send(it) }
    }

    private suspend fun ProducerScope<ReplySentence>.place(sentence: String) {
        val start = text.indexOf(sentence, splitTo)
        val end = start + sentence.length
        splitTo = end
        val written = writing
        if (written != null) {
            write(written, end)
            stopWriting()
            return
        }
        val words = text.substring(maxOf(start, writtenTo).coerceAtMost(end), end).trim()
        if (words.isEmpty()) return
        val tone = toneAt(start).let { if (opened) it.afterOpening else it }
        opened = true
        send(ReplySentence.Whole(words, guarded(words, tone), end))
    }

    private fun writeWholeWords() {
        val written = writing ?: return
        val lastSpace = text.indexOfLast { it.isWhitespace() }
        if (lastSpace < writtenTo) return
        if (firstPieceOut || readsAsFirstPiece(text.substring(writtenTo, lastSpace + 1))) write(written, lastSpace + 1)
    }

    private fun write(written: ReplySentence.Written, to: Int) {
        if (to > writtenTo) {
            written.pieces.trySend(text.substring(writtenTo, to))
            firstPieceOut = true
        }
        writtenTo = maxOf(writtenTo, to)
        written.end = writtenTo
    }

    private fun stopWriting() {
        writing?.pieces?.close()
        writing = null
    }

    private fun toneAt(index: Int): Tone = toneFrom.last { it.first <= index }.second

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
