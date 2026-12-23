package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.AndroidComposeTestRule

typealias ScreenRule = AndroidComposeTestRule<*, out ComponentActivity>

fun ScreenRule.frames(count: Int) = repeat(count) { mainClock.advanceTimeByFrame() }

fun ScreenRule.pass(millis: Long) = mainClock.advanceTimeBy(millis)

fun ScreenRule.change(what: () -> Unit) {
    runOnUiThread {
        what()
        Snapshot.sendApplyNotifications()
    }
    frames(2)
}
