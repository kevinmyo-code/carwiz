package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds

class TurnMarkLogTest {
    @Test
    fun eachSpeedRuleMarkIsOneLogLineInMilliseconds() {
        val lines = mutableListOf<String>()
        val log = TurnMarkLog { lines += it }
        listOf(
            TurnMark.Pickup(40.milliseconds),
            TurnMark.GreetingHeard(800.milliseconds),
            TurnMark.OpeningSkipped(VendorWait.TextToSpeechFirstAudio),
            TurnMark.TurnOver(0.42f, 64.milliseconds, 3.milliseconds),
            TurnMark.TurnListenerFailed("OrtException: listener failed"),
            TurnMark.TurnEndChecked(0.973f, over = 0.08f, took = 143.milliseconds),
            TurnMark.TurnEndChecked(0.4f, over = null, took = 151.milliseconds),
            TurnMark.EndOfTurn(TurnEndReason.Early, afterLastWord = 335.milliseconds, silenceHeard = 320.milliseconds),
            TurnMark.SpeechToTextSetUpWait(1_200.milliseconds),
            TurnMark.ModelFirstToken(1, 350.milliseconds),
            TurnMark.ToolTime("read_codes", 12.milliseconds),
            TurnMark.TtsFirstText(940.milliseconds),
            TurnMark.SilenceCut(115.476.milliseconds),
            TurnMark.FirstAudio(1_220.milliseconds, behindSound = 180.milliseconds),
            TurnMark.BargeInStop(15.milliseconds),
            TurnMark.BargeInSwitched(on = false, floor = 600),
            TurnMark.BargeInSwitched(on = true, floor = 650),
            TurnMark.TimedOut(VendorWait.WarmUp, 10_000.milliseconds),
            TurnMark.VendorFailed(VendorWait.ModelFirstToken, 240.milliseconds, "BedrockFailed: model refused: server_error_auth"),
            TurnMark.HeardNoWords(410.milliseconds),
            TurnMark.TurnEndCheckFailed("IllegalStateException: smart turn failed"),
            TurnMark.SpeechToTextTail(SpeechToTextStep.EndSent, 12.milliseconds),
            TurnMark.SpeechToTextTail(SpeechToTextStep.Interim(2), 180.milliseconds),
            TurnMark.SpeechToTextTail(SpeechToTextStep.FinalPiece(15), 430.milliseconds),
            TurnMark.SpeechToTextTail(SpeechToTextStep.Final(21), 440.milliseconds),
            TurnMark.ModelRequest(452.milliseconds),
            TurnMark.SpeculationStart(3.milliseconds, 223.milliseconds, 19),
            TurnMark.SpeculationOnPause(320.milliseconds, 19),
            TurnMark.SpeculationKept(440.milliseconds),
            TurnMark.SpeculationDiscarded(SpeculationLoss.Changed),
            TurnMark.SpeculationDiscarded(SpeculationLoss.Unused),
            TurnMark.SpeculationDiscarded(SpeculationLoss.KeptTalking),
        ).forEach(log::mark)
        assertEquals(
            listOf(
                "pickup after_call_start_ms=40",
                "greeting_heard after_call_start_ms=800",
                "opening_skipped wait=tts_first_audio",
                "turn_over score=0.42 silence_ms=64 took_ms=3",
                "turn_listener_failed cause=OrtException: listener failed",
                "turn_end_check score=0.97 over_score=0.08 took_ms=143",
                "turn_end_check score=0.40 took_ms=151",
                "end_of_turn reason=early after_last_word_ms=335 silence_ms=320",
                "stt_set_up_wait ms=1200",
                "model_first_token round=1 ms=350",
                "tool name=read_codes ms=12",
                "tts_first_text after_last_word_ms=940",
                "silence_cut ms=115",
                "first_audio after_last_word_ms=1220 behind_sound_ms=180",
                "barge_in_stop ms=15",
                "barge_in off floor=600",
                "barge_in on floor=650",
                "timed_out wait=warm_up ms=10000",
                "vendor_failed wait=model_first_token ms=240 cause=BedrockFailed: model refused: server_error_auth",
                "heard_no_words ms=410",
                "turn_end_check_failed cause=IllegalStateException: smart turn failed",
                "stt_activity_end sent ms=12",
                "stt_interim n=2 ms=180",
                "stt_final_piece ms=430 chars=15",
                "stt_final ms=440 chars=21",
                "model_request start ms=452",
                "speculation start ms=3 after_last_word_ms=223 chars=19",
                "speculation start on_pause after_last_word_ms=320 chars=19",
                "speculation kept saved_ms=440",
                "speculation discarded reason=changed",
                "speculation discarded reason=unused",
                "speculation discarded reason=kept_talking",
            ),
            lines,
        )
    }

