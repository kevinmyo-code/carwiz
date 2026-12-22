package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.ScanState
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.obd.BmwCode
import app.otto.obd.BmwFault
import app.otto.obd.BmwFaultService
import app.otto.obd.BmwFaults
import app.otto.obd.Reading
import app.otto.theme.OttoColors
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
class BmwCodesShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val dmeFaults = BmwFaults.Read(
        BmwFaultService.Uds,
        listOf(fault("130108", 0x09), fault("134E08", 0x08), fault("480A12", 0x08)),
    )

    private val f30 = car("F30", reads(stored = codes("P0011"), engineLight = true).copy(bmwEngine = Reading.Read(dmeFaults))).copy(
        vin = Vin.parse("WBA8E9G50GNT00001"),
        decode = VinDecode.Decoded(CarDetails("BMW", "328i", 2016, Engine.Combustion(2.0, 4), Fuel.Gasoline), warnings = emptySet()),
    ).drivenTo(71_300)

    private fun fault(code: String, status: Int) = BmwFault(BmwCode.parse(code)!!, status)

    private fun shot(dark: Boolean) {
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) {
                    CarDashboard(
                        car = f30,
                        picked = true,
                        openIssues = emptyList(),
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
                        onCodes = {},
                        onHealthHistory = {},
                        onShareScan = {},
                        onDriveHistory = {},
                        onGuides = {},
                        onCheck = {},
                        onEditDetails = {},
                        onOpenCode = {},
                        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
                    )
                }
            }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Ask Otto what it means.", substring = true))
        val palette = if (dark) OttoColors.Dark else OttoColors.Light
        compose.activity.screen("car-bmw-codes-${if (dark) "dark" else "light"}").apply {
            assertCorner(palette.page)
            assertShows(palette.alert)
        }
    }

    @Test fun bmwCodesInLight() { shot(dark = false) }

    @Test fun bmwCodesInDark() { shot(dark = true) }
}
