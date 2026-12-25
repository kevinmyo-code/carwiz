package app.otto.ui

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.content.IntentSender
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import app.otto.ble.DongleCompanion
import app.otto.garage.NearbyAdapter
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CompanionFirstTest {
    @get:Rule
    val compose = createComposeRule()

    private val dongle = NearbyAdapter("AA:BB:CC:DD:EE:FF", "OBDII")
    private val picked = mutableListOf<NearbyAdapter>()
    private val asks = mutableListOf<Pair<(IntentSender) -> Unit, () -> Unit>>()
    private val dialogs = DialogRegistry()
    private lateinit var pick: (NearbyAdapter) -> Unit

    private fun show(companion: DongleCompanion) {
        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry: ActivityResultRegistry = dialogs
        }
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                pick = rememberCompanionFirst(companion) { picked += it }
            }
        }
    }

    private val held = companion { onAsk, onSkip -> asks += onAsk to onSkip }

    private fun companion(asked: (onAsk: (IntentSender) -> Unit, onSkip: () -> Unit) -> Unit) = object : DongleCompanion {
        override fun ask(address: String, onAsk: (IntentSender) -> Unit, onSkip: () -> Unit) = asked(onAsk, onSkip)

        override fun keepOnly(addresses: Set<String>) = Unit
    }

    private fun sender(): IntentSender =
        PendingIntent.getActivity(ApplicationProvider.getApplicationContext(), 0, Intent(), PendingIntent.FLAG_IMMUTABLE).intentSender

    @Test
    fun aPickWithNoDialogRunsAtOnce() {
        show(companion { _, onSkip -> onSkip() })
        compose.runOnIdle { pick(dongle) }
        assertEquals(listOf(dongle), picked)
    }

    @Test
    fun aPickTheSystemAsksAboutRunsOnceWhenTheDialogCloses() {
        show(held)
        compose.runOnIdle { pick(dongle) }
        compose.runOnIdle { asks.single().first(sender()) }
        assertEquals(1, dialogs.launched.size)
        assertEquals(emptyList<NearbyAdapter>(), picked)
        compose.runOnIdle { dialogs.close(Activity.RESULT_CANCELED) }
        assertEquals(listOf(dongle), picked)
    }

    @Test
    fun aSecondTapWhileTheFirstIsAskedAboutIsDropped() {
        show(held)
        compose.runOnIdle {
            pick(dongle)
            pick(dongle)
        }
        assertEquals(1, asks.size)
        compose.runOnIdle { asks.single().second() }
        assertEquals(listOf(dongle), picked)
    }

    @Test
    fun aPickAfterTheFirstIsAnsweredIsAskedAgain() {
        show(held)
        compose.runOnIdle { pick(dongle) }
        compose.runOnIdle { asks.single().second() }
        compose.runOnIdle { pick(dongle) }
        assertEquals(2, asks.size)
    }

    private class DialogRegistry : ActivityResultRegistry() {
        val launched = mutableListOf<Int>()

        override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
            launched += requestCode
        }

        fun close(result: Int) {
            dispatchResult(launched.last(), result, null)
        }
    }
}
