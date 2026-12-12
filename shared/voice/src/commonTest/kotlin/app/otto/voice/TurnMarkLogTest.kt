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
            TurnMark.EndOfTurn(TurnEndReason.Early, 320.milliseconds),
            TurnMark.SpeechToTextSetUpWait(1_200.milliseconds),
            TurnMark.ModelFirstToken(1, 350.milliseconds),
            TurnMark.ToolTime("read_codes", 12.milliseconds),
            TurnMark.FirstAudio(1_220.milliseconds),
            TurnMark.BargeInStop(15.milliseconds),
            TurnMark.TimedOut(VendorWait.WarmUp, 10_000.milliseconds),
            TurnMark.VendorFailed(VendorWait.ModelFirstToken, 240.milliseconds, "GeminiFailed: model refused: server_error_auth"),
            TurnMark.HeardNoWords(410.milliseconds),
        ).forEach(log::mark)
        assertEquals(
            listOf(
                "pickup after_call_start_ms=40",
                "end_of_turn reason=early after_last_word_ms=320",
                "stt_set_up_wait ms=1200",
                "model_first_token round=1 ms=350",
                "tool name=read_codes ms=12",
                "first_audio after_last_word_ms=1220",
                "barge_in_stop ms=15",
                "timed_out wait=warm_up ms=10000",
                "vendor_failed wait=model_first_token ms=240 cause=GeminiFailed: model refused: server_error_auth",
                "heard_no_words ms=410",
            ),
            lines,
        )
    }
}
