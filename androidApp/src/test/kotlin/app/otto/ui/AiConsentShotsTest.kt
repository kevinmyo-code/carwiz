package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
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
@Config(qualifiers = "w320dp-h568dp-xhdpi")
class AiConsentShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val answers = mutableListOf<String>()

    private fun show(dark: Boolean) = compose.setContent {
        OttoTheme(dark) {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                Box(Modifier.fillMaxSize().background(OttoTheme.colors.page))
                AiConsentSheet(onAgree = { answers += "agree" }, onNotNow = { answers += "not now" })
            }
        }
    }

    @Test
    fun theSheetInLight() {
        show(dark = false)
        compose.activity.screenWithSheet("agree-light").assertShows(OttoColors.Light.card)
    }

    @Test
    fun theSheetInDark() {
        show(dark = true)
        compose.activity.screenWithSheet("agree-dark").assertShows(OttoColors.Dark.card)
    }

    @Test
    fun theSheetNamesEveryCompany() {
        show(dark = false)
        listOf("Cartesia: your voice during a call", "Anthropic, which runs Claude", "Amazon Bedrock, which also runs Claude", "what you and Otto said in this call", "Claude may search the web").forEach {
            compose.onNodeWithText(it, substring = true).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun theSheetSaysHelpImproveOttoIsOnAndWhereToTurnItOff() {
        show(dark = false)
        compose.onNodeWithText("Unless you turn off Help improve Otto in Settings, we get call text, car data, and logs.").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h728dp-xhdpi")
    fun thePrivacyPolicyIsInSightOnACommonPhone() {
        show(dark = false)
        compose.activity.screenWithSheet("agree-common-phone")
        val link = compose.onNodeWithText("Privacy policy").getUnclippedBoundsInRoot()
        val buttons = compose.onNodeWithText("Agree and continue").getUnclippedBoundsInRoot()
        assertTrue(link.bottom <= buttons.top, "the link ends at ${link.bottom}, the buttons start at ${buttons.top}")
    }

    @Test
    fun notNowIsInReachAndOnlyDeclines() {
        show(dark = false)
        compose.onNodeWithText("Not now").assertIsDisplayed().performClick()
        assertEquals(listOf("not now"), answers)
    }

    @Test
    fun agreeIsInReachAndOnlyAgrees() {
        show(dark = false)
        compose.onNodeWithText("Agree and continue").assertIsDisplayed().performClick()
        assertEquals(listOf("agree"), answers)
    }

    @Test
    @Config(fontScale = 2f)
    fun agreeBreaksNoWordAtTheLargestText() {
        show(dark = false)
        compose.activity.screenWithSheet("agree-largest-text")
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("Agree and continue", useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val shown = layouts.single()
        val lines = List(shown.lineCount) { shown.layoutInput.text.text.substring(shown.getLineStart(it), shown.getLineEnd(it)).trim() }
        assertEquals(listOf("Agree", "and", "continue"), lines.flatMap { it.split(" ") })
    }
}
