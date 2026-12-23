package app.otto.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import app.otto.garage.CarSide
import app.otto.garage.model3d.BuildFailure
import app.otto.garage.model3d.BuildStop
import app.otto.garage.model3d.CarBuildProgress
import app.otto.garage.walk.CarWalk
import app.otto.garage.walk.WalkHint
import app.otto.garage.walk.WalkPhase
import app.otto.garage.walk.WalkRing
import app.otto.garage.walk.WalkTrouble
import app.otto.garage.walk.WalkWay
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import app.otto.walk.FakeWalkCamera
import app.otto.walk.PICTURE
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class CarWalkShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun walkOf(ring: WalkRing, slots: Iterable<Int>, before: CarWalk = CarWalk()) = slots.fold(before) { walk, slot -> walk.with(ring, slot) }

    private val halfALap = walkOf(WalkRing.Low, 0..14)
    private val allRound = WalkRing.entries.fold(CarWalk()) { walk, ring -> walkOf(ring, 0..35, walk) }
    private val someMissing = walkOf(WalkRing.Low, 0..35, walkOf(WalkRing.Eye, 0..23))

    private fun shot(name: String, phase: WalkPhase, walk: CarWalk = CarWalk(), badPhotos: CarBuildProgress? = null, bearing: Double? = null, dark: Boolean = false): Bitmap {
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) { Page(phase, walk, badPhotos, bearing) }
            }
        }
        return compose.activity.screen(name)
    }

    @Composable
    private fun Page(phase: WalkPhase, walk: CarWalk, badPhotos: CarBuildProgress?, bearing: Double?) = Box(Modifier.fillMaxSize().background(OttoTheme.colors.page)) {
        CarWalkScreen("Daily driver", phase, walk, badPhotos, { bearing }, { FakeWalkCamera().Picture(it) }, CarWalkActions({}, {}, {}, {}, {}, {}, {}, {}), Modifier.fillMaxSize())
    }

    private fun assertTheWalkFits(hint: String) {
        compose.onNodeWithText(hint).assertIsDisplayed()
        compose.onNodeWithTag(PICTURE).assertIsDisplayed()
        compose.onNodeWithText("Finish").assertIsDisplayed()
    }

    @Test
    fun theIntro() = shot("walk-intro-light", WalkPhase.Resting(trouble = null)).assertCorner(OttoColors.Light.page)

    @Test
    fun theIntroInDark() = shot("walk-intro-dark", WalkPhase.Resting(WalkTrouble.CameraRefused), dark = true).assertCorner(OttoColors.Dark.page)

    @Test
    fun standingInFront() {
        shot("walk-in-front-light", WalkPhase.InFront(WalkRing.Low))
        assertTheWalkFits("Stand in front of the car")
        compose.onNodeWithText("I'm in front").assertIsDisplayed()
    }

    @Test
    fun walking() {
        shot("walk-walking-light", WalkPhase.Walking(WalkRing.Low, WalkHint.KeepWalking), halfALap, bearing = 145.0)
        assertTheWalkFits("Keep walking")
    }

    @Test
    fun walkingToAGapInDark() {
        shot("walk-gap-dark", WalkPhase.Walking(WalkRing.Low, WalkHint.WalkToGap(CarSide.Passenger, WalkWay.Right)), halfALap, bearing = 200.0, dark = true)
        assertTheWalkFits("Go right to the passenger side")
    }

    @Test
    fun betweenLaps() {
        shot("walk-lap-done-light", WalkPhase.LapDone(WalkRing.Low, WalkRing.Eye), walkOf(WalkRing.Low, 0..35))
        assertTheWalkFits("Lap 1 is done")
    }

    @Test
    @Config(qualifiers = "w780dp-h360dp-xhdpi")
    fun walkingWithThePhoneSideways() {
        shot("walk-sideways-light", WalkPhase.Walking(WalkRing.High, WalkHint.TiltDown), walkOf(WalkRing.High, 0..14), bearing = 145.0)
        assertTheWalkFits("Tilt the phone down")
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
    fun walkingOnASmallPhoneWithLargeText() {
        shot("walk-large-text-light", WalkPhase.Walking(WalkRing.High, WalkHint.WalkToGap(CarSide.Passenger, WalkWay.Right)), halfALap, bearing = 145.0)
        compose.onNodeWithText("Go right to the passenger side").assertIsDisplayed()
        compose.onNodeWithTag(PICTURE).assertIsDisplayed()
        compose.onNodeWithText("Finish").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theReportOfAWholeWalk() = shot("walk-all-light", WalkPhase.Resting(trouble = null), allRound).assertCorner(OttoColors.Light.page)

    @Test
    fun theReportOfAWalkThatMadeNoCar() {
        shot("walk-bad-photos-light", WalkPhase.Resting(trouble = null), allRound, badPhotos = CarBuildProgress.Stopped(BuildStop.Failed(BuildFailure.TooFewPhotosPlaced)))
        compose.onNodeWithText("The photos didn't fit together. Walk again, slower or in better light.").assertIsDisplayed()
        compose.onNodeWithText("Start over").assertIsDisplayed()
    }

    @Test
    fun theReportWithGaps() = shot("walk-gaps-dark", WalkPhase.Resting(trouble = null), someMissing, dark = true).assertCorner(OttoColors.Dark.page)
}
