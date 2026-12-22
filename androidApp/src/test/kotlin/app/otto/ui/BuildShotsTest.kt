package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.AdapterLamp
import app.otto.garage.ScanState
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoTheme
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BuildShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val truck = builtTruck()

    private fun show(dark: Boolean, screen: @Composable (Modifier) -> Unit) = compose.setContent {
        OttoTheme(dark) {
            CompositionLocalProvider(LocalReducedMotion provides true) { screen(Modifier.fillMaxSize().background(OttoTheme.colors.page)) }
        }
    }

    private fun offer(name: String, dark: Boolean) {
        show(dark) { page ->
            HomeScreen(
                cars = listOf(truck),
                car = HomeCar.Own(truck),
                units = Units.UsCustomary,
                callLive = false,
                picks = CarPicks(onPick = {}, onAnotherCar = {}, onAddCar = {}),
                adapter = AdapterLamp.Connected,
                scan = ScanState.Idle,
                checkActions = noCheckActions,
                rateAsk = null,
                onRate = { _, _ -> },
                onBuildOfferClosed = {},
                onCall = {},
                onGo = {},
                onShown = {},
                modifier = page,
            )
        }
        compose.onNodeWithContentDescription("Close").performScrollTo().assertIsDisplayed().assertWidthIsAtLeast(OttoSize.touch).assertHeightIsAtLeast(OttoSize.touch)
        compose.onNodeWithText("Built in Dearborn, Michigan. Call him to hear the rest.").performScrollTo().assertIsDisplayed()
        compose.activity.screen(name)
    }

    private fun card(name: String, dark: Boolean) {
        show(dark) { page ->
            CarDashboard(
                car = truck,
                openIssues = emptyList(),
                photo = null,
                photoActions = CarPhotoActions({}, {}, {}, {}),
                units = Units.UsCustomary,
                scan = ScanState.Idle,
                scanActions = ScanActions({}, {}, {}, {}, {}),
                picked = true,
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
                onDriveHistory = {},
                onHealthHistory = {},
                onGuides = {},
                onCheck = {},
                onEditDetails = {},
                onOpenCode = {},
                onCodes = {},
                onShareScan = {},
                modifier = page,
            )
        }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("How it was built"))
        compose.onNodeWithText("Not in the VIN").performScrollTo().assertIsDisplayed()
        compose.activity.screen(name)
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun homeOffersTheFactsInLight() = offer("home-build-offer-light", dark = false)

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun homeOffersTheFactsInDark() = offer("home-build-offer-dark", dark = true)

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
    fun theOfferCanBeClosedAtTheLargestTextOnASmallPhone() = offer("home-build-offer-large-light", dark = false)

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun theCarShowsHowItWasBuiltInLight() = card("car-build-light", dark = false)

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun theCarShowsHowItWasBuiltInDark() = card("car-build-dark", dark = true)

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
    fun theCarShowsHowItWasBuiltAtTheLargestTextOnASmallPhone() = card("car-build-large-light", dark = false)
}
