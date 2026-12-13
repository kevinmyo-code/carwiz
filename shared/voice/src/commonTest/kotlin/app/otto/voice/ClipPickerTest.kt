package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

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
    fun theGreetingIsARecordedPickupWhenOneExists() {
        val picker = ClipPicker(FakeClipLibrary(), Random(7))
        val greetings = List(50) { picker.greeting() }
        assertEquals(FakeClipLibrary.recorded.getValue(ClipKind.Pickup).map(OttoLine::Recorded).toSet(), greetings.toSet())
    }

    @Test
    fun withNoRecordedPickupTheGreetingIsSpokenNeverTwiceInARowAndEveryLineIsUsed() {
        val picker = ClipPicker(FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup), Random(7))
        val greetings = List(50) { picker.greeting() }
        assertEquals(SpokenGreetings.lines.map(OttoLine::Spoken).toSet(), greetings.toSet())
        assertEquals(emptyList(), greetings.zipWithNext().filter { (a, b) -> a == b })
    }
}
