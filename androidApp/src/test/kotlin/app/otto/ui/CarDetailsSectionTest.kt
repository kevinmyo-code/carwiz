package app.otto.ui

import android.content.pm.PackageManager
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.garage.LookupProblem
import app.otto.garage.SavedCar
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.DecodeWarning
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.Units
import app.otto.storage.CarPhoto
import app.otto.theme.OttoTheme
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class CarDetailsSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private val now = Clock.System.now()
    private val corolla = CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline)
    private var renames = 0
    private var vinAsks = 0
    private var edits = 0
    private var removed = 0
    private val photoActions = CarPhotoActions(onChosen = {}, onRemove = { removed++ }, onNoPhotoApp = {}, onCameraRefused = {})

    private fun show(car: SavedCar, units: Units = Units.UsCustomary, photo: CarPhoto? = null) =
        compose.setContent { OttoTheme { CarDetailsSection(car, photo, photoActions, units, onRename = { renames++ }, onTypeVin = { vinAsks++ }, onEditDetails = { edits++ }, now = now) } }

    private fun corolla(decode: VinDecode?, odometer: OdometerReading? = null) =
        car("Corolla").copy(vin = corollaVin, decode = decode, odometers = OdometerReadings.of(odometer))

    @Test
    fun aDecodedCarShowsEachDetailAsFoundFromTheVin() {
        show(corolla(VinDecode.Decoded(corolla, warnings = emptySet())))
        compose.onNodeWithText("TOYOTA").assertExists()
        compose.onNodeWithText("1.8 L, 4 cylinders").assertExists()
        compose.onNodeWithText("Gasoline").assertExists()
        compose.onNodeWithText("Not asked").assertExists()
    }

    @Test
    fun aDetailTheVinDidNotGiveIsNotListedAsFound() {
        show(corolla(VinDecode.Decoded(corolla.copy(engine = null, fuel = null), warnings = emptySet())))
        compose.onNodeWithText("Model").assertExists()
        compose.onNodeWithText("Engine").assertDoesNotExist()
        compose.onNodeWithText("Fuel").assertDoesNotExist()
    }

    @Test
    fun whatTheUserTypedIsListedAsToldToOtto() {
        show(car("F-150").copy(told = CarDetails("Ford", "F-150", 2016, Engine.Combustion(3.5, null), Fuel.Gasoline)))
        listOf("Ford", "F-150", "2016", "3.5 L", "Gasoline").forEach { compose.onNodeWithText(it).assertExists() }
        compose.onAllNodesWithText("You told Otto").assertCountEquals(5)
        compose.onNodeWithText("Scan the car or type its VIN", substring = true).assertDoesNotExist()
    }

    @Test
    fun aTypedDetailStandsBesideTheOnesFromTheVin() {
        show(corolla(VinDecode.Decoded(corolla.copy(fuel = null), warnings = emptySet())).copy(told = CarDetails.None.copy(fuel = Fuel.Hybrid)))
        compose.onNodeWithText("Hybrid").assertExists()
        compose.onAllNodesWithText("You told Otto").assertCountEquals(1)
        compose.onAllNodesWithText("From the VIN").assertCountEquals(4)
    }

    @Test
    fun typedDetailsStayOnScreenWhenTheLookupFails() {
        show(corolla(VinDecode.Failed(LookupProblem.Unreachable)).copy(told = CarDetails.None.copy(make = "Toyota")))
        compose.onNodeWithText("Toyota").assertExists()
        compose.onNodeWithText("Could not reach the VIN lookup", substring = true).assertExists()
    }

    @Test
    fun aVinThatFailsItsCheckDigitWarnsTheDetailsMayBeWrong() {
        show(corolla(VinDecode.Decoded(corolla, warnings = setOf(DecodeWarning.CheckDigitWrong))))
        compose.onNodeWithText("This VIN fails its check digit, so these details may belong to another car. Check the VIN.").assertExists()
    }

    @Test
    fun aModelYearTheLookupDoubtsWarnsTheDetailsMayBeWrong() {
        show(corolla(VinDecode.Decoded(corolla, setOf(DecodeWarning.ModelYearWrong))))
        compose.onNodeWithText("The VIN lookup says the model year may be wrong, so these details may not fit this car. Check the year.").assertExists()
    }

    @Test
    fun aFailedLookupSaysSo() {
        show(corolla(VinDecode.Failed(LookupProblem.Unreachable)))
        compose.onNodeWithText("Could not reach the VIN lookup. Otto tries again the next time the app opens.").assertExists()
        compose.onNodeWithText("Not asked").assertDoesNotExist()
    }

    @Test
    fun aKnownOdometerShowsItsMilesOnAUsPhone() {
        show(corolla(VinDecode.Decoded(corolla, warnings = emptySet()), OdometerReading(Miles(64_000), now - 2.days, OdometerSource.Told)), Units.UsCustomary)
        compose.onNodeWithText("64,000 mi").assertExists()
    }

    @Test
    fun aKnownOdometerShowsKilometresOnAPhoneElsewhere() {
        show(corolla(VinDecode.Decoded(corolla, warnings = emptySet()), OdometerReading(Miles(64_000), now - 2.days, OdometerSource.Told)), Units.Metric)
        compose.onNodeWithText("102,998 km").assertExists()
        compose.onNodeWithText("64,000 mi").assertDoesNotExist()
    }

    @Test
    fun aCarWithoutAVinAsksForAScanOrATypedVin() {
        show(car("Corolla"))
        compose.onNodeWithText("Scan the car or type its VIN, and Otto looks up the make, model and engine.").assertExists()
    }

    @Test
    fun aCarWithNoPhotoOffersToChooseOneAndToTakeOneOnlyWithACamera() {
        show(car("Corolla"))
        compose.onNodeWithText("Choose a photo").assertExists()
        compose.onNodeWithText("Take a photo").assertDoesNotExist()
        compose.onNodeWithText("Remove photo").assertDoesNotExist()
    }

    @Test
    fun aPhoneWithACameraCanTakeTheCarsPhoto() {
        shadowOf(RuntimeEnvironment.getApplication().packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, true)
        show(car("Corolla"))
        compose.onNodeWithText("Take a photo").assertExists()
        compose.onNodeWithText("Choose a photo").assertExists()
    }

    @Test
    fun aCarWithAPhotoOffersToRemoveIt() {
        show(car("Corolla"), photo = carPhoto())
        compose.onNodeWithText("Choose a photo").assertDoesNotExist()
        compose.onNodeWithText("Remove photo").performClick()
        assertEquals(1, removed)
    }

    @Test
    fun aCarWithoutAVinOffersToTypeIt() {
        show(car("Corolla"))
        compose.onNodeWithText("Type the VIN").performClick()
        assertEquals(1, vinAsks)
        compose.onNodeWithText("Change the VIN").assertDoesNotExist()
    }

    @Test
    fun aTypedVinSaysSoAndCanBeChanged() {
        show(corolla(decode = null))
        compose.onNodeWithText("2T1BURHE0JC000001").assertExists()
        compose.onNodeWithText("You typed it").assertExists()
        compose.onNodeWithText("Type the VIN").assertDoesNotExist()
        compose.onNodeWithText("Change the VIN").performClick()
        assertEquals(1, vinAsks)
    }

    @Test
    fun aVinTheCarReportedSaysSoAndCannotBeChanged() {
        show(car("Corolla", reads()).copy(vin = corollaVin))
        compose.onNodeWithText("2T1BURHE0JC000001").assertExists()
        compose.onNodeWithText("From the car").assertExists()
        compose.onNodeWithText("Change the VIN").assertDoesNotExist()
    }

    @Test
    fun renameAsksForANewName() {
        show(car("Corolla"))
        compose.onNodeWithText("Rename").performClick()
        assertEquals(1, renames)
    }
}
