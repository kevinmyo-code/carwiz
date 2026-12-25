package app.otto.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h4000dp")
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

    private fun show(car: HomeCar, cars: List<SavedCar> = listOf(daily, truck), notMine: HomeCar.Another? = car as? HomeCar.Another, callLive: Boolean = false, rateAsk: RateAsk? = null, otherCar: SavedCar? = null) = compose.setContent {
        OttoTheme {
            HomeScreen(
                cars = cars,
                car = car,
                notMine = notMine,
                units = Units.UsCustomary,
                callLive = callLive,
                adapter = AdapterLamp.NoAdapter,
                scan = ScanState.Idle,
                checkActions = noCheckActions,
                otherCar = otherCar,
                rateAsk = rateAsk,
                onRate = { ask, rating -> rated += ask to rating },
                onBuildOfferClosed = { taps += "offer closed ${it.value}" },
                onCall = { taps += "call" },
                onGo = { went += it },
                onShown = {},
                ownCar = { own, asks, body -> OwnCarShown(own, body, callLive = callLive, onGo = { went += it }, asks = asks) },
            )
        }
    }

    private fun scrollTo(node: SemanticsMatcher) = compose.onNode(hasScrollToNodeAction()).performScrollToNode(node)

    private fun name(car: String) = compose.onNode(hasText(car) and isSelectable())

    private fun tile(name: String, line: String) = compose.onNode(hasText(name) and hasText(line))

    private fun serviced(item: ServiceItem, daysAgo: Int): SavedCar {
        val day = Clock.System.todayIn(TimeZone.currentSystemDefault()).minus(DatePeriod(days = daysAgo))
        return daily.copy(maintenance = MaintenanceLog(listOf(ServiceEntry(ServiceWork.Listed(item), DoneWhen.On(day), null, EntrySource.App))))
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun theCallPillCallsOttoAboutTheShownCar() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("About Daily driver").assertExists()
        compose.onNodeWithText("Call Otto").assertIsDisplayed().performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun duringACallTheCallPillReturnsToIt() {
        show(HomeCar.Own(daily), callLive = true)
        compose.onNodeWithText("Return to call").assertIsDisplayed().performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun theThumbsAndTheCloseKeyEachRateTheCall() {
        show(HomeCar.Own(daily), rateAsk = howItWent)
        compose.onNodeWithText("Rate this call").assertExists()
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
    fun theCarOnTheAdapterIsOfferedWhileAnotherIsPicked() {
        show(HomeCar.Own(daily), otherCar = truck)
        compose.onNodeWithText("Adapter in Weekend truck").assertExists()
        compose.onNodeWithText("Switch").performClick()
        assertEquals(listOf<Route>(Route.Car(truck.id)), went)
    }

    @Test
    fun duringACallHomeAsksForNoRating() {
        show(HomeCar.Own(daily), callLive = true, rateAsk = howItWent)
        compose.onNodeWithText("Rate this call").assertDoesNotExist()
        compose.onNodeWithContentDescription("Thumbs up").assertDoesNotExist()
    }

    @Test
    fun withNoCallToRateHomeAsksForNoRating() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("Rate this call").assertDoesNotExist()
        compose.onNodeWithText("What went wrong?").assertDoesNotExist()
    }

    @Test
    fun aScannedCarWithFactsNotYetToldOffersThemUntilClosed() {
        show(HomeCar.Own(builtTruck()))
        compose.onNodeWithText("Factory specs for your F-150").assertExists()
        compose.onNodeWithText("Built in Dearborn, Michigan. Call Otto for more.").assertExists()
        compose.onNodeWithContentDescription("Close").performScrollTo().performClick()
        assertEquals(listOf("offer closed Weekend truck"), taps)
    }

    @Test
    fun aCarWithNoKnownPlantOffersItsPower() {
        show(HomeCar.Own(builtTruck(Build(horsepower = 365))))
        compose.onNodeWithText("365 hp when new. Call Otto for more.").assertExists()
    }

    @Test
    fun theRatingComesBeforeTheOffer() {
        show(HomeCar.Own(builtTruck()), rateAsk = howItWent)
        compose.onNodeWithText("Rate this call").assertExists()
        compose.onNodeWithText("Factory specs for your F-150").assertDoesNotExist()
    }

    @Test
    fun duringACallHomeOffersNothing() {
        show(HomeCar.Own(builtTruck()), callLive = true)
        compose.onNodeWithText("Factory specs for your F-150").assertDoesNotExist()
    }

    @Test
    fun factsAlreadyToldAreNotOfferedAgain() {
        show(HomeCar.Own(builtTruck().copy(buildFactsToldAt = Clock.System.now())))
        compose.onNodeWithText("Factory specs for your F-150").assertDoesNotExist()
    }

    @Test
    fun homeLeavesPastCallsToSettings() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("Past calls").assertDoesNotExist()
    }

    @Test
    fun aCarInTroubleShowsItsHealthItsLastScanAndItsOdometer() {
        show(HomeCar.Own(corolla))
        compose.onNodeWithText("Engine light on").assertExists()
        compose.onNodeWithText("Scanned", substring = true).assertExists()
        compose.onNode(hasText("Scanned", substring = true) and hasText("84,210 mi", substring = true)).assertExists()
    }

    @Test
    fun theStatusBlockOpensNothing() {
        show(HomeCar.Own(corolla))
        compose.onNodeWithText("Engine light on").performClick()
        assertEquals(emptyList<Route>(), went)
    }

    @Test
    fun eachTileOpensItsPageAndBackLeadsToTheCar() {
        show(HomeCar.Own(corolla))
        listOf("Codes", "Maintenance", "Live data", "Drive history").forEach {
            scrollTo(hasText(it) and hasClickAction())
            compose.onNode(hasText(it) and hasClickAction()).performClick()
        }
        val id = CarId("Mum's Corolla")
        assertEquals(listOf(Route.Codes(id), Route.Maintenance(id), Route.LiveData(id), Route.DriveHistory(id)), went)
        assertEquals(List<Route?>(4) { Route.Car(id) }, went.map { it.back })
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
        compose.onAllNodesWithText("12,000 mi").onFirst().assertExists()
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
        tile("Live data", "Real-time readings").assertExists()
        tile("Drive history", "Recorded drives").assertExists()
    }

    @Test
    fun theMissingDetailsMarkerNamesTheGapsAndOpensTheDetailsForm() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("Missing").assertExists()
        compose.onNodeWithText("Make", substring = true).performClick()
        assertEquals(listOf<Route>(Route.EditDetails(CarId("Daily driver"))), went)
    }

    @Test
    fun withAnotherCarPickedHomeSaysItIsNotInTheGarageAndShowsNoTiles() {
        show(HomeCar.Another(CarCheck.Asking()))
        compose.onNodeWithText("Not in your garage. Nothing is saved.").performClick()
        compose.onNodeWithText("About another car").assertExists()
        compose.onNodeWithText("All clear").assertDoesNotExist()
        compose.onNodeWithText("Codes").assertDoesNotExist()
        assertEquals(emptyList<Route>(), went)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun aCheckedCarKeepsTheCallAboutItInReachWithoutScrolling() {
        show(HomeCar.Another(checked()))
        compose.onNodeWithText("About 2018 Honda Accord").assertIsDisplayed()
        compose.onNodeWithText("Call Otto").assertIsDisplayed().performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun aCheckedCarWithNoNameYetCallsAboutACarThatIsNotYours() {
        show(HomeCar.Another(checked(given = GuestVin.LookedUp(adVin, VinLookup.UnknownVin), record = ModelRecord.CarUnknown)))
        compose.onNodeWithText("About another car").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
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
        compose.onNodeWithText("Tap + to add one, or scan with an adapter.").assertExists()
        compose.onNodeWithContentDescription("Add car").performClick()
        assertEquals(listOf<Route>(Route.AddCar), went)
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
                HomeScreen(
                    cars = listOf(daily),
                    car = HomeCar.Own(daily),
                    notMine = null,
                    units = Units.UsCustomary,
                    callLive = false,
                    adapter = shown,
                    scan = ScanState.Idle,
                    checkActions = noCheckActions,
                    rateAsk = null,
                    onRate = { _, _ -> },
                    onBuildOfferClosed = {},
                    onCall = {},
                    onGo = { went += it },
                    onShown = {},
                    ownCar = ownCarShown,
                )
            }
        }
        words.forEach { (lamp, word) ->
            shown = lamp
            compose.onNodeWithContentDescription(word).performClick()
        }
        assertEquals(List<Route>(words.size) { Route.Adapter() }, went)
    }

    @Test
    fun withOneCarHomeShowsOnlyItsNameAndNothingToPick() {
        show(HomeCar.Own(daily), cars = listOf(daily))
        compose.onNodeWithText("Daily driver").assertExists()
        compose.onNode(isSelectable()).assertDoesNotExist()
        compose.onNodeWithContentDescription("Add car").assertDoesNotExist()
    }

    @Test
    fun withMoreCarsTheirNamesSwitchBetweenThem() {
        show(HomeCar.Own(daily))
        name("Daily driver").assertIsSelected()
        name("Weekend truck").assertIsNotSelected().performClick()
        assertEquals(listOf<Route>(Route.Car(CarId("Weekend truck"))), went)
    }

    @Test
    fun aCarThatIsNotMineTakesAPlaceAmongTheNames() {
        show(HomeCar.Another(CarCheck.Asking()), cars = listOf(daily))
        name("Other car").assertIsSelected()
        name("Daily driver").performClick()
        assertEquals(listOf<Route>(Route.Car(CarId("Daily driver"))), went)
    }

    @Test
    fun duringACallTheNamesStillShowOtherCarsButNoCarCanBeAdded() {
        show(HomeCar.Own(daily), callLive = true)
        name("Weekend truck").performClick()
        compose.onNodeWithContentDescription("Add car").assertIsNotEnabled()
        assertEquals(listOf<Route>(Route.Car(CarId("Weekend truck"))), went)
    }

    @Test
    fun theGearOpensSettingsAndNoGarageIsLeft() {
        show(HomeCar.Own(daily))
        compose.onNodeWithContentDescription("My garage").assertDoesNotExist()
        compose.onNodeWithContentDescription("Settings").performClick()
        assertEquals(listOf<Route>(Route.Settings), went)
    }
}
