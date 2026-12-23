package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClipPickerTest {
    private fun picks(seed: Int, kind: ClipKind, count: Int = 200): List<Clip> {
        val picker = ClipPicker(FakeClipLibrary(), Random(seed))
        return List(count) { picker.next(kind) }
    }

    @Test
    fun aClipNeverPlaysTwiceInARow() {
        for (kind in ClipKind.entries) {
            val picked = picks(seed = 7, kind)
            assertEquals(emptyList(), picked.zipWithNext().filter { (a, b) -> a == b })
        }
    }

    @Test
    fun aClipWaitsUntilHalfTheOthersHavePlayedSoTheAcksDoNotSoundScripted() {
        val acks = (1..10).map { clip("ack_$it") }
        val picker = ClipPicker(FakeClipLibrary(mapOf(ClipKind.Ack to acks)), Random(7))
        val picked = List(300) { picker.next(ClipKind.Ack) }
        assertEquals(emptyList(), picked.windowed(6).filter { it.toSet().size < 6 })
        assertEquals(acks.toSet(), picked.toSet())
    }

    @Test
    fun everyRecordedVariantGetsPlayed() {
        for (kind in ClipKind.entries) {
            assertEquals(FakeClipLibrary.recorded.getValue(kind).toSet(), picks(seed = 7, kind).toSet())
        }
    }

    @Test
    fun theInjectedRandomSourceDecidesThePicks() {
        assertEquals(picks(seed = 3, ClipKind.Pickup), picks(seed = 3, ClipKind.Pickup))
        val bySeed = (1..5).map { picks(seed = it, ClipKind.Pickup, count = 20) }.toSet()
        assertEquals(5, bySeed.size)
    }

    @Test
    fun aLoneVariantPlaysEveryTime() {
        val one = clip("only")
        val picker = ClipPicker(FakeClipLibrary(mapOf(ClipKind.Pickup to listOf(one), ClipKind.Filler to listOf(one))), Random(1))
        assertEquals(listOf(one, one, one), listOf(picker.next(ClipKind.Pickup), picker.next(ClipKind.Filler), picker.next(ClipKind.Pickup)))
    }

    @Test
    fun aKindWithNoRecordingFailsLoudly() {
        val picker = ClipPicker(FakeClipLibrary(emptyMap()), Random(1))
        assertFailsWith<IllegalStateException> { picker.next(ClipKind.Filler) }
    }

    @Test
    fun aQuestionPickupNeverComesRightBeforeAFollowUpSoOttoNeverAsksTwoQuestionsInARow() {
        val hello = Clip("pickup_hello", "Otto here.")
        val offer = Clip("pickup_offer", "Otto here. How can I help?")
        val openings = listOf(Opening.UserLeads(car = null), Opening.UserLeads(car = "Moose"), Opening.OttoAsks("What do you drive?"))
        for (clips in listOf(FakeClipLibrary(mapOf(ClipKind.Pickup to listOf(hello, offer))), FakeClipLibrary(emptyMap()))) {
            val picker = ClipPicker(clips, Random(3))
            for (opening in openings) {
                for (greeting in List(100) { picker.greeting(opening) }) {
                    assertFalse(greeting.pickup.words.endsWith("?") && greeting.followUp != null, "$opening: $greeting")
                }
            }
        }
    }

    @Test
    fun aNamedCarGetsAFollowUpThatNamesItAndANamelessCallGetsNone() {
        val picker = ClipPicker(FakeClipLibrary(), Random(1))
        val followUps = List(50) { picker.greeting(Opening.UserLeads(car = "Moose")).followUp?.words }.toSet()
        assertEquals(SpokenGreetings.followUps(Opening.UserLeads(car = "Moose")).map { it.words }.toSet(), followUps)
        assertTrue(followUps.all { it != null && "Moose" in it && it.endsWith("?") }, "$followUps")
        assertEquals(setOf(null), List(20) { picker.greeting(Opening.UserLeads(car = null)).followUp }.toSet())
        assertEquals(setOf(null), List(20) { picker.greeting(Opening.UserLeads(car = " ")).followUp }.toSet())
    }

    @Test
    fun theSetupQuestionIsTheFollowUpOfTheSetupOpening() {
        val setup = Opening.OttoAsks("Let's set up your car. What do you drive?")
        assertEquals(OttoLine.Spoken(setup.question, Tone.Advisor), ClipPicker(FakeClipLibrary(), Random(1)).greeting(setup).followUp)
    }

    @Test
    fun withNoFollowUpAQuestionPickupMayPlay() {
        val offer = Clip("pickup_offer", "Otto here. How can I help?")
        val picker = ClipPicker(FakeClipLibrary(mapOf(ClipKind.Pickup to listOf(offer))), Random(1))
        assertEquals(OttoLine.Recorded(offer), picker.greeting(Opening.UserLeads(car = null)).pickup)
    }

    @Test
    fun aRecordedPickupThatAsksAQuestionIsNeverPlayedBeforeTheSetupQuestion() {
        val hello = Clip("pickup_hello", "Otto here.")
        val offer = Clip("pickup_offer", "Otto here. How can I help?")
        val picker = ClipPicker(FakeClipLibrary(mapOf(ClipKind.Pickup to listOf(hello, offer))), Random(1))
        val setup = Opening.OttoAsks("Let's set up your car. What do you drive?")
        assertEquals(setOf<OttoLine>(OttoLine.Recorded(hello)), List(50) { picker.greeting(setup).pickup }.toSet())
        assertEquals(setOf<OttoLine>(OttoLine.Recorded(hello), OttoLine.Recorded(offer)), List(50) { picker.greeting(Opening.UserLeads(car = null)).pickup }.toSet())
    }

    @Test
    fun theIntroductionIsTheRecordedIntroClipAndItsSpokenLineWhenNoneIsRecorded() {
        val intro = Clip("intro_1", SpokenGreetings.INTRODUCTION)
        val setup = Opening.OttoAsks("Let's set up your car. What do you drive?")
        val recorded = ClipPicker(FakeClipLibrary(mapOf(ClipKind.Intro to listOf(intro))), Random(1)).introduction(setup)
        assertEquals(Greeting(OttoLine.Recorded(intro), OttoLine.Spoken(setup.question, Tone.Advisor)), recorded)
        val spoken = ClipPicker(FakeClipLibrary(emptyMap()), Random(1)).introduction(Opening.UserLeads(car = null))
        assertEquals(Greeting(OttoLine.Spoken(SpokenGreetings.INTRODUCTION, Tone.Relaxed), followUp = null), spoken)
    }

    @Test
    fun withOnlyQuestionPickupsRecordedTheSetupOpensWithASpokenHello() {
        val picker = ClipPicker(FakeClipLibrary(mapOf(ClipKind.Pickup to listOf(Clip("pickup_offer", "Otto here. How can I help?")))), Random(1))
        val setup = Opening.OttoAsks("Let's set up your car. What do you drive?")
        val greeting = picker.greeting(setup).pickup
        assertTrue(greeting is OttoLine.Spoken && greeting.words in SpokenGreetings.pickups(followUpComing = true), "greeted with $greeting")
    }

    @Test
    fun outOfMinutesSaysTheApologyThenTheResetHourClip() {
        val sorry = Clip("out_of_minutes_1", "Sorry, you've used today's testing minutes.")
        val hours = ResetHour.all.map { Clip("reset_${it.hour}", it.words) }
        val picker = ClipPicker(FakeClipLibrary(mapOf(ClipKind.OutOfMinutes to listOf(sorry), ClipKind.ResetTime to hours)), Random(7))
        assertEquals(listOf(sorry.words, "They reset at 4 PM."), picker.goodbye(Goodbye.OutOfMinutes(ResetHour(16))).map { it.words })
        assertEquals(listOf(sorry.words), picker.goodbye(Goodbye.OutOfMinutes(resetsAt = null)).map { it.words })
    }

    @Test
    fun outOfMinutesWithNoRenderedHourStillApologises() {
        val sorry = Clip("out_of_minutes_1", "Sorry, you've used today's testing minutes.")
        val picker = ClipPicker(FakeClipLibrary(mapOf(ClipKind.OutOfMinutes to listOf(sorry))), Random(7))
        assertEquals(listOf(sorry.words), picker.goodbye(Goodbye.OutOfMinutes(ResetHour(16))).map { it.words })
    }

    @Test
    fun everyGoodbyeAndStillThereIsARecordedClipOfItsKind() {
        val picker = ClipPicker(FakeClipLibrary(), Random(7))
        val kinds = mapOf(
            Goodbye.DailyLimit to ClipKind.LimitReached,
            Goodbye.OutOfMonth to ClipKind.OutOfMonth,
            Goodbye.CannotTalk to ClipKind.CannotTalk,
            Goodbye.Idle to ClipKind.IdleGoodbye,
            Goodbye.LongCall to ClipKind.WrapUp,
        )
        for ((goodbye, kind) in kinds) assertTrue(picker.goodbye(goodbye).single() in FakeClipLibrary.recorded.getValue(kind).map(OttoLine::Recorded), "$goodbye")
        assertTrue(picker.stillThere() in FakeClipLibrary.recorded.getValue(ClipKind.StillThere).map(OttoLine::Recorded))
    }
}
