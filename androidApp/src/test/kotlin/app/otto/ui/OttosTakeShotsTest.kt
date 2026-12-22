package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.garage.Diagnosis
import app.otto.garage.DiagnosisState
import app.otto.garage.MaintenanceLog
import app.otto.garage.ScanState
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class OttosTakeShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val oldOil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.About(7, Clock.System.now()), null, EntrySource.Call)

    private val lean = Diagnosis(Clock.System.now() - 3.days, null, setOf(leanCode), listOf(RepairKind.VacuumLeak, RepairKind.MafSensor), DiagnosisState.Open)

    private val corolla = car("Mum's Corolla", reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true))
        .copy(vin = corollaVin, maintenance = MaintenanceLog(listOf(oldOil)), diagnoses = listOf(lean))
        .drivenTo(84_210)

    private fun shot(name: String, dark: Boolean) {
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) {
                    CarDashboard(
                        car = corolla,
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
        compose.activity.screen(name).apply {
            assertCorner((if (dark) OttoColors.Dark else OttoColors.Light).page)
            assertShows((if (dark) OttoColors.Dark else OttoColors.Light).card)
        }
    }

    @Test fun carWithOttosTakeInLight() = shot("car-take-light", dark = false)

    @Test fun carWithOttosTakeInDark() = shot("car-take-dark", dark = true)
}
