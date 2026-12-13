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
            TurnMark.EndOfTurn(TurnEndReason.Early, 320.milliseconds),
            TurnMark.SpeechToTextSetUpWait(1_200.milliseconds),
            TurnMark.ModelFirstToken(1, 350.milliseconds),
            TurnMark.ToolTime("read_codes", 12.milliseconds),
            TurnMark.FirstAudio(1_220.milliseconds),
            TurnMark.BargeInStop(15.milliseconds),
            TurnMark.TimedOut(VendorWait.WarmUp, 10_000.milliseconds),
            TurnMark.VendorFailed(VendorWait.ModelFirstToken, 240.milliseconds, "GeminiFailed: model refused: server_error_auth"),
            TurnMark.HeardNoWords(410.milliseconds),
            TurnMark.TurnEndCheckFailed("IllegalStateException: smart turn failed"),
            TurnMark.SpeechToTextTail(SpeechToTextStep.EndSent, 12.milliseconds),
            TurnMark.SpeechToTextTail(SpeechToTextStep.Interim(2), 180.milliseconds),
            TurnMark.SpeechToTextTail(SpeechToTextStep.FinalPiece(15), 430.milliseconds),
            TurnMark.SpeechToTextTail(SpeechToTextStep.Final(21), 440.milliseconds),
            TurnMark.ModelRequest(452.milliseconds),
            TurnMark.SpeculationStart(3.milliseconds, 19),
            TurnMark.SpeculationKept(440.milliseconds),
            TurnMark.SpeculationDiscarded(SpeculationLoss.Changed),
            TurnMark.SpeculationDiscarded(SpeculationLoss.Unused),
        ).forEach(log::mark)
        assertEquals(
            listOf(
                "pickup after_call_start_ms=40",
                "greeting_heard after_call_start_ms=800",
                "opening_skipped wait=tts_first_audio",
                "end_of_turn reason=early after_last_word_ms=320",
                "stt_set_up_wait ms=1200",
                "model_first_token round=1 ms=350",
                "tool name=read_codes ms=12",
                "first_audio after_last_word_ms=1220",
                "barge_in_stop ms=15",
                "timed_out wait=warm_up ms=10000",
                "vendor_failed wait=model_first_token ms=240 cause=GeminiFailed: model refused: server_error_auth",
                "heard_no_words ms=410",
                "turn_end_check_failed cause=IllegalStateException: smart turn failed",
                "stt_activity_end sent ms=12",
                "stt_interim n=2 ms=180",
                "stt_final_piece ms=430 chars=15",
                "stt_final ms=440 chars=21",
                "model_request start ms=452",
                "speculation start ms=3 chars=19",
                "speculation kept saved_ms=440",
                "speculation discarded reason=changed",
                "speculation discarded reason=unused",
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
}
