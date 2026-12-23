package app.otto.voice

import app.otto.model.CarId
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
        assertEquals(SpokenGreetings.followUps(moose).map { it.words }.toSet<String?>(), followUps)
        assertTrue(followUps.all { it != null && "Moose" in it && SpokenGreetings.asks(it) }, "$followUps")
    }

    @Test
    fun aBlankCarNameIsNeverSpoken() {
        assertEquals(emptyList(), SpokenGreetings.followUps(Opening.UserLeads(car = " ")))
    }

    @Test
    fun aFollowUpReplacesTheCarQuestionAndGreetsTheUserByName() {
        val asks = Opening.UserLeads("Moose", "Sam", "Did you get that thermostat sorted?")
        assertEquals(listOf("Sam, did you get that thermostat sorted?"), SpokenGreetings.followUps(asks).map { it.words })
        assertEquals(listOf("Did you get that thermostat sorted?"), SpokenGreetings.followUps(asks.copy(name = null)).map { it.words })
        assertEquals(listOf("Sam, how's Moose doing?", "Sam, what's going on with Moose?"), SpokenGreetings.followUps(asks.copy(followUp = null)).map { it.words })
        assertEquals(hellos, pickups(asks).toSet())
    }

    @Test
    fun theCarQuestionKeepsThePickupsMoodAndAQuestionThatMayBeAboutAFaultDoesNot() {
        val remembered = moose.copy(followUp = "Is it still shaking?")
        val build = Opening.TellsBuild(CarId("moose"), "I looked up your car.", codes = null, "Want me to check its recalls?")
        val tones = listOf(moose, remembered, setup, build).associateWith { opening -> greetings(opening).map { it.followUp?.tone }.toSet() }
        assertEquals(mapOf(moose to setOf(Tone.Relaxed), remembered to setOf(Tone.Advisor), setup to setOf(Tone.Advisor), build to setOf(Tone.Advisor)), tones)
        assertEquals(setOf<Tone?>(Tone.Relaxed), greetings(moose).map { (it.pickup as? OttoLine.Spoken)?.tone }.toSet())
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
        for (line in SpokenGreetings.pickups + SpokenGreetings.followUps(moose).map { it.words }) {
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
