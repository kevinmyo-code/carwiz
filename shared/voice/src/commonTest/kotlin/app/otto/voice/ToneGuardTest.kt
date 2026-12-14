package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class ToneGuardTest {
    private fun tones(tone: Tone, vararg sentences: String): List<Tone> {
        val guard = ToneGuard()
        return sentences.map { guard.toneOf(it, tone) }
    }

    @Test
    fun aRelaxedReplyThatOpensOnASafetyConditionIsSpokenAsTheAdvisor() {
        listOf(
            "Pull over when it's safe and let it cool.",
            "Sounds like it's overheating a little.",
            "That light is for low oil pressure.",
            "Your brakes may need a look soon.",
            "A flashing check engine light means a misfire.",
            "If the light starts flashing, stop driving.",
        ).forEach { opening ->
            assertEquals(listOf(Tone.Advisor, Tone.Advisor), tones(Tone.Relaxed, opening, "Nothing else to worry about."), opening)
        }
    }

    @Test
    fun aNearMissKeepsTheRelaxedTone() {
        listOf(
            "Flashing a tune onto it is popular.",
            "Take a break and enjoy the drive.",
            "Glad the light went off.",
            "Oil changes are easy on this car.",
        ).forEach { opening ->
            assertEquals(listOf(Tone.Relaxed, Tone.Relaxed), tones(Tone.Relaxed, opening, "Have fun."), opening)
        }
    }

    @Test
    fun onlyTheOpeningSentenceIsJudged() {
        assertEquals(listOf(Tone.Relaxed, Tone.Relaxed), tones(Tone.Relaxed, "Glad it runs well.", "Your brakes look fine too."))
    }

    @Test
    fun aToneOtherThanRelaxedIsNeverChanged() {
        Tone.entries.filter { it != Tone.Relaxed }.forEach { tone ->
            assertEquals(listOf(tone, tone), tones(tone, "Pull over when it's safe.", "Then check the oil pressure."), tone.name)
        }
    }
}
