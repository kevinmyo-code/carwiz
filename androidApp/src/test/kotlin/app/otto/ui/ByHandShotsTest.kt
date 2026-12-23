package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import app.otto.model.CarId
import app.otto.model.UserName
import app.otto.theme.OttoTheme
import app.otto.voice.HandMemory
import app.otto.voice.MemoryId
import app.otto.voice.MemoryShelf
import app.otto.voice.MemoryStore
import app.otto.voice.ProfileChoice
import app.otto.voice.ProfileSlot
import app.otto.voice.ProfileTrait
import app.otto.voice.Remembered
import app.otto.voice.RepairBudget
import app.otto.voice.TextRefusal
import kotlin.test.Test
import kotlin.time.Instant
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w360dp-h780dp-xhdpi")
class ByHandShotsTest(private val look: String, private val dark: Boolean, private val textScale: Float) {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setTextSize() = RuntimeEnvironment.setFontScale(textScale)

    private val at = Instant.parse("2026-12-12T09:00:00Z")
    private val store = MemoryStore(
        memories = listOf(Remembered.AboutUser(MemoryId("u1"), "Drives the highway to work", at, setOf(at))),
        notes = emptyList(),
        ledger = emptyMap(),
        profile = mapOf(ProfileSlot.Tools to ProfileTrait(ProfileChoice.HandTools, at), ProfileSlot.RepairBudget to ProfileTrait(RepairBudget(500), at)),
    )

    private fun show() = compose.setContent {
        CompositionLocalProvider(LocalReducedMotion provides true) {
            OttoTheme(dark) {
                MemoryScreen(
                    MemoryShelf.Kept(store),
                    remembers = true,
                    synced = false,
                    carNames = mapOf(CarId("gti") to "GTI", CarId("truck") to "Truck"),
                    byHand = MemoryByHand(UserName.Known("Kim"), {}, { _, _, then -> then(HandMemory.Refused(TextRefusal.LongNumber)) }, { _, _ -> }, {}),
                    failed = false,
                    onForget = {},
                    onForgetEverything = {},
                    onBack = {},
                    modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
                )
            }
        }
    }

    private fun sheet(name: String, row: String, then: () -> Unit = {}) {
        show()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(row))
        compose.onNodeWithText(row).performClick()
        then()
        compose.waitForIdle()
        compose.activity.screenWithSheet("$name-$look")
    }

    @Test @Config(qualifiers = "en-rGB-w360dp-h1000dp-xhdpi")
    fun aboutYou() {
        show()
        compose.activity.screen("memory-about-you-$look")
    }

    @Test fun toolsSheet() = sheet("memory-tools-sheet", "Tools")

    @Test fun shopSheet() = sheet("memory-shop-sheet", "Your shop")

    @Test fun rememberSheet() = sheet("memory-remember-sheet", "Add something to remember") {
        compose.onNode(hasSetTextAction()).performTextReplacement("Call me on 555 123 4567 8901")
        compose.onNodeWithText("Save").performClick()
    }

    private companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun looks() = listOf(arrayOf<Any>("light", false, 1f), arrayOf<Any>("dark", true, 1f), arrayOf<Any>("large-text", false, 2f))
    }
}
