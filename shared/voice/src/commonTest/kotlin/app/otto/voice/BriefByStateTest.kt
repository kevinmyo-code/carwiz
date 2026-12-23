package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class BriefByStateTest {
    private val friendsCar = CarSnapshot.Guest(GuestCar(CarDetails.None, GuestReason.Friend))

    private val savedFrame = SavedFrame(
        StoredFrame.Frame("P0420", "Catalyst efficiency below threshold, bank 1", emptyList(), notInFrame = emptyList()),
        Instant.parse("2026-12-09T04:00:00Z"),
    )

    private val gtiWithASavedFrame = gtiWithACatalystCode.copy(savedFrame = savedFrame)

    private val everyAdapter = listOf(AdapterSeen.Unknown, AdapterSeen.Never, AdapterSeen.Before, obdLinkConnected)

    private val everyCar = listOf(CarSnapshot.NoCar, gtiNotSetUp, gtiWithACatalystCode, gtiWithASavedFrame, friendsCar)

    private val carReadings = listOf("live-data", "freeze-frame", "watch-drive", "limits")

    private fun topics(car: CarSnapshot, adapter: AdapterSeen): List<String> = OttoBrief.compose(BriefState(car, adapter, Units.UsCustomary)).topics

    private fun text(car: CarSnapshot, adapter: AdapterSeen): String = OttoBrief.compose(BriefState(car, adapter, Units.UsCustomary)).text

    private fun everyState(): List<Pair<CarSnapshot, AdapterSeen>> = everyCar.flatMap { car -> everyAdapter.map { car to it } }

    @Test
    fun theAdapterBuyingGuideGoesOutOnlyUntilAnAdapterIsSeenAndThePicksAfter() {
        val adapterTopics = listOf("adapter-buying", "adapter-picks")
        val expected = mapOf(
            AdapterSeen.Unknown to listOf("adapter-buying"),
            AdapterSeen.Never to listOf("adapter-buying"),
            AdapterSeen.Before to listOf("adapter-picks"),
            obdLinkConnected to listOf("adapter-picks"),
        )
        assertEquals(expected, everyAdapter.associateWith { adapter -> topics(gtiWithACatalystCode, adapter).filter { it in adapterTopics } })
    }

    @Test
    fun thePicksKeepTheBuyingGuardrailsOnceAnAdapterHasBeenSeen() {
        val brief = text(gtiWithACatalystCode, AdapterSeen.Before)
        assertTrue(
            "If the user asks which adapter to buy, name only ${AdapterPicks.spoken}, say \"about\" for each price, and never read a link aloud or offer a deal." in brief,
            brief,
        )
        assertTrue("Each adapter you name shows on the user's screen as a card with its Amazon listing" in brief, brief)
        assertFalse("first ask whether they already have one" in brief, brief)
    }

    @Test
    fun theSetupGuideGoesOutUntilAnAdapterIsConnectedNow() {
        everyAdapter.forEach { adapter ->
            assertEquals(adapter !is AdapterSeen.ConnectedNow, "adapter-setup" in topics(gtiWithACatalystCode, adapter), adapter.toString())
        }
        val reconnecting = text(gtiWithACatalystCode, AdapterSeen.Before)
        assertTrue("Do the setup only while the car is parked: if the user is driving, offer to do it once they have stopped." in reconnecting, reconnecting)
        assertFalse("connect_adapter" in text(gtiWithACatalystCode, obdLinkConnected))
        assertFalse("find_obd_port" in text(gtiWithACatalystCode, obdLinkConnected))
    }

    @Test
    fun aCarWithNoScanAndNoAdapterGetsNoLiveOrFreezeFrameSections() {
        listOf(CarSnapshot.NoCar, gtiNotSetUp).forEach { car ->
            listOf(AdapterSeen.Unknown, AdapterSeen.Never, AdapterSeen.Before).forEach { adapter ->
                assertEquals(emptyList(), topics(car, adapter).filter { it in carReadings }, "$car $adapter")
            }
        }
    }

    @Test
    fun aConnectedAdapterOrAGuestCarGetsEveryLiveAndFreezeFrameSection() {
        listOf(gtiNotSetUp to obdLinkConnected, gtiWithACatalystCode to obdLinkConnected, friendsCar to AdapterSeen.Never).forEach { (car, adapter) ->
            assertEquals(carReadings, topics(car, adapter).filter { it in carReadings }, "$car $adapter")
        }
        assertTrue("offer a short road test by voice" in text(gtiWithACatalystCode, obdLinkConnected))
    }

    @Test
    fun aScannedCarWithNoAdapterGetsTheFreezeFrameAndLimitsButNoLiveSections() {
        assertEquals(listOf("freeze-frame", "limits"), topics(gtiWithACatalystCode, AdapterSeen.Before).filter { it in carReadings })
    }

    @Test
    fun theCodePlaybookRuleGoesOutInEveryState() {
        everyState().forEach { (car, adapter) ->
            assertTrue(
                "how to fix it, call code_playbook" in text(car, adapter),
                "$car $adapter",
            )
        }
    }

    @Test
    fun theDriveHistoryRuleGoesOutForTheUsersOwnCarWhileNoAdapterIsConnected() {
        val withTheRule = everyState().filter { (car, adapter) -> "drive-history" in topics(car, adapter) }
        val expected = listOf(gtiNotSetUp, gtiWithACatalystCode, gtiWithASavedFrame).flatMap { car ->
            listOf(AdapterSeen.Unknown, AdapterSeen.Never, AdapterSeen.Before).map { car to it }
        }
        assertEquals(expected, withTheRule)
        assertTrue("call read_drive_history" in text(gtiWithACatalystCode, AdapterSeen.Before))
    }

    @Test
    fun missingLiveDataIsMentionedOnlyWhenTheUserAsksForSomethingThatNeedsIt() {
        everyState().forEach { (car, adapter) ->
            assertTrue(
                "When live data is not available, work from the codes and from what the user tells you. Mention that it is missing only " +
                    "when they ask for something that needs it, and then in a few words." in text(car, adapter),
                "$car $adapter",
            )
        }
    }

    @Test
    fun theSavedFrameRuleGoesOutOnlyForAScannedCarWithASavedFrameAndNoAdapterConnected() {
        val withTheRule = everyState().filter { (car, adapter) -> "saved-frame" in topics(car, adapter) }
        val expected = listOf(AdapterSeen.Unknown, AdapterSeen.Never, AdapterSeen.Before).map { gtiWithASavedFrame to it }
        assertEquals(expected, withTheRule)
    }

    @Test
    fun ottoIsToldHowToSwitchBackToTheGarageCarOnlyOnAGuestCar() {
        everyState().forEach { (car, adapter) ->
            val brief = text(car, adapter)
            assertTrue("call use_another_car at once" in brief, "$car $adapter")
            assertEquals(car is CarSnapshot.Guest, "call use_garage_car" in brief, "$car $adapter")
        }
    }
}
