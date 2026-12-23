package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlinx.datetime.TimeZone

class NowAndNormalBriefTest {
    private val everyState = listOf(CarSnapshot.NoCar, gtiNotSetUp, gtiWithACatalystCode, CarSnapshot.Guest(GuestCar.NoDetails)).flatMap { car ->
        listOf(AdapterSeen.Unknown, AdapterSeen.Never, AdapterSeen.Before, obdLinkConnected).map { BriefState(car, it, Units.UsCustomary) }
    }

    private fun factsWith(adapter: AdapterSeen): String =
        OttoBrief.facts(gtiWithACatalystCode, adapter, issuesNotLookedUp, Recall.Off, Units.UsCustomary, TimeZone.UTC)

    @Test
    fun inEveryStateOttoSaysHowTheCarIsNowOnlyFromLiveReadingsOrTheUser() {
        everyState.forEach { state ->
            val brief = OttoBrief.compose(state).text
            assertContains(brief, "Say how the car is now only from live readings or from what the user tells you in this call.")
            assertContains(brief, "A trouble code tells what the car saw when it set the code, not what it is doing now.")
            assertContains(brief, "such as \"your last scan showed\"")
        }
    }

    @Test
    fun inEveryStateOttoSaysThatANormalReadingIsNormal() {
        everyState.forEach { state ->
            assertContains(OttoBrief.compose(state).text, "When a reading is within its normal range, say that it is normal in the same answer, even when you suggest another look.")
        }
    }

    @Test
    fun aTrimNeedsAWarmEngineLookOnlyWhenTheEngineIsKnownToBeCold() {
        val brief = OttoBrief.compose(BriefState(gtiWithACatalystCode, AdapterSeen.Before, Units.UsCustomary)).text
        assertContains(brief, "Only when live readings or the user say the engine is cold, add that the trim needs another look with the engine fully warm.")
    }

    @Test
    fun codesFromTheLastScanAreToldAsTheLastScansAndCodesReadNowAreNot() {
        val rule = "Say that they come from the last scan whenever you name one or say what it means."
        assertContains(factsWith(AdapterSeen.Before), rule)
        assertFalse(rule in factsWith(obdLinkConnected))
    }
}
