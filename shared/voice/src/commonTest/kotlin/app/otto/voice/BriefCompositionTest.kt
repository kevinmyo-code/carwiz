package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BriefCompositionTest {
    private val everyTopicInOrder = listOf(
        "persona", "tone", "honesty", "safety", "warning-light", "unknowns", "past-calls", "detail", "photo",
        "weak-points", "modifications", "live-data", "freeze-frame", "code-playbook", "saved-frame", "units", "no-live-data",
        "driving", "watch-drive", "limits", "known-issues", "save-reply", "tool-lines", "car-setup", "maintenance", "consult",
        "feedback", "clear-codes", "guest-car", "garage-car", "adapter-buying", "adapter-picks", "adapter-setup",
    )

    private val forANewCarWithNoAdapter =
        everyTopicInOrder - setOf("tool-lines", "live-data", "freeze-frame", "saved-frame", "watch-drive", "limits", "garage-car", "adapter-picks")

    private val forASetUpCarConnected = everyTopicInOrder - setOf("tool-lines", "saved-frame", "car-setup", "garage-car", "adapter-buying", "adapter-setup")

    private val newCarInMetric = BriefState(gtiNotSetUp, AdapterSeen.Never, Units.Metric)

    private val setUpCarConnected = BriefState(gtiWithACatalystCode, obdLinkConnected, Units.UsCustomary)

    private fun sectionTextsJoined(topics: List<String>, state: BriefState): String =
        topics.joinToString(" ") { topic -> BriefSections.all.single { it.topic == topic }.text(state) }

    @Test
    fun aNewCarWithNoAdapterGetsTheSetupAndAdapterSectionsButNoCarReadingsInOrder() {
        assertEquals(forANewCarWithNoAdapter, OttoBrief.compose(newCarInMetric).topics)
    }

    @Test
    fun aSetUpCarConnectedGetsTheCarReadingsButNoSetupInOrder() {
        assertEquals(forASetUpCarConnected, OttoBrief.compose(setUpCarConnected).topics)
    }

    @Test
    fun theTextIsEachChosenSectionInTopicOrderJoinedByASpace() {
        assertEquals(sectionTextsJoined(forANewCarWithNoAdapter, newCarInMetric), OttoBrief.compose(newCarInMetric).text)
        assertEquals(sectionTextsJoined(forASetUpCarConnected, setUpCarConnected), OttoBrief.compose(setUpCarConnected).text)
    }

    @Test
    fun aSpeechToSpeechBriefDropsTheToneTagsAndTheAppReadBackAndAddsTheToolLines() {
        val spoken = OttoBrief.compose(setUpCarConnected.copy(voice = BriefVoice.SpeechToSpeech))
        assertEquals(everyTopicInOrder - setOf("tone", "save-reply", "saved-frame", "car-setup", "garage-car", "adapter-buying", "adapter-setup"), spoken.topics)
        assertTrue("[tone:" !in spoken.text)
    }

    @Test
    fun theUnitsSectionSpeaksTheCallsUnits() {
        assertTrue(
            "Give distances in kilometres, speeds in kilometres per hour, and temperatures in degrees Celsius." in OttoBrief.compose(newCarInMetric).text,
        )
        assertTrue(
            "Give distances in miles, speeds in miles per hour, and temperatures in degrees Fahrenheit." in OttoBrief.compose(setUpCarConnected).text,
        )
    }

    @Test
    fun theCarSetupSectionGoesOutOnlyWhileTheUsersCarIsMissingDetails() {
        val carSetupFor = mapOf(
            CarSnapshot.NoCar to true,
            gtiNotSetUp to true,
            gtiWithACatalystCode to false,
            CarSnapshot.Guest(GuestCar(CarDetails.None, GuestReason.Friend)) to false,
        )
        assertEquals(carSetupFor, carSetupFor.keys.associateWith { "car-setup" in OttoBrief.compose(BriefState(it, AdapterSeen.Never, Units.UsCustomary)).topics })
    }
}
