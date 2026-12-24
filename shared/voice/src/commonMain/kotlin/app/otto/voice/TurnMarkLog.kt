package app.otto.voice

import app.otto.model.rounded
import kotlin.time.Duration

class TurnMarkLog private constructor(private val args: ToolArgsShown, private val log: VoiceLog) : TurnMarks {
    constructor(log: VoiceLog) : this(ToolArgsShown.Logged, log)

    override fun mark(mark: TurnMark) = log.write(
        when (mark) {
            is TurnMark.Pickup -> "pickup after_call_start_ms=${mark.afterCallStart.inWholeMilliseconds}"
            is TurnMark.GreetingHeard -> "greeting_heard after_call_start_ms=${mark.afterCallStart.inWholeMilliseconds}"
            is TurnMark.OpeningSkipped -> "opening_skipped wait=${mark.wait.wire}"
            is TurnMark.TurnEndCheckFailed -> "turn_end_check_failed cause=${mark.cause}"
            is TurnMark.TurnEndChecked -> "turn_end_check score=${score(mark.score)}${mark.over?.let { " over_score=${score(it)}" } ?: ""} took_ms=${mark.took.inWholeMilliseconds}"
            is TurnMark.TurnListenerFailed -> "turn_listener_failed cause=${mark.cause}"
            is TurnMark.TurnOver -> "turn_over score=${score(mark.score)} silence_ms=${mark.silence.inWholeMilliseconds} took_ms=${mark.took.inWholeMilliseconds}"
            is TurnMark.EndOfTurn -> "end_of_turn reason=${mark.reason.wire} after_last_word_ms=${mark.afterLastWord.inWholeMilliseconds} silence_ms=${mark.silenceHeard.inWholeMilliseconds}"
            is TurnMark.SpeechToTextSetUpWait -> "stt_set_up_wait ms=${mark.took.inWholeMilliseconds}"
            is TurnMark.SpeechToTextTail -> tail(mark.step, mark.afterTurnEnd.inWholeMilliseconds)
            is TurnMark.ModelRequest -> "model_request start ms=${mark.afterTurnEnd.inWholeMilliseconds}"
            is TurnMark.SpeculationStart -> "speculation start ms=${mark.afterTurnEnd.inWholeMilliseconds} after_last_word_ms=${mark.afterLastWord.inWholeMilliseconds} chars=${mark.chars}"
            is TurnMark.SpeculationOnPause -> "speculation start on_pause after_last_word_ms=${mark.afterLastWord.inWholeMilliseconds} chars=${mark.chars}"
            is TurnMark.SpeculationKept -> "speculation kept saved_ms=${mark.saved.inWholeMilliseconds}"
            is TurnMark.SpeculationDiscarded -> "speculation discarded reason=${mark.loss.wire}"
            is TurnMark.LiveInTurn -> "live_in_turn chars=${mark.chars} newest_age_ms=${mark.newestAge?.inWholeMilliseconds ?: "none"} state=${wire(mark.state)}"
            is TurnMark.ModelFirstToken -> "model_first_token round=${mark.round} ms=${mark.afterRequest.inWholeMilliseconds}"
            is TurnMark.ModelRoundEmpty -> "model_round_empty finish_reason=${mark.finish.wire} round=${mark.round}"
            is TurnMark.ToolRefused -> "model_tool_refused tool=${mark.tool} round=${mark.round}"
            is TurnMark.ToolTime -> "tool name=${mark.tool} ms=${mark.took.inWholeMilliseconds}"
            is TurnMark.ToolArgs -> "tool_args name=${mark.tool} args=${args.shown(mark.tool, mark.arguments)}"
            is TurnMark.ToolAnswered -> "tool_answer name=${mark.tool} chars=${mark.answer.length}"
            TurnMark.QuickCheckOffered -> "quick_check offered"
            TurnMark.BuildFactsTold -> "build_facts told"
            is TurnMark.BuildFactsNotSaved -> "build_facts not_saved cause=${mark.cause}"
            TurnMark.Introduced -> "introduction played"
            is TurnMark.IntroductionFailed -> "introduction ${mark.step.wire}_failed cause=${mark.cause}"
            TurnMark.TypedTurn -> "typed_turn"
            TurnMark.AppTurn -> "app_turn"
            is TurnMark.QuickCheckOfferNotSaved -> "quick_check offer_not_saved cause=${mark.cause}"
            is TurnMark.TtsFirstText -> "tts_first_text after_last_word_ms=${mark.afterLastWord.inWholeMilliseconds}"
            is TurnMark.SilenceCut -> "silence_cut ms=${mark.length.inWholeMilliseconds}"
            is TurnMark.FirstAudio -> "first_audio after_last_word_ms=${mark.afterLastWord.inWholeMilliseconds} behind_sound_ms=${mark.behindSound.inWholeMilliseconds}"
            is TurnMark.BargeInStop -> "barge_in_stop ms=${mark.took.inWholeMilliseconds}"
            is TurnMark.BargeInSwitched -> "barge_in ${if (mark.on) "on" else "off"} floor=${mark.floor}"
            is TurnMark.TimedOut -> "timed_out wait=${mark.wait.wire} ms=${mark.after.inWholeMilliseconds}"
            is TurnMark.VendorFailed -> "vendor_failed wait=${mark.wait.wire} ms=${mark.after.inWholeMilliseconds} cause=${mark.cause}"
            is TurnMark.HeardNoWords -> "heard_no_words ms=${mark.after.inWholeMilliseconds}"
            is TurnMark.TurnStart -> "turn_start state=${mark.state.wire} via=${mark.via.wire}" + quiet(mark.quiet) + fromEchoTail(mark.fromEchoTail)
            is TurnMark.EchoTailSpeech -> "echo_tail_speech ms=${mark.spoke.inWholeMilliseconds} at_ms=${mark.at.inWholeMilliseconds} peak=${mark.peak} floor=${mark.floor}"
            is TurnMark.TurnLetGo -> "turn_let_go why=${mark.why.wire}"
            is TurnMark.NodWaited -> "nod_waited ms=${mark.took.inWholeMilliseconds}"
            is TurnMark.TurnDropped -> "turn_dropped why=no_words wait=${mark.wait.wire} missing=${mark.missing.wire}"
            is TurnMark.FinalFromInterim -> "stt_final_from_interim chars=${mark.chars} why=${mark.why.wire}"
            is TurnMark.ReplyCut -> "reply_cut ${cut(mark.reason, mark.shownChars, mark.spokenChars)}"
            is TurnMark.FollowUpMissed -> "follow_up_missed window_ms=${mark.window.inWholeMilliseconds}"
            is TurnMark.ResumeResay -> "resume_resay chars=${mark.chars}"
            is TurnMark.ResayDropped -> "resume_resay dropped held_ms=${mark.heldFor.inWholeMilliseconds}"
            is TurnMark.GreetingCut -> "greeting_cut ${cut(mark.reason, mark.shownChars, mark.spokenChars)}"
            is TurnMark.FillerPlayed -> "filler_played after_turn_end_ms=${mark.afterTurnEnd.inWholeMilliseconds}"
            is TurnMark.FillerSkipped -> "filler_skipped reason=${mark.reason.wire}"
            is TurnMark.AckPlayed -> "ack_played kind=${mark.kind.name} after_last_word_ms=${mark.afterLastWord?.inWholeMilliseconds ?: "none"}"
            is TurnMark.ApologyPlayed -> "apology_played reason=${mark.reason.wire}"
            TurnMark.AskedStillThere -> "still_there"
            is TurnMark.ModelPrimed -> "model_prime ms=${mark.took.inWholeMilliseconds}"
            is TurnMark.ModelPrimeFailed -> "model_prime failed cause=${mark.cause}"
            is TurnMark.ModelRewarmed -> "model_rewarm quiet_ms=${mark.quiet.inWholeMilliseconds} ms=${mark.took.inWholeMilliseconds}"
            is TurnMark.ModelRewarmFailed -> "model_rewarm failed quiet_ms=${mark.quiet.inWholeMilliseconds} cause=${mark.cause}"
            is TurnMark.SaidGoodbye -> "goodbye why=${mark.goodbye.wire}${resetHour(mark.goodbye)}"
            is TurnMark.CallStopped -> "call_stopped account=${mark.stop.service} reason=${mark.stop.reason}"
            is TurnMark.ConfirmFixed -> "confirm_fixed tool=${mark.tools.distinct().joinToString("+") { it.toolName }} next=${mark.next.wire}"
            is TurnMark.ToneSet -> "tone tone=${mark.tone.word} source=${mark.source.wire}"
            is TurnMark.ToneGuarded -> "tone_guard from=${mark.from.word} to=${mark.to.word}"
            is TurnMark.UserCueRead -> "user_cue cue=${mark.cue.wire} source=${mark.source.wire}"
        },
    )

