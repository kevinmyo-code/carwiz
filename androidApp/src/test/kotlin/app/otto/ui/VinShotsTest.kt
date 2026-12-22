package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.readTypedVin
import app.otto.model.Units
import app.otto.obd.Reading
import app.otto.theme.OttoTheme
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class VinShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val withoutVin = reads().copy(vin = Reading.NotRead.NoData)
    private val oldJeep = car("Old Jeep", withoutVin)
    private val reported = builtTruck()
    private val typed = reported.copy(scans = car("Weekend truck", withoutVin).scans)

    private fun show(car: SavedCar, dark: Boolean, button: String) {
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) {
                    CarDashboard(
                        car = car,
                        openIssues = emptyList(),
                        photo = null,
                        photoActions = CarPhotoActions({}, {}, {}, {}),
                        units = Units.UsCustomary,
                        scan = ScanState.Idle,
                        scanActions = ScanActions({}, {}, {}, {}, {}),
                        picked = true,
                        callLive = false,
                        onBack = {},
                        onSwitch = {},
                        onRename = {},
                        vinActions = VinActions(read = { Garage(listOf(car)).readTypedVin(car.id, it) }, onType = {}),
                        sheetActions = noSheetGiven,
                        onMaintenance = {},
                        onCall = {},
                        onAsk = {},
                        onRepairAnswer = { _, _ -> },
                        onLiveData = {},
                        onDriveHistory = {},
                        onHealthHistory = {},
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
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("About this car"))
        compose.onNodeWithText(button).performScrollTo().assertIsDisplayed()
    }

    private fun section(name: String, car: SavedCar, button: String, dark: Boolean = false) {
        show(car, dark, button)
        compose.activity.screen(name)
    }

    private fun sheet(name: String, text: String, dark: Boolean = false) {
        thisPhoneHasACamera()
        show(oldJeep, dark, "Type the VIN")
        compose.onNodeWithText("Type the VIN").performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement(text)
        compose.onNodeWithText("Save").assertIsDisplayed()
        compose.activity.screenWithSheet(name)
    }

    @Test fun aCarWithoutAVinInLight() = section("vin-none-light", oldJeep, "Type the VIN")

    @Test fun aCarWithoutAVinInDark() = section("vin-none-dark", oldJeep, "Type the VIN", dark = true)

    @Test fun aTypedVinInLight() = section("vin-typed-light", typed, "Change the VIN")

    @Test fun aTypedVinInDark() = section("vin-typed-dark", typed, "Change the VIN", dark = true)

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
    fun aTypedVinAtTheLargestTextOnASmallPhone() = section("vin-typed-large-light", typed, "Change the VIN")

    @Test fun aVinFromTheCarInLight() = section("vin-from-car-light", reported, "Rename")

    @Test fun aVinFromTheCarInDark() = section("vin-from-car-dark", reported, "Rename", dark = true)

    @Test fun theSheetInLight() = sheet("vin-sheet-light", "1FTEW1EG0GZ000000")

    @Test fun theSheetInDark() = sheet("vin-sheet-dark", "1FTEW1EG0GZ000000", dark = true)

    @Test fun theSheetWithTextThatIsNotAVinInLight() = sheet("vin-sheet-invalid-light", "1FTEW1EG0GZ00")

    private fun scanned(name: String, line: String, dark: Boolean = false) {
        thisPhoneHasACamera()
        val reader = HeldReader()
        val typed = VinActions(read = { Garage(listOf(oldJeep)).readTypedVin(oldJeep.id, it) }, onType = {})
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) { PhotoApps().Provide { VinSheet(null, typed, onDismiss = {}, reader) } }
            }
        }
        compose.onNodeWithText("Scan with camera").performClick()
        compose.runOnIdle { reader.answers(line) }
        compose.onNodeWithText("Scan with camera").assertIsDisplayed()
        compose.activity.screenWithSheet(name)
    }

    @Test fun aScannedVinInLight() = scanned("vin-scan-found-light", "VIN: 1FTEW1EG0GZ000000")

    @Test fun aScannedVinInDark() = scanned("vin-scan-found-dark", "VIN: 1FTEW1EG0GZ000000", dark = true)

    @Test fun aPhotoWithNoVinInLight() = scanned("vin-scan-none-light", "SUNROOF")

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
    fun aScannedVinAtTheLargestTextOnASmallPhone() = scanned("vin-scan-large-light", "VIN: 1FTEW1EG0GZ000000")
}
