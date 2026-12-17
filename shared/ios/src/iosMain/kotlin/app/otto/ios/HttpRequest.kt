package app.otto.ios

import kotlin.time.Duration
import kotlin.time.DurationUnit
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSURL
import platform.Foundation.setHTTPBody
import platform.Foundation.setHTTPMethod
import platform.Foundation.setValue

internal class HttpRequest(
    val url: String,
    val method: String,
    val headers: Map<String, String>,
    val body: String? = null,
    val readTimeout: Duration? = null,
) {
    fun toFoundation(): NSMutableURLRequest {
        val address = NSURL.URLWithString(url) ?: throw TransportFailed("not a URL: $url")
        return NSMutableURLRequest(uRL = address).apply {
            setHTTPMethod(method)
            headers.forEach { (name, value) -> setValue(value, forHTTPHeaderField = name) }
            body?.let { setHTTPBody(it.encodeToByteArray().toNsData()) }
            readTimeout?.let { setTimeoutInterval(it.toDouble(DurationUnit.SECONDS)) }
        }
    }
}

internal class HttpAnswer(val status: Int, val body: String)
