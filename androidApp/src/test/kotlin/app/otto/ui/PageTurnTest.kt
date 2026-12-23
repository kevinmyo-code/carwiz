package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-mdpi")
class PageTurnTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val home = Route.Home
    private val codes = Route.Codes(CarId("Daily driver"))
    private var route by mutableStateOf<Route>(home)
    private val taps = mutableListOf<Route>()
    private val open = mutableListOf<Route>()

    @Before
    fun pauseTheClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun show(still: Boolean = false) {
        compose.setContent {
            CompositionLocalProvider(LocalReducedMotion provides still) {
                Box(Modifier.fillMaxSize().background(Color.White)) {
                    KeepsPlace(route, Modifier.fillMaxSize()) { shown, _ -> Page(shown) }
                }
            }
        }
        frames(1)
    }

    @Composable
    private fun Page(shown: Route) {
        DisposableEffect(shown) {
            open += shown
            onDispose { open -= shown }
        }
        var count by rememberSaveable { mutableIntStateOf(0) }
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.padding(top = if (shown == home) 100.dp else 400.dp).fillMaxWidth().height(200.dp).background(Color.Black).clickable {
                taps += shown
                count++
            }) { Text("${Route.saved(shown)} $count") }
        }
    }

    private fun turnTo(next: Route) = compose.runOnUiThread {
        route = next
        Snapshot.sendApplyNotifications()
    }

    private fun goTo(next: Route) {
        turnTo(next)
        frames(2)
    }

    private fun frames(count: Int) = repeat(count) { compose.mainClock.advanceTimeByFrame() }

    private fun pass(millis: Long) = compose.mainClock.advanceTimeBy(millis)

    private fun shadeAt(y: Int): Color = Color(compose.activity.screen("page-turn").getPixel(340, y))

    private fun left(text: String): Float = compose.onNodeWithText(text).fetchSemanticsNode().positionInRoot.x

    @Test
    fun theOldPageFadesWhileTheNewOneArrivesAndThenOnlyTheNewOneIsThere() {
        show()
        goTo(codes)
        pass(32)
        assertTrue(shadeAt(200) != Color.Black && shadeAt(200) != Color.White, "the old page is ${shadeAt(200)}")
        pass(300)
        assertEquals(Color.White, shadeAt(200))
        assertEquals(Color.Black, shadeAt(500))
        assertEquals(listOf<Route>(codes), open)
    }

    @Test
    fun aNewPageComesFromTheRightAndBackComesFromTheLeft() {
        show()
        goTo(codes)
        pass(80)
        assertTrue(left("codes:Daily driver 0") > 0)
        pass(300)
        assertEquals(0f, left("codes:Daily driver 0"))
        goTo(home)
        pass(80)
        assertTrue(left("home 0") < 0)
    }

    @Test
    fun aPageOnItsWayOutTakesNoTapsAndAScreenReaderDoesNotSeeIt() {
        show()
        goTo(codes)
        compose.onNodeWithText("home 0", substring = true).assertDoesNotExist()
        assertEquals(listOf<Route>(home, codes), open)
        compose.onRoot().performTouchInput { click(Offset(180f, 200f)) }
        assertEquals(emptyList(), taps)
        compose.onRoot().performTouchInput { click(Offset(180f, 500f)) }
        assertEquals(listOf<Route>(codes), taps)
    }

    @Test
    fun aFingerAlreadyDownOnThePageThatLeavesTapsNothing() {
        show()
        compose.onRoot().performTouchInput { down(Offset(180f, 200f)) }
        goTo(codes)
        compose.onRoot().performTouchInput { up() }
        frames(1)
        assertEquals(emptyList(), taps)
    }

    @Test
    fun turningBackHalfwayBringsTheFirstPageBackWithItsPlace() {
        show()
        compose.onNodeWithText("home 0").performClick()
        frames(2)
        goTo(codes)
        pass(32)
        goTo(home)
        assertNotEquals(Color.White, shadeAt(200))
        compose.onNodeWithText("home 1").assertIsDisplayed()
        pass(400)
        assertEquals(Color.Black, shadeAt(200))
        assertEquals(Color.White, shadeAt(500))
        assertEquals(listOf<Route>(home), open)
    }

    @Test
    fun goingBackAndForthFastEndsOnTheLastPageWithEachPageOnceAtMost() {
        show()
        repeat(12) { turn ->
            goTo(if (turn % 2 == 0) codes else home)
            pass(16L * turn)
            assertEquals(open.distinct(), open)
        }
        goTo(Route.Maintenance(codes.car))
        pass(500)
        assertEquals(listOf<Route>(Route.Maintenance(codes.car)), open)
        compose.onNodeWithText("maintenance:Daily driver 0").assertIsDisplayed()
    }

    @Test
    fun aPageWhoseCarIsDeletedLeavesAsItWas() {
        var shade by mutableStateOf(Color.Red)
        route = codes
        compose.setContent {
            KeepsPlace(route, Modifier.fillMaxSize()) { shown, leaving ->
                val seen = heldWhile(leaving, shade)
                Box(Modifier.fillMaxSize().background(if (shown == codes) seen else Color.Transparent))
            }
        }
        frames(1)
        compose.runOnUiThread { shade = Color.Blue }
        goTo(home)
        val leaving = shadeAt(200)
        assertTrue(leaving.red > 0.5f && leaving.blue < leaving.red, "the leaving page is $leaving")
    }

    @Test
    fun withAnimationsOffThePageChangesAtOnce() {
        show(still = true)
        turnTo(codes)
        frames(1)
        assertEquals(Color.White, shadeAt(200))
        assertEquals(Color.Black, shadeAt(500))
    }
}
