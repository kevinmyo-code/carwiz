package app.otto.ios

import app.otto.voice.BodyPacking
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
    val packing: BodyPacking = BodyPacking.Plain,
) {
    fun toFoundation(): NSMutableURLRequest {
        val address = NSURL.URLWithString(url) ?: throw TransportFailed("not a URL: $url")
        return NSMutableURLRequest(uRL = address).apply {
            setHTTPMethod(method)
            headers.forEach { (name, value) -> setValue(value, forHTTPHeaderField = name) }
            body?.let { carry(it.encodeToByteArray()) }
            readTimeout?.let { setTimeoutInterval(it.toDouble(DurationUnit.SECONDS)) }
        }
    }

    private fun NSMutableURLRequest.carry(body: ByteArray) = when (packing) {
        BodyPacking.Plain -> setHTTPBody(body.toNsData())
        BodyPacking.Gzip -> {
            setValue("gzip", forHTTPHeaderField = "Content-Encoding")
            setHTTPBody(gzipped(body).toNsData())
        }
    }
}

internal class HttpAnswer(val status: Int, val body: String)
