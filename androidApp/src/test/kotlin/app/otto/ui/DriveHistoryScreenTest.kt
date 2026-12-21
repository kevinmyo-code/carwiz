package app.otto.ui

import android.provider.Settings
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.DriveHistory
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-rGB")
class DriveHistoryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val days = mutableListOf<LocalDate>()
    private val readings = mutableListOf<LivePid>()

    private fun show(history: DriveHistory) = compose.setContent {
        OttoTheme {
            DriveHistoryScreen(history, Units.Metric, onPickDay = { days += it }, onPickReading = { readings += it }, onBack = {}, today = LocalDate(2026, 12, 19))
        }
    }

    @Test
    fun aCarWithNoDrivesSaysOttoRecordsWhileConnected() {
        show(DriveHistory.NoDrives)
        compose.onNodeWithText("No drives yet. Otto records readings while the adapter is connected on a drive.").assertExists()
    }

    @Test
    fun theDayShowsItsDrivesTheAverageAndTheCodeSet() {
        show(shownDrives)
        compose.onNodeWithText("Thursday, 3 drives").assertExists()
        compose.onNodeWithText("% average").assertExists()
        compose.onNodeWithText("Code set").assertExists()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("P0171 set at 12:24"))
        compose.onNodeWithText("07:58 to 08:21").assertExists()
        compose.onNodeWithText("23 min", substring = true).assertExists()
    }

    @Test
    fun timesFollowThePhonesTwelveHourSetting() {
        Settings.System.putString(RuntimeEnvironment.getApplication().contentResolver, Settings.System.TIME_12_24, "12")
        show(shownDrives)
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("P0171 set at", substring = true))
        compose.onNodeWithText("to 8:21", substring = true, useUnmergedTree = true).assertExists()
        compose.onNodeWithText("07:58", substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun eachReadingWithDataIsAChipAndPickingOneSaysSo() {
        show(shownDrives)
        compose.onNodeWithText("Long trim, bank 1").assertIsSelected()
        compose.onNodeWithText("Voltage").performClick()
        assertEquals(listOf(LivePid.ControlModuleVoltage), readings)
        compose.onNodeWithText("Short trim, bank 1").assertDoesNotExist()
    }

    @Test
    fun theDateButtonOpensACalendarWhereOnlyDaysWithDrivesCanBePicked() {
        show(shownDrives)
        compose.onNodeWithText("Thursday 17 December").performClick()
        compose.onNodeWithText("Pick a day").assertExists()
        compose.onNode(hasContentDescription("Wednesday 9 December") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled)).assertExists()
        compose.onNode(hasContentDescription("Wednesday 16 December")).performClick()
        assertEquals(listOf(LocalDate(2026, 12, 16)), days)
        compose.onNode(hasText("Pick a day")).assertDoesNotExist()
    }
}
