package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class MaintenanceFactsTest {
    private val nothingRemembered = Recall(facts = emptyList(), openIssues = emptyList())
    private val instructions = OttoBrief.instructions(Units.UsCustomary, CarSnapshot.NoCar)
    private val oil = ServiceEntry(ServiceItem.OilChange, DoneWhen.On(Instant.parse("2026-09-01T00:00:00Z")), Miles(61_500), EntrySource.Call)
    private val tires = ServiceEntry(ServiceItem.TireRotation, DoneWhen.About(2, Instant.parse("2026-12-10T09:00:00Z")), null, EntrySource.Call)

    private val everyItem = ServiceItem.entries

    private fun facts(setup: CarSetup, units: Units = Units.UsCustomary, adapter: AdapterSeen = AdapterSeen.Before) =
        OttoBrief.facts(CarSnapshot.NotScanned("Moose", setup), adapter, issuesNotLookedUp, nothingRemembered, units)

    @Test
    fun aCarWithNoItemAnsweredListsEveryItemAsTheQuickCheck() {
        val facts = facts(gtiNotSetUp.setup.copy(quickCheck = everyItem))
        assertTrue("- Maintenance quick check still to ask: oil change, tire rotation, brake pad replacement." in facts, facts)
    }

    @Test
    fun aQuickCheckLeftPartwayIsNeverOfferedAgain() {
        val facts = facts(gtiWithACatalystCode.setup.copy(log = listOf(oil), quickCheck = listOf(ServiceItem.TireRotation)))
        assertFalse("offer it in this call" in facts, facts)
        assertTrue(
            "- Maintenance items not in the log yet: tire rotation. The user already started the maintenance quick check, so do not offer it again." in facts,
            facts,
        )
    }

    @Test
    fun aQuickCheckLeftPartwayIsFinishedWhenTheUserAsks() {
        val facts = facts(gtiWithACatalystCode.setup.copy(log = listOf(oil), quickCheck = listOf(ServiceItem.TireRotation)))
        assertTrue(
            "If you are partway through it in this call, or the user asks to finish it, ask the next of these, one at a time." in facts,
            facts,
        )
    }

    @Test
    fun theLogIsListedNewestFirstInThePhonesUnit() {
        val facts = facts(gtiNotSetUp.setup.copy(log = listOf(tires, oil)), Units.Metric)
        assertTrue(
            "- Maintenance log, newest first: tire rotation about 2 months before 2026-12-10; oil change on 2026-09-01, at 98975 kilometres." in facts,
            facts,
        )
    }

    @Test
    fun aCarWithNoLogAndNothingToAskSaysNothingAboutMaintenance() {
        assertTrue("Maintenance" !in facts(gtiNotSetUp.setup))
    }

    @Test
    fun theInstructionsOfferTheQuickCheckAfterTheDetailsOneQuestionAtATime() {
        assertTrue("When the car facts list a maintenance quick check" in instructions)
        assertTrue("It takes a minute. Want to?" in instructions)
        assertTrue("ask about one item at a time" in instructions)
        assertTrue("save each answer that way" in instructions)
    }

    @Test
    fun theInstructionsSaveANotKnownOnlyForTheItemOttoAsked() {
        assertFalse("save each item left as not known" in instructions, instructions)
        assertTrue("save only the item you asked about as not known, then ask the next" in instructions, instructions)
        assertTrue("Never save an item you have not asked about as not known" in instructions, instructions)
        assertTrue("If the user stops partway, stop asking and save nothing more." in instructions, instructions)
    }

    @Test
    fun aCarWithNoGapsGetsTheOfferInThisCall() {
        val facts = facts(gtiWithACatalystCode.setup.copy(quickCheck = everyItem))
        assertTrue("No details are missing, so offer it in this call, in a turn with no other question." in facts, facts)
    }

    @Test
    fun aCarWithGapsGetsTheOfferOnceTheDetailsAreDone() {
        val facts = facts(gtiNotSetUp.setup.copy(quickCheck = everyItem))
        assertTrue("Offer it once you have the details you still need, in a turn with no other question." in facts, facts)
    }

    @Test
    fun whileTheAdapterOfferIsDueTheQuickCheckWaitsForAnotherTurn() {
        val setup = gtiWithACatalystCode.setup.copy(quickCheck = everyItem)
        val due = facts(setup, adapter = AdapterSeen.Never)
        assertTrue("Do not offer it in the same turn as the adapter offer." in due, due)
        val connected = facts(setup, adapter = AdapterSeen.ConnectedNow("OBDLink CX"))
        assertFalse("adapter offer" in connected, connected)
    }

    @Test
    fun theInstructionsKeepTheOfferOutOfATurnThatAlreadyAsksSomething() {
        assertTrue("If no details are missing, offer it" in instructions)
        assertTrue("never in the same turn as the adapter offer or any other question" in instructions)
        assertTrue("If your reply already asks something, wait for a later turn." in instructions)
    }
}
