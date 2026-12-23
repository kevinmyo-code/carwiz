package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class ToneGuardTest {
    private val light = setOf(Tone.Relaxed, Tone.Glad, Tone.Laughing)

    private fun tones(tone: Tone, vararg sentences: String): List<Tone> {
        val guard = ToneGuard()
        return sentences.map { guard.toneOf(it, tone) }
    }

    @Test
    fun aLightReplyThatOpensOnASafetyConditionIsSpokenAsTheAdvisor() {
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
            "Ha, it's not safe to drive like that.",
            "That isn't safe with a loose wheel.",
            "That isn’t safe with a loose wheel.",
            "Well, that's not exactly safe.",
            "It may not be safe to drive.",
            "That tire is unsafe.",
            "A leak like that gets dangerous fast.",
            "Don't drive it until it's fixed.",
            "Don’t drive it until it's fixed.",
            "Do not drive it tonight.",
            "Never drive on a flat.",
            "You shouldn't drive on that tire.",
            "You can't drive it home like this.",
            "You can’t drive it home like this.",
            "You shouldn't be driving on that.",
            "I wouldn't keep driving it.",
            "I wouldn’t keep driving it.",
            "Stop the car and shut it down.",
            "Pull off the road at the next exit.",
            "Pull to the side when you can.",
            "Get it towed to a shop.",
            "I'd have it towed.",
            "It needs a tow.",
            "You need a tow for this one.",
            "Call a tow and wait in the shade.",
            "A tow truck is the way to go.",
            "Hot coolant can scald your hand.",
            "That cap will burn you.",
            "You could burn yourself on that pipe.",
            "Carbon monoxide has no smell.",
            "Exhaust fumes can get in the cabin.",
            "The orange cables carry high voltage.",
            "Those are high-voltage cables.",
            "It can give you electric shocks.",
            "That battery could electrocute you.",
            "The airbag light is on.",
            "Set it on jack stands first.",
            "If you smell gas, don't start it.",
            "That gas smell needs a look today.",
            "That smells like a petrol leak.",
            "If you smell petrol, don't start it.",
            "It's leaking petrol under the tank.",
            "An engine bay that reeks of gas needs a look today.",
            "If it reeks of burning, stop.",
            "Gas dripping under the car is no small thing.",
            "It smells like something's burning.",
            "A burning smell after a drive needs a look.",
            "The needle is in the red.",
            "The temp gauge went into the red.",
            "That's the oil light.",
            "Your steering just locked up.",
            "The wheel is about to come off.",
            "That wheel could come off.",
            "The wheel came off on the highway.",
            "Those lug nuts are loose.",
        ).forEach { opening ->
            light.forEach { tone -> assertEquals(listOf(Tone.Advisor, Tone.Advisor), tones(tone, opening, "Nothing else to worry about."), "$tone: $opening") }
        }
    }

    @Test
    fun aNearMissKeepsTheLightTone() {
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
            "Can it tow a trailer? Sure can.",
            "New shocks smooth it right out.",
            "It's safe to drive.",
            "It burns a little oil at that age.",
            "Don't worry about it.",
            "Don’t worry about it.",
            "You can drive it home.",
            "All right, drive safe.",
            "The steering feels nice and light.",
            "Those wheels look great on it.",
            "It smells brand new.",
            "The needle sits right where it should.",
            "Fill up on gas first.",
            "Petrol is cheaper on Tuesdays.",
            "Go ahead and fire it up.",
            "A smoke test finds the leak.",
            "The wheel has to come off to see it.",
        ).forEach { opening ->
            light.forEach { tone -> assertEquals(listOf(tone, tone), tones(tone, opening, "Have fun."), "$tone: $opening") }
        }
    }

    @Test
    fun aLaterSentenceThatNamesSafetyDropsItAndTheRestToTheAdvisor() {
        light.forEach { tone ->
            assertEquals(listOf(tone, Tone.Advisor, Tone.Advisor), tones(tone, "Let me look.", "Oil pressure is low, pull over.", "Then we can chat."))
        }
    }

    @Test
    fun aToneThatIsNotLightIsNeverChanged() {
        (Tone.entries - light).forEach { tone ->
            assertEquals(listOf(tone, tone), tones(tone, "Pull over when it's safe.", "Then check the oil pressure."), tone.name)
        }
    }
}
