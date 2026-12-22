package app.otto.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.ScanState
import app.otto.garage.SelectedCar
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.storage.CarPhoto
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val PHOTO_DECODED_MS = 10_000L

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class GarageShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val corolla = CarDetails("Toyota", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline)
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val civicVin = checkNotNull(Vin.parse("19XFC2F59GE000002"))

    private val garage = Garage(
        cars = listOf(
            car("Daily driver", reads()).copy(vin = civicVin, decode = VinDecode.Decoded(corolla, warnings = emptySet())).drivenTo(12_480),
            car("Mum's Corolla", reads(stored = codes("P0420"), engineLight = true))
                .copy(vin = corollaVin, decode = VinDecode.Decoded(corolla.copy(engine = null), warnings = emptySet()))
                .drivenTo(84_210),
            car("Weekend truck"),
        ),
        selected = SelectedCar.Own(CarId("Daily driver")),
    )

    private fun shot(name: String, dark: Boolean, screen: @Composable () -> Unit): Bitmap {
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) { screen() }
            }
        }
        return compose.activity.screen(name)
    }

    private val dailyDriver = CarId("Daily driver")

    @Composable
    private fun Garage(shown: Garage = garage, photos: Map<CarId, CarPhoto> = emptyMap()) = GarageScreen(
        garage = shown,
        photos = photos,
        link = LinkState.Connected(obdLink),
        held = obdLink,
        scan = ScanState.Idle,
        scanActions = ScanActions({}, {}, {}, {}, {}),
        callLive = false,
        synced = false,
        onSelect = {},
        onOpen = {},
        onEditDetails = {},
        onAnotherCar = {},
        onDelete = {},
        onAdd = {},
        onShareLog = {},
        onDisconnect = {},
        onOpenAdapter = {},
        onBack = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    @Composable
    private fun Car(photo: CarPhoto) = CarDashboard(
        car = garage.cars.first(),
        picked = true,
        openIssues = emptyList(),
        photo = photo,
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

    @Composable
    private fun FirstRun() = FirstRunScreen(onCall = {}, onChat = {}, onGarage = {}, onSettings = {}, modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page))

    @Composable
    private fun AddCar() = AddCarScreen(Units.UsCustomary, onAdd = {}, onBack = {}, modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page))

    private fun palette(dark: Boolean) = if (dark) OttoColors.Dark else OttoColors.Light

    private fun look(dark: Boolean) = if (dark) "dark" else "light"

    private fun garage(dark: Boolean) = shot("garage-${look(dark)}", dark) { Garage() }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).card)
        assertShows(palette(dark).fault)
        assertShowsNot(palette(dark).alert)
        assertShowsNot(photoSky)
    }

    private fun shotWithPhoto(name: String, dark: Boolean, screen: @Composable () -> Unit): Bitmap {
        shot(name, dark, screen)
        compose.waitUntil(PHOTO_DECODED_MS) { compose.activity.screen(name).shows(photoSky) }
        return compose.activity.screen(name)
    }

    private fun garageWithPhoto(dark: Boolean) = shotWithPhoto("garage-photo-${look(dark)}", dark) { Garage(photos = mapOf(dailyDriver to carPhoto())) }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).card)
    }

    private fun carWithPhoto(dark: Boolean) = shotWithPhoto("car-photo-${look(dark)}", dark) { Car(carPhoto()) }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).sunk)
    }

    private fun garageWithAnotherCar(dark: Boolean) = shot("garage-another-car-${look(dark)}", dark) { Garage(garage.selectAnotherCar()) }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).ink)
    }

    private fun firstRun(dark: Boolean) = shot("first-run-${look(dark)}", dark) { FirstRun() }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).call)
        assertShows(palette(dark).card)
    }

    private fun addCar(dark: Boolean) = shot("add-car-${look(dark)}", dark) { AddCar() }.apply {
        assertShows(palette(dark).card)
        assertShows(palette(dark).sunk)
        assertShowsNot(palette(dark).call)
    }

    @Test @Config(qualifiers = "w360dp-h1240dp-xhdpi")
    fun garageInLight() { garage(dark = false) }

    @Test @Config(qualifiers = "w360dp-h1240dp-xhdpi")
    fun garageInDark() { garage(dark = true) }

    @Test @Config(qualifiers = "w360dp-h1240dp-xhdpi")
    fun garageWithAnotherCarInLight() { garageWithAnotherCar(dark = false) }

    @Test @Config(qualifiers = "w360dp-h1240dp-xhdpi")
    fun garageWithAnotherCarInDark() { garageWithAnotherCar(dark = true) }

    @Test @Config(qualifiers = "w360dp-h1240dp-xhdpi")
    fun garageWithPhotoInLight() { garageWithPhoto(dark = false) }

    @Test @Config(qualifiers = "w360dp-h1240dp-xhdpi")
    fun garageWithPhotoInDark() { garageWithPhoto(dark = true) }

    @Test @Config(qualifiers = "w360dp-h2140dp-xhdpi")
    fun carWithPhotoInLight() { carWithPhoto(dark = false) }

    @Test @Config(qualifiers = "w360dp-h2140dp-xhdpi")
    fun carWithPhotoInDark() { carWithPhoto(dark = true) }

    @Test fun firstRunInLight() { firstRun(dark = false) }

    @Test fun firstRunInDark() { firstRun(dark = true) }

    @Test @Config(qualifiers = "w360dp-h1400dp-xhdpi")
    fun addCarInLight() { addCar(dark = false) }

    @Test @Config(qualifiers = "w360dp-h1400dp-xhdpi")
    fun addCarInDark() { addCar(dark = true) }
}
