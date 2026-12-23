package app.otto.car3d

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup.LayoutParams
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.ColorInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.otto.garage.model3d.CarPaint
import app.otto.garage.model3d.CarSpot
import app.otto.garage.model3d.ReadyCar
import app.otto.obd.LogTopic
import java.util.Locale
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

sealed interface StagePhase {
    data object Loading : StagePhase

    data object Ready : StagePhase

    data object Failed : StagePhase
}

class Car3dStage(private val car: ReadyCar) {
    var phase by mutableStateOf<StagePhase>(StagePhase.Loading)
        private set
    var tapped by mutableStateOf<CarSpot?>(null)
        private set
    private var page: WebView? = null

    @SuppressLint("SetJavaScriptEnabled")
    fun open(context: Context, @ColorInt background: Int): WebView = WebView(context).apply {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        setBackgroundColor(background)
        settings.javaScriptEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.cacheMode = WebSettings.LOAD_NO_CACHE
        webViewClient = OnlyOurSite(Car3dSite(context.assets::open, car), onGone = { fail("the page was closed by Android") })
        addJavascriptInterface(OttoCar(), "OttoCar")
        loadUrl(Car3dSite.START)
        page = this
    }

    fun close(view: WebView) {
        page = null
        view.destroy()
    }

    fun sweep(@ColorInt color: Int) = run("window.sweep('${"#%06x".format(Locale.ROOT, color and 0xffffff)}')")

    fun paint(paint: CarPaint) = run("window.paint('${paint.hex}')")

    fun turn(across: Float, down: Float) = run("window.turn($across,$down)")

    fun zoom(by: Float) = run("window.zoom($by)")

    fun tap(x: Float, y: Float) = run("window.tap($x,$y)")

    fun choose(spot: CarSpot) = run("window.choose('${spot.id}')")

    fun leave() {
        tapped = null
        run("window.leave()")
    }

    fun markDue(spots: Set<CarSpot>) = run("window.markDue(${JsonArray(spots.map { JsonPrimitive(it.id) })})")

    private fun fail(why: String) {
        Log.w(LogTopic.Garage.tag, "3D car not shown: $why")
        phase = StagePhase.Failed
    }

    private fun run(script: String) {
        page?.evaluateJavascript(script, null)
    }

    internal inner class OttoCar {
        private val main = Handler(Looper.getMainLooper())

        @JavascriptInterface
        fun ready() {
            main.post { if (phase == StagePhase.Loading) phase = StagePhase.Ready }
        }

        @JavascriptInterface
        fun tapped(id: String) {
            main.post { tapped = CarSpot.of(id) }
        }

        @JavascriptInterface
        fun failed(message: String) {
            main.post { fail(message) }
        }
    }
}

private class OnlyOurSite(private val site: Car3dSite, private val onGone: () -> Unit) : WebViewClient() {
    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse = site.answer(request.url)

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true

    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        onGone()
        return true
    }
}
