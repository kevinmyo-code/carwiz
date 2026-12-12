package app.otto.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.otto.garage.LookupProblem
import app.otto.garage.SavedCar
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.theme.OttoTheme
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CarDetailsSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private val now = Clock.System.now()
    private val corolla = CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline)

    private fun show(car: SavedCar) = compose.setContent { OttoTheme { CarDetailsSection(car, now) } }

    private fun corolla(decode: VinDecode?, odometer: OdometerReading? = null) =
        car("Corolla").copy(vin = corollaVin, decode = decode, odometer = odometer)

    @Test
    fun aDecodedCarShowsItsDetailsAndAsksOnlyForTheOdometer() {
        show(corolla(VinDecode.Decoded(corolla, checkDigitWrong = false)))
        compose.onNodeWithText("TOYOTA").assertExists()
        compose.onNodeWithText("1.8 L, 4 cylinders").assertExists()
        compose.onNodeWithText("Gasoline").assertExists()
        compose.onNodeWithText("Otto still needs: odometer.").assertExists()
    }

    @Test
    fun aPartialDecodeNamesTheDetailsStillNeeded() {
        show(corolla(VinDecode.Decoded(corolla.copy(engine = null, fuel = null), checkDigitWrong = true)))
        compose.onNodeWithText("Otto still needs: engine, fuel type, odometer.").assertExists()
        compose.onNodeWithText("This VIN fails its check digit, so these details may belong to another car. Check the VIN.").assertExists()
    }

    @Test
    fun aFailedLookupSaysSoAndNeedsEveryDetail() {
        show(corolla(VinDecode.Failed(LookupProblem.Unreachable)))
        compose.onNodeWithText("Could not reach the VIN lookup. Otto tries again the next time the app opens.").assertExists()
        compose.onNodeWithText("Otto still needs: make, model, year, engine, fuel type, odometer.").assertExists()
    }

    @Test
    fun aStaleOdometerAsksForANewReading() {
        show(corolla(VinDecode.Decoded(corolla, checkDigitWrong = false), OdometerReading(Miles(64_000), now - 45.days)))
        compose.onNodeWithText("Otto still needs: a new odometer reading.").assertExists()
    }

    @Test
    fun aCarWithEveryDetailNeedsNothing() {
        show(corolla(VinDecode.Decoded(corolla, checkDigitWrong = false), OdometerReading(Miles(64_000), now - 2.days)))
        compose.onNodeWithText("Otto has every detail it needs.").assertExists()
    }

    @Test
    fun aCarWithoutAVinAsksForAScan() {
        show(car("Corolla"))
        compose.onNodeWithText("Scan the car, and Otto reads its VIN to look up the make, model and engine.").assertExists()
    }
}
