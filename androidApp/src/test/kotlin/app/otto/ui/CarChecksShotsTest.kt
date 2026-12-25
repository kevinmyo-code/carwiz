package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.cartools.RecallsShown
import app.otto.cartools.TestResultsShown
import app.otto.cartools.leakCheck
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.LeakingFluid
import app.otto.model.Units
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import app.otto.voice.OwnerReports
import app.otto.voice.VehicleKey
import kotlin.test.Test
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w360dp-h780dp-xhdpi")
class CarChecksShotsTest(private val look: String, private val dark: Boolean, private val textScale: Float) {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setTextSize() = RuntimeEnvironment.setFontScale(textScale)

    private val vehicle = VehicleKey("Ford", "F-150", 2017)
    private val bmw = car("E90").copy(told = CarDetails("BMW", "328i", 2009, Engine.Combustion(3.0, 6, "N52"), Fuel.Gasoline))

    private val yearless = car("OLDTRUCK").copy(told = CarDetails("Ford", "F-150", null, Engine.Combustion(5.0, 8), Fuel.Gasoline))

    private fun shot(name: String, screen: @Composable (Modifier) -> Unit) {
        compose.setContent {
            OttoTheme(dark) { screen(Modifier.fillMaxSize().background(OttoTheme.colors.page)) }
        }
        compose.activity.screen("$name-$look").assertCorner(if (dark) OttoColors.Dark.page else OttoColors.Light.page)
    }

    private fun recalls(name: String, shown: RecallsShown, car: SavedCar = truck) = shot(name) { RecallsScreen(car, shown, onTryAgain = {}, onEditDetails = {}, onBack = {}, it) }

    @Test @Config(qualifiers = "en-rGB-w360dp-h1700dp-xhdpi")
    fun recalls() = recalls("recalls", RecallsShown.Shown(vehicle, truckPack))

    @Test fun recallsNoneListed() = recalls("recalls-none", RecallsShown.Shown(vehicle, truckPack.copy(stale = true, recalls = emptyList(), ownerReports = OwnerReports(0, emptyList()))))

    @Test fun recallsDetailsNeeded() = recalls("recalls-details-needed", RecallsShown.DetailsNeeded(listOf(CriticalDetail.Year)), yearless)

    @Test fun recallsUnavailable() = recalls("recalls-unavailable", RecallsShown.Unavailable(vehicle))

    @Test @Config(qualifiers = "en-rGB-w360dp-h1300dp-xhdpi")
    fun ownTests() = shot("own-tests") { TestResultsScreen(TestResultsShown.Shown(truckTests, canReadAgain = true), onReadAgain = {}, onAdapter = {}, onBack = {}, it) }

    @Test fun ownTestsReading() = shot("own-tests-reading") { TestResultsScreen(TestResultsShown.Reading, onReadAgain = {}, onAdapter = {}, onBack = {}, it) }

    @Test @Config(qualifiers = "en-rGB-w360dp-h1100dp-xhdpi")
    fun leakPicking() = shot("leak-check") { LeakCheckScreen(leakCheck(bmw.details), onPick = {}, onBack = {}, it) }

    @Test @Config(qualifiers = "en-rGB-w360dp-h1300dp-xhdpi")
    fun leakPlaces() = shot("leak-places") { page -> LeakPlacesScreen(bmw.name, leakCheck(bmw.details).first { it.fluid == LeakingFluid.EngineOil }, onOpenGuide = {}, onBack = {}, page) }

    @Test @Config(qualifiers = "en-rGB-w360dp-h1100dp-xhdpi")
    fun editDetails() = shot("edit-details") { EditDetailsScreen(truck, Units.UsCustomary, onSave = { _, _ -> }, onBack = {}, it) }

    @Test @Config(qualifiers = "en-rGB-w360dp-h1300dp-xhdpi")
    fun adapter() = shot("adapter-help") {
        val held = NearbyAdapter("00:11", "OBDLink CX")
        AdapterScreen(LinkState.Connected(held), held, ScanState.Idle, ScanActions({}, {}, {}, {}, {}), onForget = {}, onShareLog = {}, onBack = {}, it, truck)
    }

    private companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun looks() = listOf(arrayOf<Any>("light", false, 1f), arrayOf<Any>("dark", true, 1f), arrayOf<Any>("large-text", false, 2f))
    }
}
