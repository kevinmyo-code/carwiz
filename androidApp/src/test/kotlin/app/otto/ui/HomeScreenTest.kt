package app.otto.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.otto.garage.AdapterLamp
import app.otto.garage.MaintenanceLog
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.model.Build
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.theme.OttoTheme
import app.otto.voice.BadCallWhy
import app.otto.voice.CallRating
import app.otto.voice.GuestVin
import app.otto.voice.RateAsk
import app.otto.voice.RateQuestion
import app.otto.voice.VinLookup
import app.otto.voice.check.CarCheck
import app.otto.voice.check.ModelRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()
    private val went = mutableListOf<Route>()
    private val rated = mutableListOf<Pair<RateAsk, CallRating>>()
    private val howItWent = RateAsk(Instant.parse("2026-12-12T09:00:00Z"), RateQuestion.HowItWent)
    private val whatWentWrong = howItWent.copy(question = RateQuestion.WhatWentWrong)
    private val daily = car("Daily driver", reads())
    private val truck = car("Weekend truck")
    private val corolla = car("Mum's Corolla", reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true)).drivenTo(84_210)

    private fun show(car: HomeCar, cars: List<SavedCar> = listOf(daily, truck), callLive: Boolean = false, rateAsk: RateAsk? = null) = compose.setContent {
        OttoTheme {
            HomeScreen(
                cars = cars,
                car = car,
                units = Units.UsCustomary,
                callLive = callLive,
                picks = CarPicks(onPick = { taps += "pick ${it.value}" }, onAnotherCar = { taps += "another" }, onAddCar = { taps += "add car" }),
                adapter = AdapterLamp.NoAdapter,
                scan = ScanState.Idle,
                checkActions = noCheckActions,
                rateAsk = rateAsk,
                onRate = { ask, rating -> rated += ask to rating },
                onBuildOfferClosed = { taps += "offer closed ${it.value}" },
                onCall = { taps += "call" },
                onGo = { went += it },
                onShown = {},
            )
        }
    }

    private fun openPicker(name: String) = compose.onNodeWithContentDescription("Car: $name. Choose a car").performClick()

    private fun tile(name: String, line: String) = compose.onNode(hasText(name) and hasText(line))

    private fun serviced(item: ServiceItem, daysAgo: Int): SavedCar {
        val day = Clock.System.todayIn(TimeZone.currentSystemDefault()).minus(DatePeriod(days = daysAgo))
        return daily.copy(maintenance = MaintenanceLog(listOf(ServiceEntry(ServiceWork.Listed(item), DoneWhen.On(day), null, EntrySource.App))))
    }

    @Test
    fun theCallBlockCallsOttoAboutTheSelectedCar() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("About Daily driver").assertExists()
        compose.onNodeWithText("Call Otto").performScrollTo().performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun duringACallTheCallBlockReturnsToIt() {
        show(HomeCar.Own(daily), callLive = true)
        compose.onNodeWithText("Return to call").performScrollTo().performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun theThumbsAndTheCloseKeyEachRateTheCall() {
        show(HomeCar.Own(daily), rateAsk = howItWent)
        compose.onNodeWithText("How did Otto do?").assertExists()
        listOf("Thumbs up", "Thumbs down", "Close").forEach { compose.onNodeWithContentDescription(it).performScrollTo().performClick() }
        assertEquals<List<Pair<RateAsk, CallRating>>>(listOf(howItWent to CallRating.Good, howItWent to CallRating.Bad(BadCallWhy.NotAsked), howItWent to CallRating.Skipped), rated)
    }

    @Test
    fun afterAThumbsDownEachReasonAndTheCloseKeySayWhy() {
        show(HomeCar.Own(daily), rateAsk = whatWentWrong)
        compose.onNodeWithText("What went wrong?").assertExists()
        listOf("Misheard me", "Wrong diagnosis", "Too slow", "Something else").forEach { compose.onNodeWithText(it).performScrollTo().performClick() }
        compose.onNodeWithContentDescription("Close").performScrollTo().performClick()
        val whys = listOf(BadCallWhy.Misheard, BadCallWhy.WrongDiagnosis, BadCallWhy.TooSlow, BadCallWhy.SomethingElse, BadCallWhy.NotSaid)
        assertEquals<List<Pair<RateAsk, CallRating>>>(whys.map { whatWentWrong to CallRating.Bad(it) }, rated)
    }

    @Test
    fun duringACallHomeAsksForNoRating() {
        show(HomeCar.Own(daily), callLive = true, rateAsk = howItWent)
        compose.onNodeWithText("How did Otto do?").assertDoesNotExist()
        compose.onNodeWithContentDescription("Thumbs up").assertDoesNotExist()
    }

    @Test
    fun withNoCallToRateHomeAsksForNoRating() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("How did Otto do?").assertDoesNotExist()
        compose.onNodeWithText("What went wrong?").assertDoesNotExist()
    }

    @Test
    fun aScannedCarWithFactsNotYetToldOffersThemOverTheCallBlockUntilClosed() {
        show(HomeCar.Own(builtTruck()))
        compose.onNodeWithText("Otto looked up your F-150").assertExists()
        compose.onNodeWithText("Built in Dearborn, Michigan. Call him to hear the rest.").assertExists()
        compose.onNodeWithContentDescription("Close").performScrollTo().performClick()
        assertEquals(listOf("offer closed Weekend truck"), taps)
    }

    @Test
    fun aCarWithNoKnownPlantOffersItsPower() {
        show(HomeCar.Own(builtTruck(Build(horsepower = 365))))
        compose.onNodeWithText("365 hp when new. Call him to hear the rest.").assertExists()
    }

    @Test
    fun theRatingComesBeforeTheOffer() {
        show(HomeCar.Own(builtTruck()), rateAsk = howItWent)
        compose.onNodeWithText("How did Otto do?").assertExists()
        compose.onNodeWithText("Otto looked up your F-150").assertDoesNotExist()
    }

    @Test
    fun duringACallHomeOffersNothing() {
        show(HomeCar.Own(builtTruck()), callLive = true)
        compose.onNodeWithText("Otto looked up your F-150").assertDoesNotExist()
    }

    @Test
    fun factsAlreadyToldAreNotOfferedAgain() {
        show(HomeCar.Own(builtTruck().copy(buildFactsToldAt = Clock.System.now())))
        compose.onNodeWithText("Otto looked up your F-150").assertDoesNotExist()
    }

    @Test
    fun homeLeavesPastCallsToSettings() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("Past calls").assertDoesNotExist()
    }

    @Test
    fun aCarInTroubleShowsItsHealthItsLastScanAndItsOdometerWithoutStats() {
        show(HomeCar.Own(corolla))
        compose.onNodeWithText("Engine light on").assertExists()
        compose.onNodeWithText("Scanned", substring = true).assertExists()
        compose.onNodeWithText("84,210 mi", substring = true).assertExists()
        compose.onNodeWithText("Monitors").assertDoesNotExist()
        compose.onNodeWithText("Odometer", substring = true).assertDoesNotExist()
    }

    @Test
    fun theStatusBlockOpensNothing() {
        show(HomeCar.Own(corolla))
        compose.onNodeWithText("Engine light on").performClick()
        assertEquals(emptyList<Route>(), went)
    }

    @Test
    fun eachTileOpensItsPageAndBackLeadsHomeFromTheCarsPages() {
        show(HomeCar.Own(corolla))
        listOf("Codes", "Maintenance", "Live data", "Drive history").forEach { compose.onNodeWithText(it).performClick() }
        val id = CarId("Mum's Corolla")
        assertEquals(listOf(Route.Car(id), Route.Maintenance(id, CameFrom.Home), Route.LiveData(id, CameFrom.Home), Route.DriveHistory(id, CameFrom.Home)), went)
        assertEquals(List<Route?>(3) { Route.Home }, went.drop(1).map { it.back })
    }

    @Test
    fun theCodesTileCountsTheActiveCodes() {
        show(HomeCar.Own(corolla))
        tile("Codes", "2 active codes").assertExists()
    }

    @Test
    fun aClearCarSaysSoAndItsCodesTileSaysNoCodes() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("All clear").assertExists()
        tile("Codes", "No codes").assertExists()
    }

    @Test
    fun aCarStillCheckingItselfAfterAClearDoesNotSayAllClear() {
        show(HomeCar.Own(car("Corolla", justCleared()).drivenTo(48_000)))
        compose.onNodeWithText("All clear").assertDoesNotExist()
        compose.onNodeWithText("No codes so far").assertExists()
        compose.onNodeWithText("3 of 7 monitors ready", substring = true).assertExists()
    }

    @Test
    fun aCarNeverScannedSaysSoOnItsCodesTile() {
        show(HomeCar.Own(truck.drivenTo(12_000)))
        tile("Codes", "Not scanned yet").assertExists()
        compose.onNodeWithText("12,000 mi").assertExists()
    }

    @Test
    fun theMaintenanceTileSaysWhatIsDueOrThatNothingIsLogged() {
        show(HomeCar.Own(serviced(ServiceItem.OilChange, daysAgo = 200)))
        tile("Maintenance", "1 overdue").assertExists()
    }

    @Test
    fun theMaintenanceTileOfACarWithNoRecordsSaysSo() {
        show(HomeCar.Own(daily))
        tile("Maintenance", "No records yet").assertExists()
    }

    @Test
    fun theLiveDataAndDriveHistoryTilesSayWhatTheyHold() {
        show(HomeCar.Own(daily))
        tile("Live data", "Watch readings now").assertExists()
        tile("Drive history", "Your recorded drives").assertExists()
    }

    @Test
    fun theMissingDetailsMarkerNamesTheGapsAndOpensTheDetailsForm() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("Missing").assertExists()
        compose.onNodeWithText("Make", substring = true).performClick()
        assertEquals(listOf<Route>(Route.EditDetails(CarId("Daily driver"), back = Route.Home)), went)
    }

    @Test
    fun withAnotherCarPickedHomeSaysItIsNotInTheGarageAndShowsNoTiles() {
        show(HomeCar.Another(CarCheck.Asking()))
        compose.onNodeWithText("Not in your garage. Otto saves nothing about it.").performClick()
        compose.onNodeWithText("About a car that's not yours").assertExists()
        compose.onNodeWithText("All clear").assertDoesNotExist()
        compose.onNodeWithText("Codes").assertDoesNotExist()
        assertEquals(emptyList<Route>(), went)
    }

    @Test
    fun aCheckedCarKeepsTheCallAboutItInReachWithoutScrolling() {
        show(HomeCar.Another(checked()))
        compose.onNodeWithText("About 2018 Honda Accord").assertIsDisplayed()
        compose.onNodeWithText("Call Otto").assertIsDisplayed().performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun aCheckedCarWithNoNameYetCallsAboutACarThatIsNotYours() {
        show(HomeCar.Another(checked(given = GuestVin.LookedUp(adVin, VinLookup.UnknownVin), record = ModelRecord.CarUnknown)))
        compose.onNodeWithText("About a car that's not yours").assertIsDisplayed()
    }

    @Test
    fun duringACallACheckedCarKeepsTheWayBackToTheCallInReach() {
        show(HomeCar.Another(checked()), callLive = true)
        compose.onNodeWithText("Return to call").assertIsDisplayed().performClick()
        compose.onNodeWithText("About 2018 Honda Accord").assertDoesNotExist()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun withNoCarHomePointsToAddACarAndTheCallNamesNoCar() {
        show(HomeCar.None)
        compose.onNodeWithText("About", substring = true).assertDoesNotExist()
        compose.onNodeWithText("No car yet").assertExists()
        compose.onNodeWithText("Pick Add a car at the top, or plug in an adapter and scan.").assertExists()
        compose.onNodeWithContentDescription("Car: Add a car. Choose a car").assertExists()
    }

    @Test
    fun thePickerListsEachCarAndPicksOne() {
        show(HomeCar.Own(daily))
        openPicker("Daily driver")
        compose.onNode(hasText("Daily driver") and isSelected()).assertExists()
        compose.onNodeWithText("Weekend truck").performClick()
        assertEquals(listOf("pick Weekend truck"), taps)
    }

    @Test
    fun thePickerOffersAnotherCarAndAddACarButNotTheGarage() {
        show(HomeCar.Own(daily))
        openPicker("Daily driver")
        compose.onNodeWithText("My garage").assertDoesNotExist()
        compose.onNodeWithText("Not my car").performClick()
        openPicker("Daily driver")
        compose.onNodeWithText("Add a car").performClick()
        assertEquals(listOf("another", "add car"), taps)
    }

    @Test
    fun duringACallThePickerCannotSwitchOrAddCars() {
        show(HomeCar.Own(daily), callLive = true)
        openPicker("Daily driver")
        compose.onNodeWithText("Weekend truck").assertIsNotEnabled()
        compose.onNodeWithText("Not my car").assertIsNotEnabled()
        compose.onNodeWithText("Add a car").assertIsNotEnabled()
    }

    @Test
    fun theGarageKeyOpensTheGarageAndTheGearOpensSettings() {
        show(HomeCar.Own(daily))
        compose.onNodeWithContentDescription("My garage").performClick()
        compose.onNodeWithContentDescription("Settings").performClick()
        assertEquals(listOf<Route>(Route.Garage, Route.Settings), went)
    }

    @Test
    fun homeLeavesTheAppearanceToSettings() {
        show(HomeCar.Own(daily))
        compose.onNodeWithContentDescription("Dark mode").assertDoesNotExist()
        compose.onNodeWithContentDescription("Light mode").assertDoesNotExist()
    }

    @Test
    fun theAdapterKeySaysWhetherTheAdapterIsConnectedAndOpensTheAdapterScreen() {
        val words = mapOf(
            AdapterLamp.NoAdapter to "No adapter",
            AdapterLamp.Waiting to "Adapter connecting",
            AdapterLamp.Connected to "Adapter connected",
            AdapterLamp.Stopped to "Adapter not connected",
        )
        var shown by mutableStateOf(AdapterLamp.NoAdapter)
        compose.setContent {
            OttoTheme {
                HomeScreen(listOf(daily), HomeCar.Own(daily), Units.UsCustomary, callLive = false, CarPicks({}, {}, {}), shown, ScanState.Idle, noCheckActions, rateAsk = null, onRate = { _, _ -> }, onBuildOfferClosed = {}, onCall = {}, onGo = { went += it }, onShown = {})
            }
        }
        words.forEach { (lamp, word) ->
            shown = lamp
            compose.onNodeWithContentDescription(word).performClick()
        }
        assertEquals(List<Route>(words.size) { Route.Adapter }, went)
    }
}
