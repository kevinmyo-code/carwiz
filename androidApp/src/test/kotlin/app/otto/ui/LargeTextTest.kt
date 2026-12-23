package app.otto.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpRect
import app.otto.garage.AdapterLamp
import app.otto.garage.ScanState
import app.otto.model.Units
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h614dp-xhdpi")
class LargeTextTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val corolla = car("Mum's Corolla", reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true)).copy(vin = corollaVin).drivenTo(84_210)

    private fun show(textScale: Float, screen: @Composable () -> Unit) = compose.setContent {
        DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(textScale)) {
            OttoTheme { CompositionLocalProvider(LocalReducedMotion provides true) { screen() } }
        }
    }

    private fun showHome(textScale: Float) = show(textScale) {
        HomeScreen(
            cars = listOf(corolla),
            car = HomeCar.Own(corolla),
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
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }

    private fun bounds(text: String): DpRect = compose.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()

    private fun Bitmap.assertDialStopsAboveTheWords() {
        val density = compose.activity.resources.displayMetrics.density
        val words = bounds("Call Otto")
        val strip = ((words.top.value - 4) * density).toInt()
        val across = (words.left.value * density).toInt()..(words.right.value * density).toInt()
        assertEquals(setOf(OttoColors.Light.call.toArgb()), across.map { getPixel(it, strip) }.toSet())
    }

    @Test
    fun theDialStaysClearOfTheWordsOnASmallPhone() {
        showHome(textScale = 1f)
        compose.onNodeWithText("Call Otto", useUnmergedTree = true).performScrollTo()
        compose.activity.screen("large-text-home-1.0").assertDialStopsAboveTheWords()
    }

    @Test
    fun theDialStaysClearOfTheWordsInLargeText() {
        showHome(textScale = 2f)
        compose.activity.screen("large-text-home-2.0-top")
        compose.onNodeWithText("Call Otto", useUnmergedTree = true).performScrollTo()
        compose.activity.screen("large-text-home-2.0").assertDialStopsAboveTheWords()
    }

    @Test
    fun homeTilesPairUpInNormalText() {
        showHome(textScale = 1.2f)
        compose.activity.screen("large-text-home-1.2")
        assertEquals(bounds("Codes").top, bounds("Maintenance").top)
    }

    @Test
    fun homeTilesStackInLargeText() {
        showHome(textScale = 2f)
        assertTrue(bounds("Maintenance").top > bounds("Codes").bottom)
    }

    @Test
    fun fuelsStackInLargeText() {
        show(2f) { SegmentedChoice(listOf("Gasoline", "Diesel", "Hybrid", "Electric"), "Hybrid", word = { it }, onPick = {}, Modifier) }
        compose.activity.screen("large-text-fuels")
        assertTrue(bounds("Diesel").top >= bounds("Gasoline").bottom)
    }

    @Test
    fun aBlocksNoteDropsBelowAHeadItCannotSitBeside() {
        show(2f) { Block(head = "Otto's take", note = "Tap to call Otto about it") {} }
        compose.activity.screen("large-text-block-head")
        assertTrue(bounds("Tap to call Otto about it").top >= bounds("Otto's take").bottom)
    }

    @Test
    fun serviceIntervalFieldsStackInLargeText() {
        show(2f) { ServiceIntervalsScreen(car("GTI"), Units.UsCustomary, onSave = {}, onBack = {}) }
        compose.activity.screen("large-text-intervals")
        fun first(label: String) = compose.onAllNodes(hasSetTextAction() and hasText(label))[0].getUnclippedBoundsInRoot()
        assertTrue(first("Or every").top >= first("Every").bottom)
    }

    @Test
    fun aMonitorsStateStaysOnOneLine() {
        show(2f) { ReadingsSection(corolla.scans.last().reads) }
        compose.activity.screen("large-text-readings")
        val state = compose.onNodeWithText("Ready", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(state.right - state.left > state.bottom - state.top)
    }

    @Test
    fun aCodesTagsDropBelowACodeTheyCannotSitBeside() {
        show(2f) { CodesSection(reads(stored = codes("P0171"), pending = codes("P0171"), permanent = codes("P0171")), make = null, onOpen = {}) }
        compose.activity.screen("large-text-code")
        assertTrue(bounds("Permanent").top >= bounds("P0171").bottom)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun theFirstRunLabelLeavesTheSettingsKeyWhole() {
        show(2f) { FirstRunScreen(onCall = {}, onChat = {}, onGarage = {}, onSettings = {}, Modifier.fillMaxSize().background(OttoTheme.colors.page)) }
        compose.activity.screen("large-text-first-run")
        val key = compose.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        assertEquals(key.bottom - key.top, key.right - key.left)
    }

    @Test
    fun callKeyLabelsStayOneSizeOnOneLine() {
        show(2f) {
            Row(Modifier.background(OttoTheme.colors.callPage)) {
                KEY_LABELS.forEach { CallKey(it, OttoIcons.Speaker, onClick = {}, Modifier.weight(1f)) }
            }
        }
        compose.activity.screen("large-text-call-keys")
        assertEquals(1, KEY_LABELS.map { bounds(it).run { bottom - top } }.toSet().size)
    }

    private companion object {
        val KEY_LABELS = listOf("Mute", "Speaker", "Chat", "Photo", "App")
    }
}
