package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.theme.OttoColors
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.CallCard
import app.otto.voice.CardLine
import app.otto.voice.FactTopic
import app.otto.voice.OttoVoice
import kotlin.test.Test
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rUS-w390dp-h900dp-xhdpi")
class CallMomentShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val logbook = CallCard.ServiceHistory(
        listOf(
            ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-01-09")), Miles(118_400), EntrySource.Call),
            ServiceEntry(checkNotNull(ServiceWork.Described.of("Crankshaft sensor replaced")), DoneWhen.On(LocalDate.parse("2026-01-08")), null, EntrySource.Call),
            ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.On(LocalDate.parse("2025-07-02")), Miles(113_600), EntrySource.App),
        ),
        Units.UsCustomary,
        lit = 1,
    )
    private val upcoming = CallCard.Upcoming(
        listOf(ServiceDue.DueSoon(ServiceItem.TireRotation, Miles(200), null), ServiceDue.NotDue(ServiceItem.OilChange, Miles(4_400), null), ServiceDue.NoHistory(ServiceItem.BrakePads)),
        Units.UsCustomary,
        lit = 1,
    )
    private val carFound = CallCard.Facts(FactTopic.CarFound, "2005 BMW 325i", listOf(CardLine.Fact("Trouble codes", "P0335")))
    private val cleared = CallCard.Facts(FactTopic.CodesCleared, "Cleared", listOf(CardLine.Fact("P0335", "Cleared")))
    private val problem = CallCard.Facts(FactTopic.OpenProblem, "Brakes squeal every morning", listOf(CardLine.Fact("Last talked about", "January 9")))
    private val guide = CallCard.Facts(
        FactTopic.RepairGuide,
        "Crankshaft position sensor",
        listOf(
            CardLine.Fact("Difficulty", "Moderate"),
            CardLine.Fact("Time", "2 to 3 hours"),
            CardLine.Point("Parts", "Crankshaft position sensor\nO-ring"),
            CardLine.Step(1, "Let the engine cool, and disconnect the battery."),
            CardLine.Step(2, "Unplug the sensor and look at the plug for oil or broken pins."),
        ),
    )
    private val causes = CallCard.Facts(
        FactTopic.Causes,
        "P0335: Crankshaft position sensor circuit",
        listOf(CardLine.Point("A failed crankshaft sensor", number = 1), CardLine.Point("A damaged plug or wire", number = 2), CardLine.Fact("Cost at a shop", "$150 to $400")),
        note = "Check the plug and wire first, then replace the sensor.",
    )

    private fun shot(name: String, card: CallCard, dark: Boolean = false, voice: OttoVoice = OttoVoice.Standard) {
        compose.setContent {
            OttoTheme(dark) {
                Box(Modifier.fillMaxSize().background(OttoTheme.colors.page).padding(OttoSpace.row)) { CallCardView(card, voice = voice) }
            }
        }
        compose.activity.screen("moment-$name-${if (dark) "dark" else "light"}").assertShows((if (dark) OttoColors.Dark else OttoColors.Light).card)
    }

    @Test
    fun theLogbookPutsTheNewEntryFirst() {
        shot("logbook", logbook)
        compose.onNodeWithText("Logbook").assertIsDisplayed()
        compose.onNodeWithText("118,400 mi").assertIsDisplayed()
    }

    @Test fun theLogbookInDark() { shot("logbook", logbook, dark = true) }

    @Test
    fun upcomingServicePutsTheNamedServiceFirst() {
        shot("upcoming", upcoming)
        compose.onNodeWithText("Upcoming service").assertIsDisplayed()
        compose.onNodeWithText("No record yet").assertIsDisplayed()
    }

    @Test
    fun theSingaporeanVoicesCardsSayTyre() {
        shot("upcoming-singapore", upcoming, voice = OttoVoice.Singaporean)
        compose.onNodeWithText("Tyre rotation").assertIsDisplayed()
        compose.onNodeWithText("Tire rotation").assertDoesNotExist()
    }

    @Test
    fun theSingaporeanVoicesLogbookSaysTyre() {
        shot("logbook-singapore", logbook, voice = OttoVoice.Singaporean)
        compose.onNodeWithText("Tyre rotation").assertIsDisplayed()
    }

    @Test fun upcomingServiceInDark() { shot("upcoming", upcoming, dark = true) }

    @Test
    fun theCarFoundShowsItsCodes() {
        shot("car-found", carFound)
        compose.onNodeWithText("Car found").assertIsDisplayed()
        compose.onNodeWithText("2005 BMW 325i").assertIsDisplayed()
    }

    @Test
    fun clearedCodesSaySo() {
        shot("cleared", cleared)
        compose.onNodeWithText("Codes cleared").assertIsDisplayed()
    }

    @Test
    fun anOpenProblemComesFromPastCalls() {
        shot("open-problem", problem)
        compose.onNodeWithText("From past calls").assertIsDisplayed()
    }

    @Test
    fun aRepairGuideListsItsSteps() {
        shot("guide", guide)
        compose.onNodeWithText("Let the engine cool, and disconnect the battery.").assertIsDisplayed()
    }

    @Test
    fun likelyCausesEndWithTheFix() {
        shot("causes", causes)
        compose.onNodeWithText("Check the plug and wire first, then replace the sensor.").assertIsDisplayed()
    }
}