    private fun score(score: Float) = score.toDouble().rounded(2)

    private fun resetHour(goodbye: Goodbye) = (goodbye as? Goodbye.OutOfMinutes)?.let { " reset_hour=${it.resetsAt?.hour ?: "none"}" } ?: ""

    private fun quiet(quiet: Duration?) = quiet?.let { " quiet_ms=${it.inWholeMilliseconds}" } ?: ""

    private fun fromEchoTail(start: EchoTailStart?) = start?.let { " onset_ms=${it.onset.inWholeMilliseconds} peak=${it.peak} floor=${it.floor}" } ?: ""

    private fun cut(reason: CutReason, shownChars: Int, spokenChars: Int) =
        "reason=${reason.wire} shown_chars=$shownChars spoken_chars=$spokenChars"

    private fun wire(state: LiveState) = when (state) {
        LiveState.Starting -> "starting"
        LiveState.NoAdapter -> "no_adapter"
        LiveState.Guest -> "guest_car"
        is LiveState.InAnotherCar -> "in_another_car"
        is LiveState.CarSilent -> "car_silent"
        LiveState.NothingSupported -> "nothing_supported"
        is LiveState.Sampling -> "sampling"
    }

    private fun tail(step: SpeechToTextStep, ms: Long) = when (step) {
        SpeechToTextStep.EndSent -> "stt_activity_end sent ms=$ms"
        is SpeechToTextStep.Interim -> "stt_interim n=${step.n} ms=$ms"
        is SpeechToTextStep.FinalPiece -> "stt_final_piece ms=$ms chars=${step.chars}"
        is SpeechToTextStep.Final -> "stt_final ms=$ms chars=${step.chars}"
    }

    companion object {
        fun withFullArgs(log: VoiceLog) = TurnMarkLog(ToolArgsShown.Full, log)
    }
}
