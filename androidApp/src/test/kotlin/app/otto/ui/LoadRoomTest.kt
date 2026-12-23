package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import app.otto.voice.PastCall
import app.otto.voice.PastCalls
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-mdpi")
class LoadRoomTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val kept = PastCalls.Kept(listOf(PastCall(Instant.parse("2026-12-12T09:00:00Z"), "Daily driver", 84.seconds, emptyList())))
    private var calls by mutableStateOf<PastCalls>(PastCalls.Loading)

    @Before
    fun pauseTheClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun show(still: Boolean = false) {
        compose.setContent {
            OttoTheme {
                CompositionLocalProvider(LocalReducedMotion provides still) {
                    PastCallsScreen(calls, synced = false, onOpen = {}, onDeleteAll = {}, onBack = {}, Modifier.fillMaxSize().background(OttoTheme.colors.page))
                }
            }
        }
        compose.frames(2)
    }

    private fun load() = compose.change { calls = kept }

    private fun placeholder() = compose.onNodeWithTag(WAITING_ROWS)

    private fun blockShade(): Color = Color(compose.activity.screen("load-room").getPixel(180, 140))

    @Test
    fun aFastLoadShowsNoPlaceholderAndItsContentFadesIn() {
        show()
        compose.pass(200)
        placeholder().assertDoesNotExist()
        load()
        compose.pass(48)
        assertNotEquals(OttoColors.Light.card, blockShade())
        compose.pass(1_000)
        assertEquals(OttoColors.Light.card, blockShade())
        placeholder().assertDoesNotExist()
        compose.onNodeWithText("Daily driver", substring = true).assertExists()
    }

    @Test
    fun aSlowLoadShowsThePlaceholderAfter300MsUntilTheContentIsThere() {
        show()
        compose.pass(240)
        placeholder().assertDoesNotExist()
        compose.pass(100)
        placeholder().assertExists()
        compose.pass(3_000)
        placeholder().assertExists()
        load()
        compose.onNodeWithText("Daily driver", substring = true).assertExists()
        compose.pass(300)
        placeholder().assertDoesNotExist()
        assertEquals(OttoColors.Light.card, blockShade())
    }

    @Test
    fun thePlaceholderBreathes() {
        show()
        compose.pass(700)
        val before = image()
        compose.pass(500)
        assertNotEquals(before, image())
    }

    @Test
    fun contentThatIsThereWhenTheScreenOpensDoesNotFade() {
        calls = kept
        show()
        assertEquals(OttoColors.Light.card, blockShade())
    }

    @Test
    fun withAnimationsOffThePlaceholderHoldsStillAndTheContentReplacesIt() {
        show(still = true)
        compose.pass(400)
        placeholder().assertExists()
        val before = image()
        compose.pass(500)
        assertEquals(before, image())
        load()
        placeholder().assertDoesNotExist()
        assertEquals(OttoColors.Light.card, blockShade())
    }

    private fun image(): List<Int> = compose.activity.screen("load-room").run { IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }.asList() }
}
