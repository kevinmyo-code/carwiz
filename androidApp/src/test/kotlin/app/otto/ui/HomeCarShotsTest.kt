package app.otto.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.garage.AdapterLamp
import app.otto.garage.Garage
import app.otto.garage.SavedCar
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
class HomeCarShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val corolla = CarDetails("Toyota", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline)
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

    @Composable
    private fun Home(photo: CarPhoto?, cars: List<SavedCar> = garage.cars) = HomeScreen(
        cars = cars,
        car = HomeCar.Own(cars.first()),
        notMine = null,
        units = Units.UsCustomary,
        callLive = false,
        adapter = AdapterLamp.Connected,
        scan = ScanState.Idle,
        checkActions = noCheckActions,
        rateAsk = null,
        onRate = { _, _ -> },
        onBuildOfferClosed = {},
        onCall = {},
        onGo = {},
        onShown = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        ownCar = { car, asks, body -> OwnCarShown(car, body, photo = photo, asks = asks) },
    )

    @Composable
    private fun FirstRun() = FirstRunScreen(onCall = {}, onChat = {}, onAddCar = {}, onSettings = {}, onShown = {}, modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page))

    @Composable
    private fun AddCar() = AddCarScreen(Units.UsCustomary, ScanState.Idle, noScan, onAdd = {}, onNotMine = {}, onBack = {}, modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page))

    private fun palette(dark: Boolean) = if (dark) OttoColors.Dark else OttoColors.Light

    private fun look(dark: Boolean) = if (dark) "dark" else "light"

    private fun shotWithPhoto(name: String, dark: Boolean, screen: @Composable () -> Unit): Bitmap {
        shot(name, dark, screen)
        compose.waitUntil(PHOTO_DECODED_MS) { compose.activity.screen(name).shows(photoSky) }
        return compose.activity.screen(name)
    }

    private fun homeWithPhoto(dark: Boolean) = shotWithPhoto("home-photo-${look(dark)}", dark) { Home(carPhoto(), garage.cars.take(1)) }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).call)
    }

    private fun homeWithThreeCars(dark: Boolean) = shot("home-three-cars-${look(dark)}", dark) { Home(photo = null) }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).ink)
        assertShows(palette(dark).call)
    }

    private fun wholeCarWithPhoto(dark: Boolean) = shotWithPhoto("car-photo-${look(dark)}", dark) { Home(carPhoto()) }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).sunk)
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

    @Test fun homeWithPhotoInLight() { homeWithPhoto(dark = false) }

    @Test fun homeWithPhotoInDark() { homeWithPhoto(dark = true) }

    @Test fun homeWithThreeCarsInLight() { homeWithThreeCars(dark = false) }

    @Test fun homeWithThreeCarsInDark() { homeWithThreeCars(dark = true) }

    @Test @Config(qualifiers = "w360dp-h2740dp-xhdpi")
    fun wholeCarWithPhotoInLight() { wholeCarWithPhoto(dark = false) }

    @Test @Config(qualifiers = "w360dp-h2740dp-xhdpi")
    fun wholeCarWithPhotoInDark() { wholeCarWithPhoto(dark = true) }

    @Test fun firstRunInLight() { firstRun(dark = false) }

    @Test fun firstRunInDark() { firstRun(dark = true) }

    @Test @Config(qualifiers = "w360dp-h1400dp-xhdpi")
    fun addCarInLight() { addCar(dark = false) }

    @Test @Config(qualifiers = "w360dp-h1400dp-xhdpi")
    fun addCarInDark() { addCar(dark = true) }
}
