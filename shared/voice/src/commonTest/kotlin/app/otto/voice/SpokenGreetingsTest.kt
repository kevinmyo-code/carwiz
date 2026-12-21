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

    private val offers = SpokenGreetings.pickups.filter(SpokenGreetings::asks).toSet()
    private val hellos = SpokenGreetings.pickups.filterNot(SpokenGreetings::asks).toSet()

    private fun greetings(opening: Opening, seed: Int = 7, count: Int = 500): List<Greeting> {
        val picker = ClipPicker(unrecorded, Random(seed))
        return List(count) { picker.greeting(opening) }
    }

    private fun pickups(opening: Opening, seed: Int = 7) = greetings(opening, seed).map { it.pickup.words }

    @Test
    fun theSameSpokenPickupNeverComesTwiceInARow() {
        for (opening in everyOpening) {
            for (seed in 1..5) {
                assertEquals(emptyList(), pickups(opening, seed).zipWithNext().filter { (a, b) -> a == b }, "$opening seed $seed")
            }
        }
    }

    @Test
    fun withNoNamedCarAnyPickupMayPlayAndNothingFollows() {
        assertEquals(hellos + offers, pickups(noName).toSet())
        assertTrue(greetings(noName).all { it.followUp == null })
    }

    @Test
    fun withANamedCarAPlainPickupIsFollowedByAQuestionThatNamesTheCar() {
        assertEquals(hellos, pickups(moose).toSet())
        val followUps = greetings(moose).map { it.followUp?.words }.toSet()
        assertEquals(SpokenGreetings.followUps(moose).toSet<String?>(), followUps)
        assertTrue(followUps.all { it != null && "Moose" in it && SpokenGreetings.asks(it) }, "$followUps")
    }

    @Test
    fun aBlankCarNameIsNeverSpoken() {
        assertEquals(emptyList(), SpokenGreetings.followUps(Opening.UserLeads(car = " ")))
    }

    @Test
    fun aFollowUpReplacesTheCarQuestionAndGreetsTheUserByName() {
        val asks = Opening.UserLeads("Moose", "Sam", "Did you get that thermostat sorted?")
        assertEquals(listOf("Hey Sam. Did you get that thermostat sorted?"), SpokenGreetings.followUps(asks))
        assertEquals(listOf("Did you get that thermostat sorted?"), SpokenGreetings.followUps(asks.copy(name = null)))
        assertEquals(listOf("Hey Sam. How's Moose doing?", "Hey Sam. What's going on with Moose?"), SpokenGreetings.followUps(asks.copy(followUp = null)))
        assertEquals(hellos, pickups(asks).toSet())
    }

    @Test
    fun beforeOttosOwnQuestionThePickupAsksNothing() {
        assertEquals(hellos, pickups(setup).toSet())
        assertTrue(greetings(setup).all { it.followUp == OttoLine.Spoken(setup.question, Tone.Advisor) })
    }

    @Test
    fun aRecordedPickupStillTakesThePickupSlotForEveryOpening() {
        val pickups = FakeClipLibrary.recorded.getValue(ClipKind.Pickup).map(OttoLine::Recorded).toSet()
        for (opening in everyOpening) {
            val picker = ClipPicker(FakeClipLibrary(), Random(7))
            val lines = List(50) { picker.greeting(opening).pickup }
            assertEquals(pickups, lines.toSet(), "$opening")
            assertEquals(emptyList(), lines.zipWithNext().filter { (a, b) -> a == b })
        }
    }

    @Test
    fun everyPickupAndCarFollowUpIsShortAndEndsAsASentence() {
        for (line in SpokenGreetings.pickups + SpokenGreetings.followUps(moose)) {
            assertTrue(line.first().isUpperCase(), line)
            assertTrue(line.endsWith(".") || line.endsWith("?"), line)
            assertTrue(line.split(" ").size <= MAX_WORDS, "$line has more than $MAX_WORDS words")
        }
    }

    @Test
    fun halfThePickupsAskAndHalfDoNot() {
        assertEquals(3, offers.size)
        assertEquals(3, hellos.size)
        assertTrue(hellos.none { "?" in it }, "$hellos")
    }

    private companion object {
        const val MAX_WORDS = 10
    }
}
