package app.otto.ui

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import app.otto.car3d.Car3dStage
import org.robolectric.Shadows.shadowOf

fun Activity.webViews(within: View = window.decorView): List<WebView> = when (within) {
    is WebView -> listOf(within)
    is ViewGroup -> (0 until within.childCount).flatMap { webViews(within.getChildAt(it)) }
    else -> emptyList()
}

internal fun WebView.says(say: Car3dStage.OttoCar.() -> Unit) = (shadowOf(this).getJavascriptInterface("OttoCar") as Car3dStage.OttoCar).say()

fun WebView.lastScript(): String? = shadowOf(this).lastEvaluatedJavascript
