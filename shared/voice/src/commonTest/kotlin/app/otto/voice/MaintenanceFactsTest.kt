package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Instant

class MaintenanceFactsTest {
    private val nothingRemembered = Recall(facts = emptyList(), openIssues = emptyList())
    private val instructions = OttoBrief.instructions(Units.UsCustomary)
    private val oil = ServiceEntry(ServiceItem.OilChange, DoneWhen.On(Instant.parse("2026-09-01T00:00:00Z")), Miles(61_500), EntrySource.Call)
    private val tires = ServiceEntry(ServiceItem.TireRotation, DoneWhen.About(2, Instant.parse("2026-12-10T09:00:00Z")), null, EntrySource.Call)

    private fun facts(setup: CarSetup, units: Units = Units.UsCustomary) =
        OttoBrief.facts(CarSnapshot.NotScanned("Moose", setup), AdapterSeen.Before, nothingRemembered, units)

    @Test
    fun theItemsStillToAskAreListedAsTheQuickCheck() {
        val facts = facts(gtiNotSetUp.setup.copy(quickCheck = listOf(ServiceItem.TireRotation, ServiceItem.BrakePads)))
        assertTrue("- Maintenance quick check still to ask: tire rotation, brake pad replacement." in facts, facts)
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
        assertTrue("save each item left as not known" in instructions)
        assertTrue("save each answer that way" in instructions)
    }
}
