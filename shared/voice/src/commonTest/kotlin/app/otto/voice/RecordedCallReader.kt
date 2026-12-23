package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds

internal class LogLine(val atMs: Long, val kind: String, private val values: Map<String, String>) {
    operator fun get(key: String): String? = values[key]

    fun number(key: String): Long = checkNotNull(values[key]?.toLongOrNull()) { "the line at $atMs ms has no number for $key" }

    companion object {
        fun of(text: String): LogLine {
            val tokens = text.trim().split(' ')
            val (pairs, words) = tokens.drop(1).partition { '=' in it }
            return LogLine(tokens.first().toLong(), words.joinToString(" "), pairs.associate { it.substringBefore('=') to it.substringAfter('=') })
        }
    }
}

internal class RecordedCallReader {
    val events = mutableListOf<Pair<Long, TurnEvent>>()
    val wordsSoFar = mutableListOf<Pair<Long, String>>()
    private val drafts = mutableListOf<TurnDraft>()
    private var micOffAtMs: Long? = null
    private val current: TurnDraft get() = checkNotNull(drafts.lastOrNull()) { "a turn line comes before any turn_start" }

    fun read(line: LogLine) {
        val atMs = line.atMs
        when (line.kind) {
            "barge_in_stop" -> events += atMs to TurnEvent.BargeIn
            "turn_start" -> {
                val via = TurnStartVia.entries.single { it.wire == line["via"] }
                events += atMs to TurnEvent.UserStarted(via = via, quiet = line.number("quiet_ms").milliseconds)
                drafts += TurnDraft(tag = drafts.size + 1, startedAtMs = atMs)
            }
            "speculation start on_pause" -> {
                events += atMs to TurnEvent.UserPaused
                wordsSoFar += atMs to TurnTags.said(current.tag, line.number("chars").toInt())
                current.paused = true
            }
            "speculation discarded" -> if (line["reason"] == "kept_talking") events += atMs to TurnEvent.UserKeptTalking
            "end_of_turn" -> {
                events += atMs to TurnEvent.UserFinished(TurnEndReason.entries.single { it.wire == line["reason"] })
                current.endedAtMs = atMs
                current.paused = true
            }
            "stt_final" -> {
                current.heardChars = line.number("chars").toInt()
                current.finalMs = line.number("ms")
            }
            "heard_no_words" -> current.finalMs = line.number("ms")
            "tts_first_text" -> current.firstTextAtMs = current.firstTextAtMs ?: atMs
            "anthropic_call", "bedrock_call" -> if (line["status"] == "ok") writing()?.wrote(atMs, line.number("output_tokens").toInt())
            "reply_cut" -> {
                replying(atMs).cutShownChars = line.number("shown_chars").toInt()
                if (line["reason"] == CutReason.BargeIn.wire) wordsSoFar += atMs to TurnTags.said(current.tag, 1)
            }
            "mic off" -> micOffAtMs = atMs
        }
    }

    fun turns(): List<RecordedTurn> = drafts.map(TurnDraft::turn)

    fun endsAtMs(): Long = checkNotNull(micOffAtMs) { "the recording has no mic off, so it has no end" }

    private fun writing(): TurnDraft? = drafts.lastOrNull()?.takeIf { it.paused } ?: drafts.getOrNull(drafts.size - 2)

    private fun replying(atMs: Long): TurnDraft = checkNotNull(drafts.lastOrNull { it.firstTextAtMs != null }) { "the reply cut at $atMs ms has no reply" }
}

private class TurnDraft(val tag: Int, val startedAtMs: Long) {
    var paused = false
    var endedAtMs: Long? = null
    var heardChars = 0
    var finalMs = 0L
    var firstTextAtMs: Long? = null
    var cutShownChars = 0
    private var lastWrittenAtMs: Long? = null
    private var lastWrittenTokens = 0

    fun wrote(atMs: Long, tokens: Int) {
        lastWrittenAtMs = atMs
        lastWrittenTokens = tokens
    }

    fun turn(): RecordedTurn = RecordedTurn(tag, startedAtMs, endedAtMs, heardChars, finalMs, reply())

    private fun reply(): RecordedReply? {
        val firstAtMs = firstTextAtMs ?: return null
        val askedAtMs = checkNotNull(endedAtMs) { "turn $tag has a reply but never ended" } + finalMs
        val chars = maxOf(cutShownChars, lastWrittenTokens * CHARS_PER_TOKEN)
        check(chars > 0) { "turn $tag has a reply with no length" }
        val firstAfterAskMs = (firstAtMs - askedAtMs).coerceAtLeast(0)
        return RecordedReply(firstAfterAskMs, maxOf(firstAfterAskMs, (lastWrittenAtMs ?: firstAtMs) - askedAtMs), chars)
    }

    private companion object {
        const val CHARS_PER_TOKEN = 4
    }
}
