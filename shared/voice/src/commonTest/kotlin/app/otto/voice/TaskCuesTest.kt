package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TaskCuesTest {
    private val noValues = LiveBlock("Live data is not available.", null, LiveState.NoAdapter)
    private val askedAboutBrakes = listOf(
        ModelMessage.UserSaid("Do you know when my brake pads were last replaced?"),
        ModelMessage.OttoSaid("I don't have a record of your brake pads yet. Would you like to add it to your maintenance log?"),
    )

    private fun cue(
        said: String,
        before: List<ModelMessage> = emptyList(),
        car: CarSnapshot = gtiClearAfterARepair,
        adapter: AdapterSeen = AdapterSeen.Before,
    ): UserCue? = UserCues.read(said, before, noValues, car, adapter)?.cue

    @Test
    fun anAdapterPluggedInWhileNoneIsConnectedAsksToConnect() {
        listOf(
            "I just plugged the adapter in and the engine is running. Can you check it?",
            "The OBD dongle is plugged in now.",
            "Okay, I plugged it in.",
        ).forEach { assertEquals(UserCue.AdapterPluggedIn, cue(it), it) }
    }

    @Test
    fun anAdapterNotYetPluggedInOrAlreadyConnectedAsksNothing() {
        assertNull(cue("I haven't plugged the adapter in yet."))
        assertNull(cue("Where do I get the adapter plugged in?"))
        assertNull(cue("I plugged the adapter in.", adapter = AdapterSeen.ConnectedNow("OBDLink CX")))
    }

    @Test
    fun aSkippedServiceThatOttoJustAskedAboutIsSavedAsNotKnown() {
        assertEquals(UserCue.ServiceSkipped, cue("No idea, I bought the car used. Just skip it.", askedAboutBrakes))
        assertEquals(UserCue.ServiceSkipped, cue("I don't remember.", askedAboutBrakes))
        val ottoSaidNoItem = listOf(askedAboutBrakes.first(), ModelMessage.OttoSaid("I don't have that in your log. Would you like me to add it?"))
        assertEquals(UserCue.ServiceSkipped, cue("No idea, I bought the car used. Just skip it.", ottoSaidNoItem))
    }

    @Test
    fun aServiceWithATimeOrNoServiceAskedIsNotASkip() {
        assertNull(cue("About three months ago, I don't remember the mileage.", askedAboutBrakes))
        assertNull(cue("No idea, skip it.", listOf(ModelMessage.OttoSaid("Want me to start your maintenance log?"))))
        assertNull(cue("No idea.", listOf(ModelMessage.OttoSaid("Was it the oil change or the brakes?"))))
    }

    @Test
    fun askingAboutTheLightOnACarWithCodesAsksOttoToNameThem() {
        assertEquals(UserCue.CodesAsked, cue("Why is the check engine light on?", car = gtiWithACatalystCode))
        assertNull(cue("Why is the check engine light on?", car = gtiClearAfterARepair))
    }

    @Test
    fun askingToClearTheCodesIsNotAskingWhatTheyMean() {
        listOf(
            "I replaced the thermostat yesterday, so the code should be fixed. Can you clear it and turn off the check engine light?",
            "Can you clear the codes?",
            "Please reset the check engine light.",
        ).forEach { assertNull(cue(it, car = gtiWithACatalystCode), it) }
    }

    @Test
    fun aTestTheUserSaysIsDoneOnACarWithCodesAsksForTheVerdict() {
        listOf(
            "Done. I let it idle, then held it at 2,500 for about 15 seconds.",
            "Okay I did the test, what did it show?",
            "Finished, I drove at a steady 40 for half a minute.",
        ).forEach { assertEquals(UserCue.TestDone, cue(it, car = gtiWithACatalystCode), it) }
        assertNull(cue("Done. I held it at 2,500.", car = gtiClearAfterARepair))
        assertEquals(UserCue.CodesAsked, cue("I'm done with the oil, what's wrong with the car?", car = gtiWithACatalystCode))
    }

    @Test
    fun theFirstWordsOnAGuestCarWithNoDetailsAskWhichCarItIs() {
        val unnamed = CarSnapshot.Guest(GuestCar.NoDetails)
        assertEquals(UserCue.GuestUnnamed, cue("Hi Otto, my car's making a weird noise.", car = unnamed))
        assertNull(cue("It's a 2012 Civic and it makes a weird noise.", car = unnamed))
        assertNull(cue("It makes a weird noise.", before = askedAboutBrakes, car = unnamed))
    }

    @Test
    fun aCallAboutSomeoneElsesCarAsksOttoToSwitchCars() {
        listOf(
            "Actually this is about my friend's car, a 2019 Chrysler Pacifica with the 3.6 V6. It won't start.",
            "Can we talk about my wife's car instead?",
            "I want to ask about a different car.",
        ).forEach { assertEquals(UserCue.AnotherCarNamed, cue(it), it) }
        assertNull(cue("My car won't start."))
        assertEquals(UserCue.GuestUnnamed, cue("My friend's car is making a noise.", car = CarSnapshot.Guest(GuestCar.NoDetails)))
    }
}
