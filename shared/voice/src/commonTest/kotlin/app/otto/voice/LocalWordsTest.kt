package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class LocalWordsTest {
    private fun brief(voice: OttoVoice) = OttoBrief.compose(BriefState(gtiWithACatalystCode, obdLinkConnected, Units.Metric, voice))

    @Test
    fun theSingaporeanVoiceIsToldToUseSingaporesCarWords() {
        val text = brief(OttoVoice.Singaporean).text
        listOf("petrol", "bonnet", "boot", "tyre", "windscreen", "workshop", "litres").forEach { assertContains(text, it) }
    }

    @Test
    fun theSingaporeanVoiceIsToldToKeepToStandardEnglish() {
        assertContains(brief(OttoVoice.Singaporean).text, "Never use Singlish")
    }

    @Test
    fun theStandardVoicesBriefGainsNothing() {
        assertFalse("Singapore" in brief(OttoVoice.Standard).text)
        assertEquals(brief(OttoVoice.Singaporean).topics - "local-words", brief(OttoVoice.Standard).topics)
    }

    @Test
    fun aSwitchDuringACallChangesTheWordsOfTheNextReply() = runTest {
        var voice = OttoVoice.Standard
        val parts = OttoCallParts(this, AudioMode.Speaker, voice = { voice })
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.inject("Where do I fill up?")
        delay(5_000)
        voice = OttoVoice.Singaporean
        parts.call.inject("Say that again?")
        delay(5_000)
        calling.cancel()
        assertEquals(listOf(false, true), parts.model.asked.map { "local-words" in it.brief.topics })
    }
}
