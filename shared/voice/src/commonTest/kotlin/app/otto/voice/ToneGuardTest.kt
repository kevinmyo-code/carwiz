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
            "I'd be pulling over soon.",
            "Stop driving until it's checked.",
            "Sounds like it's overheating a little.",
            "It sounds like the engine is running hot.",
            "Keep an eye on the coolant temperature.",
            "That light is for low oil pressure.",
            "Your brakes may need a look soon.",
            "If it pulls when braking, have it checked.",
            "A flashing check engine light means a misfire.",
            "If the light starts blinking, ease off.",
            "The light blinks when it misfires.",
            "Smoke from the hood is never a good sign.",
            "If it's smoking, get out of the car.",
            "Oil on the exhaust can start a fire.",
            "That's how engine fires start.",
            "It could be a fuel leak.",
            "A fuel smell needs a look today.",
            "The smell of fuel means something's loose.",
            "It may be leaking fuel.",
            "It looks like it's leaking gas under the tank.",
        ).forEach { opening ->
            assertEquals(listOf(Tone.Advisor, Tone.Advisor), tones(Tone.Relaxed, opening, "Nothing else to worry about."), opening)
        }
    }

    @Test
    fun aNearMissKeepsTheRelaxedTone() {
        listOf(
            "Flashing a tune onto it is popular.",
            "Take a break and enjoy the drive.",
            "Grab breakfast first.",
            "It's a nonsmoking car, so the cabin smells fine.",
            "Your brake lights both work.",
            "New brake pads feel great.",
            "Glad the light went off.",
            "Oil changes are easy on this car.",
            "It had a misfire once, long ago.",
            "Your fuel cap is on tight.",
            "Gas is cheaper on Tuesdays.",
        ).forEach { opening ->
            assertEquals(listOf(Tone.Relaxed, Tone.Relaxed), tones(Tone.Relaxed, opening, "Have fun."), opening)
        }
    }

    @Test
    fun aLaterSentenceThatNamesSafetyDropsItAndTheRestToTheAdvisor() {
        assertEquals(
            listOf(Tone.Relaxed, Tone.Advisor, Tone.Advisor),
            tones(Tone.Relaxed, "Let me look.", "Oil pressure is low, pull over.", "Then we can chat."),
        )
    }

    @Test
    fun aToneOtherThanRelaxedIsNeverChanged() {
        Tone.entries.filter { it != Tone.Relaxed }.forEach { tone ->
            assertEquals(listOf(tone, tone), tones(tone, "Pull over when it's safe.", "Then check the oil pressure."), tone.name)
        }
    }
}
