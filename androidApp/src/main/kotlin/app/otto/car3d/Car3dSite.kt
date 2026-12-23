package app.otto.car3d

import android.net.Uri
import android.webkit.WebResourceResponse
import app.otto.garage.model3d.CAR_BIN
import app.otto.garage.model3d.CAR_JSON
import app.otto.garage.model3d.Car3dModel
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

class Car3dSite(asset: (String) -> InputStream, model: Car3dModel) {
    private class Page(val type: String, val open: () -> InputStream)

    private val pages = mapOf(
        INDEX to Page("text/html") { asset("$ASSETS/index.html") },
        "/stage.js" to Page("text/javascript") { asset("$ASSETS/stage.js") },
        "/car-view.js" to Page("text/javascript") { asset("$ASSETS/car-view.js") },
        "/$CAR_JSON" to Page("application/json") { model.json.toFile().inputStream() },
        "/$CAR_BIN" to Page("application/octet-stream") { model.bin.toFile().inputStream() },
    )

    fun answer(url: Uri): WebResourceResponse {
        val page = pages[url.path].takeIf { url.scheme == "https" && url.authority == HOST } ?: return notFound()
        return try {
            WebResourceResponse(page.type, "utf-8", page.open())
        } catch (_: IOException) {
            notFound()
        }
    }

    private fun notFound() = WebResourceResponse("text/plain", "utf-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(ByteArray(0)))

    companion object {
        private const val HOST = "car3d.invalid"
        private const val INDEX = "/index.html"
        private const val ASSETS = "car3d"
        const val START = "https://$HOST$INDEX"
    }
}