    @Test
    fun eachTurnStartCutFillerAndApologyIsOneLogLineWithNoWords() {
        val lines = mutableListOf<String>()
        val log = TurnMarkLog { lines += it }
        listOf(
            TurnMark.TurnStart(CallState.PickingUp),
            TurnMark.TurnStart(CallState.Listening),
            TurnMark.TurnStart(CallState.Thinking),
            TurnMark.TurnStart(CallState.Speaking),
            TurnMark.TurnStart(CallState.Listening, TurnStartVia.Gate, quiet = 224.milliseconds),
            TurnMark.TurnStart(CallState.Listening, TurnStartVia.Vad, quiet = 672.milliseconds, fromEchoTail = EchoTailStart(onset = 32.milliseconds, peak = 5_000, floor = 4_000)),
            TurnMark.EchoTailSpeech(320.milliseconds, at = 96.milliseconds, peak = 5_000, floor = 4_000),
            TurnMark.ReplyCut(CutReason.TurnStart, shownChars = 42, spokenChars = 0),
            TurnMark.ReplyCut(CutReason.BargeIn, shownChars = 30, spokenChars = 18),
            TurnMark.ReplyCut(CutReason.Typed, shownChars = 12, spokenChars = 12),
            TurnMark.GreetingCut(CutReason.TurnStart, shownChars = 0, spokenChars = 0),
            TurnMark.FillerPlayed(1_500.milliseconds),
            TurnMark.FillerSkipped(FillerSkip.FirstText),
            TurnMark.FillerSkipped(FillerSkip.FirstAudio),
            TurnMark.ApologyPlayed(ApologyReason.Vendor(VendorWait.TextToSpeechFirstAudio)),
            TurnMark.AskedStillThere,
            TurnMark.ModelPrimed(840.milliseconds),
            TurnMark.ModelPrimeFailed("ModelLinkRefused"),
            TurnMark.ModelRewarmed(31_000.milliseconds, 120.milliseconds),
            TurnMark.ModelRewarmFailed(45_000.milliseconds, "UnknownHostException"),
            TurnMark.SaidGoodbye(Goodbye.DailyLimit),
            TurnMark.SaidGoodbye(Goodbye.OutOfMinutes(ResetHour(16))),
            TurnMark.SaidGoodbye(Goodbye.OutOfMinutes(resetsAt = null)),
            TurnMark.SaidGoodbye(Goodbye.OutOfMonth),
            TurnMark.SaidGoodbye(Goodbye.CannotTalk),
            TurnMark.SaidGoodbye(Goodbye.Idle),
            TurnMark.SaidGoodbye(Goodbye.LongCall),
        ).forEach(log::mark)
        assertEquals(
            listOf(
                "turn_start state=opening via=vad",
                "turn_start state=listening via=vad",
                "turn_start state=thinking via=vad",
                "turn_start state=speaking via=vad",
                "turn_start state=listening via=gate quiet_ms=224",
                "turn_start state=listening via=vad quiet_ms=672 onset_ms=32 peak=5000 floor=4000",
                "echo_tail_speech ms=320 at_ms=96 peak=5000 floor=4000",
                "reply_cut reason=turn_start shown_chars=42 spoken_chars=0",
                "reply_cut reason=barge_in shown_chars=30 spoken_chars=18",
                "reply_cut reason=typed shown_chars=12 spoken_chars=12",
                "greeting_cut reason=turn_start shown_chars=0 spoken_chars=0",
                "filler_played after_turn_end_ms=1500",
                "filler_skipped reason=first_text",
                "filler_skipped reason=first_audio",
                "apology_played reason=tts_first_audio",
                "still_there",
                "model_prime ms=840",
                "model_prime failed cause=ModelLinkRefused",
                "model_rewarm quiet_ms=31000 ms=120",
                "model_rewarm failed quiet_ms=45000 cause=UnknownHostException",
                "goodbye why=daily_limit",
                "goodbye why=out_of_minutes reset_hour=16",
                "goodbye why=out_of_minutes reset_hour=none",
                "goodbye why=out_of_month",
                "goodbye why=cannot_talk",
                "goodbye why=idle",
                "goodbye why=long_call",
            ),
            lines,
        )
    }

