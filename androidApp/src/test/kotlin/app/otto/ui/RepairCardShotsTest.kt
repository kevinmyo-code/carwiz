package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.model.RepairKind
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RepairCardShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(car: SavedCar, dark: Boolean) = compose.setContent {
        OttoTheme(dark) {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                CarDashboard(
                    car = car,
                    picked = true,
                    openIssues = listOf("Shakes above 60 mph"),
                    photo = null,
                    photoActions = CarPhotoActions({}, {}, {}, {}),
                    units = Units.UsCustomary,
                    scan = ScanState.Idle,
                    scanActions = ScanActions({}, {}, {}, {}, {}),
                    callLive = false,
                    onBack = {},
                    onSwitch = {},
                    onRename = {},
                    vinActions = noVinTyped,
                    sheetActions = noSheetGiven,
                    onMaintenance = {},
                    onCall = {},
                    onAsk = {},
                    onRepairAnswer = { _, _ -> },
                    onLiveData = {},
                    onHealthHistory = {},
                    onDriveHistory = {},
                    onGuides = {},
                    onCheck = {},
                    onEditDetails = {},
                    onOpenCode = {},
                    onCodes = {},
                    onShareScan = {},
                    modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
                )
            }
        }
    }

    private fun assertEachKeyCanBeTapped() = listOf("Yes", "No", "Not sure yet").forEach {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(it))
        compose.onNodeWithText(it).assertIsDisplayed().assertWidthIsAtLeast(OttoSize.touch).assertHeightIsAtLeast(OttoSize.touch)
    }

    private fun shot(name: String, dark: Boolean) {
        show(fixedCoilCar(), dark)
        assertEachKeyCanBeTapped()
        val question = compose.onNodeWithText("Did the ignition coil fix it?").fetchSemanticsNode().positionInRoot.y
        assertTrue(question < compose.onNodeWithText("Otto's take").fetchSemanticsNode().positionInRoot.y)
        compose.onNodeWithText("Scan in about two weeks", substring = true).assertDoesNotExist()
        compose.activity.screen(name)
    }

    private fun large(name: String, dark: Boolean) {
        val longest = RepairKind.IntakeAirTempSensor
        show(fixedCoilCar().copy(diagnoses = listOf(fixedCase(longest, "P0112", "P0113"))), dark)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Did the ${longest.said} fix it?"))
        assertEachKeyCanBeTapped()
        compose.activity.screen(name)
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun theCardSitsAboveOttosTakeInLight() = shot("car-repair-card-light", dark = false)

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun theCardSitsAboveOttosTakeInDark() = shot("car-repair-card-dark", dark = true)

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
    fun eachKeyCanBeTappedAtTheLargestTextOnASmallPhoneInLight() = large("car-repair-card-large-light", dark = false)

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
    fun eachKeyCanBeTappedAtTheLargestTextOnASmallPhoneInDark() = large("car-repair-card-large-dark", dark = true)
}
