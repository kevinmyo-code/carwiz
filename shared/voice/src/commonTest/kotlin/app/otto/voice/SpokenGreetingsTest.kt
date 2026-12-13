package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SpokenGreetingsTest {
    private val unrecorded = FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup)
    private val noName = Opening.UserLeads(car = null)
    private val moose = Opening.UserLeads(car = "Moose")
    private val setup = Opening.OttoAsks("Let's set up your car. What do you drive?")
    private val everyOpening = listOf(noName, moose, setup)

    private val offers = SpokenGreetings.lines.filterIsInstance<Greeting.Offer>().map { it.words }.toSet()
    private val hellos = SpokenGreetings.lines.filterIsInstance<Greeting.Hello>().map { it.words }.toSet()

    private fun greetings(opening: Opening, seed: Int = 7, count: Int = 500): List<String> {
        val picker = ClipPicker(unrecorded, Random(seed))
        return List(count) { picker.greeting(opening).words }
    }

    @Test
    fun theSameSpokenGreetingNeverComesTwiceInARow() {
        for (opening in everyOpening) {
            for (seed in 1..5) {
                assertEquals(emptyList(), greetings(opening, seed).zipWithNext().filter { (a, b) -> a == b }, "$opening seed $seed")
            }
        }
    }

    @Test
    fun withNoNamedCarOttoOffersHelpWithoutAName() {
        assertEquals(offers, greetings(noName).toSet())
    }

    @Test
    fun withANamedCarSomeGreetingsAskAfterTheCarByItsName() {
        val picked = greetings(moose).toSet()
        val naming = picked - offers
        assertTrue(offers.all { it in picked }, "picked $picked")
        assertTrue(naming.isNotEmpty(), "picked $picked")
        assertTrue(naming.all { "Moose" in it && it.endsWith("?") }, "naming $naming")
        assertTrue(offers.none { "Moose" in it })
    }

    @Test
    fun aBlankCarNameIsNeverSpoken() {
        assertEquals(offers, greetings(Opening.UserLeads(car = " ")).toSet())
    }

    @Test
    fun beforeOttosOwnQuestionTheGreetingAsksNothing() {
        val picked = greetings(setup)
        assertEquals(hellos, picked.toSet())
        assertTrue(picked.none { "?" in it }, "picked ${picked.toSet()}")
    }

    @Test
    fun aRecordedPickupStillTakesTheGreetingSlotForEveryOpening() {
        val pickups = FakeClipLibrary.recorded.getValue(ClipKind.Pickup).map(OttoLine::Recorded).toSet()
        for (opening in everyOpening) {
            val picker = ClipPicker(FakeClipLibrary(), Random(7))
            val lines = List(50) { picker.greeting(opening) }
            assertEquals(pickups, lines.toSet(), "$opening")
            assertEquals(emptyList(), lines.zipWithNext().filter { (a, b) -> a == b })
        }
    }

    @Test
    fun everyGreetingIsShortAndEndsAsASentence() {
        val spoken = everyOpening.flatMap { greetings(it).toSet() }.toSet()
        assertEquals(SpokenGreetings.lines.size, spoken.size)
        for (line in spoken) {
            assertTrue(line.first().isUpperCase(), line)
            assertTrue(line.endsWith(".") || line.endsWith("?"), line)
            assertTrue(line.split(" ").size <= MAX_WORDS, "$line has more than $MAX_WORDS words")
        }
    }

    @Test
    fun everyOfferAsksAndEveryHelloDoesNot() {
        assertTrue(offers.all { it.endsWith("?") }, "$offers")
        assertTrue(hellos.all { it.endsWith(".") && "?" !in it }, "$hellos")
    }

    private companion object {
        const val MAX_WORDS = 10
    }
}
