package app.otto

import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
class FirstScreenWarmUpTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun aNewInstallWithNoCarAsksTheServerWhenItsFirstScreenOpens() {
        Robolectric.buildActivity(MainActivity::class.java).setup()
        compose.waitUntil(ASKS_WITHIN_MILLIS) { ShadowLog.getLogs().any { it.msg.startsWith("speech_warm") } }
        compose.onNodeWithText("Set up your first car").assertExists()
    }

    private companion object {
        const val ASKS_WITHIN_MILLIS = 10_000L
    }
}
