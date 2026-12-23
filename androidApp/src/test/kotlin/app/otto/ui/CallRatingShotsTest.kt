package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.AdapterLamp
import app.otto.garage.ScanState
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoTheme
import app.otto.voice.RateAsk
import app.otto.voice.RateQuestion
import kotlin.test.Test
import kotlin.time.Instant
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
class CallRatingShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val daily = car("Daily driver", reads()).drivenTo(12_480)

    private fun show(question: RateQuestion, dark: Boolean) = compose.setContent {
        OttoTheme(dark) {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                HomeScreen(
                    cars = listOf(daily),
                    car = HomeCar.Own(daily),
                    notMine = null,
                    units = Units.UsCustomary,
                    callLive = false,
                    adapter = AdapterLamp.Connected,
                    scan = ScanState.Idle,
                    checkActions = noCheckActions,
                    rateAsk = RateAsk(Instant.parse("2026-12-12T09:00:00Z"), question),
                    onRate = { _, _ -> },
                    onBuildOfferClosed = {},
                    onCall = {},
                    onGo = {},
                    onShown = {},
                    modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
                    ownCar = ownCarShown,
                )
            }
        }
    }

    private fun scrollTo(ask: String) = compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(ask))

    private fun SemanticsNodeInteraction.assertTouchable() = performScrollTo().assertIsDisplayed().assertWidthIsAtLeast(OttoSize.touch).assertHeightIsAtLeast(OttoSize.touch)

    private fun howItWent(name: String, dark: Boolean) {
        show(RateQuestion.HowItWent, dark)
        scrollTo("How did Otto do?")
        listOf("Thumbs up", "Thumbs down", "Close").forEach {
            compose.onNode(hasClickAction() and (hasContentDescription(it) or hasAnyDescendant(hasContentDescription(it)))).assertTouchable()
        }
        compose.onNodeWithText("How did Otto do?").performScrollTo().assertIsDisplayed()
        compose.activity.screen(name)
    }

    private fun whatWentWrong(name: String, dark: Boolean) {
        show(RateQuestion.WhatWentWrong, dark)
        scrollTo("What went wrong?")
        listOf("Misheard me", "Wrong diagnosis", "Too slow", "Something else").forEach { compose.onNode(hasClickAction() and hasText(it)).assertTouchable() }
        compose.activity.screen(name)
    }

    @Test
    fun theThumbsCanBeTappedAtTheLargestTextOnASmallPhoneInLight() = howItWent("home-rate-call-large-light", dark = false)

    @Test
    fun theThumbsCanBeTappedAtTheLargestTextOnASmallPhoneInDark() = howItWent("home-rate-call-large-dark", dark = true)

    @Test
    fun theReasonsCanBeTappedAtTheLargestTextOnASmallPhoneInLight() = whatWentWrong("home-rate-call-why-large-light", dark = false)

    @Test
    fun theReasonsCanBeTappedAtTheLargestTextOnASmallPhoneInDark() = whatWentWrong("home-rate-call-why-large-dark", dark = true)
}
