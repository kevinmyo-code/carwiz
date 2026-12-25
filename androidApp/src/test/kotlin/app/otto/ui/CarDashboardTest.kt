package app.otto.ui

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import app.otto.garage.CodesStart
import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.garage.VinDecode
import app.otto.garage.readTypedVin
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h4000dp")
class CarDashboardTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()

    private val went = mutableListOf<Route>()

    private fun show(car: SavedCar, callLive: Boolean = false, picked: Boolean = true, synced: Boolean = false) = compose.setContent {
        OttoTheme {
            OwnCarShown(
                car = car,
                picked = picked,
                callLive = callLive,
                synced = synced,
                actions = carActions(
                    vin = VinActions(read = { Garage(listOf(car)).readTypedVin(car.id, it) }, onType = { taps += "vin $it" }),
                    onRename = { taps += "rename $it" },
                    onCodes = { taps += if (it == CodesStart.Scan) "scan codes" else "clear codes" },
                    onNotMine = { taps += "not mine" },
                    onDelete = { taps += "delete" },
                ),
                onGo = { went += it },
            )
        }
    }

    private fun find(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        compose.onAllNodesWithText(text).onFirst().assertExists()
    }

    private fun known(car: SavedCar) = car.copy(
        vin = corollaVin,
        decode = VinDecode.Decoded(CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline), warnings = emptySet()),
        odometers = OdometerReadings.of(OdometerReading(Miles(64_000), Clock.System.now() - 2.days, OdometerSource.Told)),
    )

    @Test
    fun howTheCarWasBuiltShowsOnlyOnceItsVinIsDecoded() {
        show(car("GTI", reads()))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Car details"))
        compose.onNodeWithText("Factory specs").assertDoesNotExist()
    }

    @Test
    fun factoryOptionsSitBetweenHowItWasBuiltAndAboutThisCar() {
        show(builtTruck())
        find("Car details")
        val tops = listOf("Factory specs", "Factory options", "Car details").map { compose.onNodeWithText(it).fetchSemanticsNode().positionInRoot.y }
        assertEquals(tops.sorted(), tops)
    }

    @Test
    fun theStatusBlockScansAndClearsTheCodes() {
        show(car("GTI", reads(stored = codes("P0171"))))
        compose.onNodeWithText("Scan codes").performClick()
        compose.onNodeWithText("Clear codes").performScrollTo().performClick()
        assertEquals(listOf("scan codes", "clear codes"), taps)
    }

    @Test
    fun aCarWithNothingStoredOffersOnlyAScan() {
        show(car("GTI", reads(pending = codes("P0171"))))
        compose.onNodeWithText("Scan codes").assertExists()
        compose.onNodeWithText("Clear codes").assertDoesNotExist()
    }

    @Test
    fun aCarThatWasNeverScannedOffersAScan() {
        show(car("GTI"))
        compose.onNodeWithText("Scan codes").performClick()
        assertEquals(listOf("scan codes"), taps)
    }

    @Test
    fun aCarThatIsNotSelectedOffersNoClear() {
        show(car("GTI", reads(stored = codes("P0171"))), picked = false)
        compose.onNodeWithText("Scan codes").assertExists()
        compose.onNodeWithText("Clear codes").assertDoesNotExist()
    }

    @Test
    fun liveDataOpensFromTheCar() {
        show(car("GTI", reads()))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Live data"))
        compose.onNodeWithText("Live data").performClick()
        assertEquals(listOf<Route>(Route.LiveData(CarId("GTI"))), went)
    }

    @Test
    fun theHealthWordLeadsTheScreen() {
        show(car("Corolla", reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true)))
        compose.onNodeWithText("Engine light on").assertExists()
        compose.onNodeWithText("Scanned", substring = true).assertExists()
    }

    @Test
    fun anUnscannedCarSaysSoAndListsNoCodesOrReadings() {
        show(car("Corolla").drivenTo(64_000))
        compose.onNode(hasText("Not scanned yet") and isHeading()).assertExists()
        listOf("Stored", "Last scan readings").forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test
    fun tappingACodeOpensItsPage() {
        show(car("Corolla", reads(stored = codes("P0420"), pending = codes("P0171"))))
        find("P0171")
        compose.onNode(hasText("P0171") and hasClickAction()).performClick()
        assertEquals(listOf<Route>(Route.TroubleCode(CarId("Corolla"), checkNotNull(DtcCode.parse("P0171")))), went)
    }

    @Test
    fun theStatusBlockOnTheCarScreenOpensNothing() {
        show(car("Corolla", reads(stored = codes("P0420"), engineLight = true)))
        compose.onNodeWithText("Engine light on").assertExists()
        compose.onNode(hasText("Engine light on") and hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun aCarMissingDetailsCarriesTheMarker() {
        show(car("Corolla", reads()))
        find("Missing")
        compose.onNodeWithText("Make, model, year, engine, fuel type, odometer").assertExists()
    }

    @Test
    fun tappingTheMarkerOpensTheDetailsForm() {
        show(car("Corolla", reads()))
        find("Missing")
        compose.onNodeWithText("Make, model, year, engine, fuel type, odometer").performClick()
        assertEquals(listOf<Route>(Route.EditDetails(CarId("Corolla"))), went)
    }

    @Test
    fun theChecksOfferTheRecallsTheCarsOwnTestsAndTheLeakCheck() {
        show(car("Corolla"))
        find("Checks")
        listOf("Recalls and complaints", "Car tests", "Fluid leaks").forEach {
            find(it)
            compose.onNodeWithText(it).performClick()
        }
        assertEquals(listOf<Route>(Route.Recalls(CarId("Corolla")), Route.TestResults(CarId("Corolla")), Route.LeakCheck(CarId("Corolla"))), went)
    }

    @Test
    fun editDetailsOpensTheDetailsForm() {
        show(car("Corolla"))
        find("Edit")
        compose.onNodeWithText("Edit").performClick()
        assertEquals(listOf<Route>(Route.EditDetails(CarId("Corolla"))), went)
    }

    @Test
    fun aCarWithEveryDetailHasNoMarker() {
        show(known(car("Corolla", reads())))
        compose.onNodeWithText("All clear").assertExists()
        compose.onNodeWithText("Missing").assertDoesNotExist()
    }

    @Test
    fun theVinDetailsShowWhatTheVinGave() {
        show(known(car("Corolla", reads())))
        find("TOYOTA")
        find("1.8 L, 4 cylinders")
        find("From the VIN")
    }

    @Test
    fun renamingAsksForTheNewNameInASheet() {
        show(car("Corolla", reads()))
        find("Rename")
        compose.onNodeWithText("Rename").performClick()
        compose.onNode(hasSetTextAction() and hasText("Name")).performTextReplacement("Daily ")
        compose.onNodeWithText("Save").performClick()
        assertEquals(listOf("rename Daily"), taps)
    }

    @Test
    fun aVinTypedOnTheCarScreenIsSavedAndTheSheetCloses() {
        show(car("Old Jeep", reads().copy(vin = Reading.NotRead.NoData)))
        find("Add VIN")
        compose.onNodeWithText("Add VIN").performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("2T1BURHE0JC000001")
        compose.onNodeWithText("Save").performClick()
        assertEquals(listOf("vin 2T1BURHE0JC000001"), taps)
        compose.onNodeWithText("Save").assertDoesNotExist()
    }

    @Test
    fun theMaintenanceTileOpensMaintenanceAndTheCarAddsNoEntry() {
        show(car("Corolla", reads()))
        find("Maintenance")
        compose.onNodeWithText("Maintenance").performClick()
        assertEquals(listOf<Route>(Route.Maintenance(CarId("Corolla"))), went)
        compose.onNodeWithText("Add entry").assertDoesNotExist()
    }

    @Test
    fun eachCodeShowsItsKindAndItsMeaning() {
        show(car("Corolla", reads(stored = codes("P0420"), pending = codes("P0171"))))
        find("P0420")
        find("Stored")
        find("Pending")
        find(meaning("P0420"))
    }

    @Test
    fun aMakerCodeShowsTheMeaningFromTheMakersPublicList() {
        show(known(car("Corolla", reads(stored = codes("P1100"), pending = codes("P1999")))))
        find("BARO Sensor Circuit Malfunction. Source: a public Toyota code list.")
        find("Maker-specific code, not in Otto's list. Ask Otto about it.")
    }

    @Test
    fun aCodeInNoListSaysItMayBeMakerSpecific() {
        show(car("Corolla", reads(stored = codes("P0000"))))
        find("Unknown. It may be a maker-specific code.")
    }

    @Test
    fun aFailedReadSaysSoInsteadOfNoCodes() {
        show(car("Corolla", reads(pending = Reading.NotRead.TimedOut)))
        find("Couldn't read the pending codes. Scan again.")
        compose.onNodeWithText("No codes.").assertDoesNotExist()
    }

    @Test
    fun theDriveHistoryTileOpensTheDriveHistory() {
        show(car("Corolla", reads()))
        find("Drive history")
        compose.onNodeWithText("Drive history").performClick()
        assertEquals(listOf<Route>(Route.DriveHistory(CarId("Corolla"))), went)
    }

    @Test
    fun theHealthHistoryBlockOpensItsScreen() {
        show(car("Corolla", reads(stored = codes("P0442")), reads()))
        find("Health history")
        compose.onNodeWithText("Health history").performClick()
        assertEquals(listOf<Route>(Route.HealthHistory(CarId("Corolla"))), went)
    }

    @Test
    fun theHealthHistoryBlockNamesThreeCodesAndCountsTheRest() {
        show(car("Corolla", reads(stored = codes("P0442", "P0171", "P0300", "P0420", "P0456"))))
        find("And 2 more")
        compose.onNodeWithContentDescription("P0171, ${meaning("P0171")}", substring = true).assertExists()
        compose.onNodeWithContentDescription("P0456, ${meaning("P0456")}", substring = true).assertDoesNotExist()
    }

    @Test
    fun aCarWithOneCleanScanHasNoHealthHistoryYet() {
        show(car("Corolla", reads()))
        find("Drive history")
        compose.onNodeWithText("Health history").assertDoesNotExist()
    }

    @Test
    fun lastScanReadingsListTheMonitors() {
        show(car("Corolla", reads()))
        find("Evaporative system")
        find("Not ready")
    }

    @Test
    fun aCarWithNoCodesShowsNoCodesList() {
        show(car("Corolla", reads()))
        find("Car details")
        compose.onNodeWithText("No codes.").assertDoesNotExist()
        compose.onNodeWithText("Stored").assertDoesNotExist()
    }

    @Test
    fun maintenanceTakesABlockOnlyWhenSomethingIsDue() {
        show(car("Corolla", reads()))
        find("Car details")
        compose.onNodeWithText("Maintenance and logbook").assertDoesNotExist()
    }

    @Test
    fun aCarWithNoPictureOffersToAddOne() {
        show(car("Corolla"))
        compose.onNodeWithText("Add photo").performClick()
        compose.onNodeWithText("Gallery").assertExists()
        compose.onNodeWithText("Remove").assertDoesNotExist()
    }

    @Test
    fun addACarAndNotMyCarCloseTheScroll() {
        show(car("Corolla"))
        find("Add car")
        compose.onNodeWithText("Add car").performClick()
        find("Other car")
        compose.onNodeWithText("Other car").performClick()
        assertEquals(listOf<Route>(Route.AddCar), went)
        assertEquals(listOf("not mine"), taps)
    }

    @Test
    fun duringACallNoCarCanBeDeletedAddedOrSwappedForOneThatIsNotMine() {
        show(car("Corolla"), callLive = true)
        find("Edit")
        listOf("Delete car", "Add car", "Other car").forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    private fun askToDelete(synced: Boolean) {
        show(car("Corolla"), synced = synced)
        find("Delete car")
        compose.onNodeWithText("Delete car").performClick()
        compose.onNodeWithText("Delete Corolla?").assertExists()
    }

    @Test
    fun deletingACarAsksFirst() {
        askToDelete(synced = false)
        assertEquals(emptyList(), taps)
        compose.onNodeWithText("You're signed in, so this happens on all your phones.").assertDoesNotExist()
        compose.onNodeWithText("Delete").performClick()
        assertEquals(listOf("delete"), taps)
    }

    @Test
    fun deletingACarWhileSignedInSaysThatItGoesOnAllPhones() {
        askToDelete(synced = true)
        compose.onNodeWithText("You're signed in, so this happens on all your phones.").assertExists()
    }

    @Test
    fun aHotEngineIsSaidOnTheCarsPage() {
        compose.setContent { OttoTheme { OwnCarShown(car("GTI"), hotAt = 118.0) } }
        find("Engine running hot")
    }
}
