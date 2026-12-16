package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.ServiceItem
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class OttoBriefComposeTest {
    private val connected = AdapterSeen.ConnectedNow("OBDLink CX")
    private val notConnected = listOf(AdapterSeen.Never, AdapterSeen.Unknown, AdapterSeen.Before)
    private val friendsCar = CarSnapshot.Guest(GuestCar(CarDetails("Chrysler", "Pacifica", 2019, null, null), GuestReason.Friend))
    private val savedFrame = SavedFrame(
        StoredFrame.Frame("P0420", "Catalyst efficiency below threshold, bank 1", listOf(FrameValue("engine speed", "rpm", 0, Measured.Value(2150.0))), notInFrame = emptyList()),
        Instant.parse("2026-12-09T04:00:00Z"),
    )
    private val withAFrame = gtiWithACatalystCode.copy(savedFrame = savedFrame)

    private fun brief(car: CarSnapshot = gtiWithACatalystCode, adapter: AdapterSeen = AdapterSeen.Before) = OttoBrief.compose(BriefState(car, adapter, Units.UsCustomary))

    @Test
    fun theBuyingAdviceGoesOutOnlyWhenNoAdapterHasEverConnected() {
        val never = brief(adapter = AdapterSeen.Never)
        assertTrue("adapter-buying" in never.topics)
        assertTrue("If they need one, name only these" in never.text)
        listOf(AdapterSeen.Unknown, AdapterSeen.Before, connected).forEach { adapter ->
            val seen = brief(adapter = adapter)
            assertFalse("adapter-buying" in seen.topics, "$adapter")
            assertFalse("name only these" in seen.text, "$adapter")
        }
    }

    @Test
    fun theSetupStepsGoOutOnlyWhileNoAdapterIsConnected() {
        notConnected.forEach { adapter ->
            val waiting = brief(adapter = adapter)
            assertTrue("adapter-setup" in waiting.topics, "$adapter")
            assertTrue("then call connect_adapter" in waiting.text, "$adapter")
        }
        val linked = brief(adapter = connected)
        assertFalse("adapter-setup" in linked.topics)
        assertFalse("connect_adapter" in linked.text)
    }

    @Test
    fun theSavedFrameRuleGoesOutOnlyWhenTheFactsGiveAFrameAndNoAdapterIsConnected() {
        assertTrue("saved-frame" in brief(withAFrame, AdapterSeen.Before).topics)
        assertFalse("saved-frame" in brief(withAFrame, connected).topics)
        assertFalse("saved-frame" in brief(gtiWithACatalystCode, AdapterSeen.Before).topics)
        assertFalse("a saved freeze frame" in brief(gtiWithACatalystCode, AdapterSeen.Before).text)
    }

    @Test
    fun theSetupQuestionsGoOutOnlyWhileTheFactsListMissingDetails() {
        assertTrue("car-setup" in brief(CarSnapshot.NoCar).topics)
        assertTrue("start with \"Before we start\"" in brief(gtiNotSetUp).text)
        assertFalse("car-setup" in brief(gtiWithACatalystCode).topics)
        assertFalse("car-setup" in brief(friendsCar).topics)
    }

    @Test
    fun theQuickCheckGuideGoesOutOnlyWhenTheFactsListAQuickCheck() {
        val due = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(quickCheck = ServiceItem.entries))
        assertTrue("quick-check" in brief(due).topics)
        assertTrue("It takes a minute. Want to?" in brief(due).text)
        val notDue = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(quickCheck = ServiceItem.entries, quickCheckOfferDue = false))
        assertFalse("quick-check" in brief(notDue).topics)
        assertFalse("quick-check" in brief(gtiWithACatalystCode).topics)
        assertTrue("service-log" in brief(gtiWithACatalystCode).topics)
    }

    @Test
    fun theWayBackToTheUsersOwnCarGoesOutOnlyOnAnotherCar() {
        assertTrue("own-car" in brief(friendsCar).topics)
        assertTrue("call use_garage_car" in brief(friendsCar).text)
        assertFalse("own-car" in brief(gtiWithACatalystCode).topics)
        assertFalse("use_garage_car" in brief(gtiWithACatalystCode).text)
    }

    @Test
    fun theTextIsTheChosenSectionsInOrderWithEachTopicOnce() {
        val full = brief(CarSnapshot.NoCar, AdapterSeen.Never)
        assertEquals(full.topics.distinct(), full.topics)
        val linked = brief(gtiWithACatalystCode, connected)
        assertEquals(full.topics.filter { it in linked.topics }, linked.topics)
        assertTrue(full.text.startsWith("You are Otto,"))
    }
}
