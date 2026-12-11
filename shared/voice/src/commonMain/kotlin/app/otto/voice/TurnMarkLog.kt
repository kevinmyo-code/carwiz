package app.otto.voice

class TurnMarkLog(private val log: VoiceLog) : TurnMarks {
    override fun mark(mark: TurnMark) = log.write(
        when (mark) {
            is TurnMark.Pickup -> "pickup after_call_start_ms=${mark.afterCallStart.inWholeMilliseconds}"
            is TurnMark.EndOfTurn -> "end_of_turn reason=${mark.reason.wire} after_last_word_ms=${mark.afterLastWord.inWholeMilliseconds}"
            is TurnMark.SpeechToTextSetUpWait -> "stt_set_up_wait ms=${mark.took.inWholeMilliseconds}"
            is TurnMark.ModelFirstToken -> "model_first_token round=${mark.round} ms=${mark.afterRequest.inWholeMilliseconds}"
            is TurnMark.ToolTime -> "tool name=${mark.tool} ms=${mark.took.inWholeMilliseconds}"
            is TurnMark.FirstAudio -> "first_audio after_last_word_ms=${mark.afterLastWord.inWholeMilliseconds}"
            is TurnMark.BargeInStop -> "barge_in_stop ms=${mark.took.inWholeMilliseconds}"
            is TurnMark.TimedOut -> "timed_out wait=${mark.wait.wire} ms=${mark.after.inWholeMilliseconds}"
            is TurnMark.VendorFailed -> "vendor_failed wait=${mark.wait.wire} ms=${mark.after.inWholeMilliseconds} cause=${mark.cause}"
            is TurnMark.HeardNoWords -> "heard_no_words ms=${mark.after.inWholeMilliseconds}"
        },
    )
}