    @Test
    fun anEmptyModelRoundIsLoggedWithWhyItFinishedAndWhichRound() {
        val lines = mutableListOf<String>()
        TurnMarkLog { lines += it }.mark(TurnMark.ModelRoundEmpty(2, ModelFinish.MaxTokens))
        assertEquals(listOf("model_round_empty finish_reason=max_tokens round=2"), lines)
    }

    @Test
    fun aLetGoTurnAndAFinalTakenFromAnInterimSayWhyTheWordsWereMissing() {
        val lines = mutableListOf<String>()
        val log = TurnMarkLog { lines += it }
        listOf(
            TurnMark.TurnLetGo(WordsMissing.NoWords),
            TurnMark.TurnLetGo(WordsMissing.TimedOut),
            TurnMark.TurnLetGo(WordsMissing.Failed),
            TurnMark.TurnLetGo(WhyLetGo.OnlyANod),
            TurnMark.NodWaited(1_480.milliseconds),
            TurnMark.FinalFromInterim(chars = 9, WordsMissing.TimedOut),
        ).forEach(log::mark)
        assertEquals(
            listOf(
                "turn_let_go why=no_words",
                "turn_let_go why=timed_out",
                "turn_let_go why=failed",
                "turn_let_go why=nod",
                "nod_waited ms=1480",
                "stt_final_from_interim chars=9 why=timed_out",
            ),
            lines,
        )
    }

    @Test
    fun aDroppedTurnSaysWhichWaitEndedItAndHowTheWordsWereMissing() {
        val lines = mutableListOf<String>()
        val log = TurnMarkLog { lines += it }
        listOf(
            TurnMark.TurnDropped(VendorWait.SpeechToTextNoInterim, WordsMissing.TimedOut),
            TurnMark.TurnDropped(VendorWait.SpeechToTextFinal, WordsMissing.NoWords),
            TurnMark.TurnDropped(VendorWait.SpeechToTextFinal, WordsMissing.Failed),
        ).forEach(log::mark)
        assertEquals(
            listOf(
                "turn_dropped why=no_words wait=stt_no_interim missing=timed_out",
                "turn_dropped why=no_words wait=stt_final missing=no_words",
                "turn_dropped why=no_words wait=stt_final missing=failed",
            ),
            lines,
        )
    }

    @Test
    fun theToneGuardMarkSaysWhichToneItDroppedToWhich() {
        val lines = mutableListOf<String>()
        TurnMarkLog { lines += it }.mark(TurnMark.ToneGuarded(Tone.Relaxed, Tone.Advisor))
        assertEquals(listOf("tone_guard from=relaxed to=advisor"), lines)
    }

    @Test
    fun theUserCueMarkSaysWhichCueAndWhereItCameFrom() {
        val lines = mutableListOf<String>()
        val log = TurnMarkLog { lines += it }
        log.mark(TurnMark.UserCueRead(UserCue.Repeat, CueSource.Words))
        log.mark(TurnMark.UserCueRead(UserCue.Frustrated, CueSource.History))
        log.mark(TurnMark.UserCueRead(UserCue.Swearing, CueSource.Words))
        log.mark(TurnMark.ToneSet(Tone.Slower, ToneSource.Rule))
        assertEquals(
            listOf("user_cue cue=repeat source=words", "user_cue cue=frustrated source=history", "user_cue cue=swearing source=words", "tone tone=slower source=rule"),
            lines,
        )
    }
}
