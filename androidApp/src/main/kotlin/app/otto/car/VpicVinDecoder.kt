package app.otto.car

import app.otto.garage.LookupProblem
import app.otto.garage.VPIC_DECODE_URL
import app.otto.garage.VinDecode
import app.otto.garage.VinDecoder
import app.otto.garage.vpicAnswer
import app.otto.garage.vpicDecodeUrl
import app.otto.model.Vin
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class VpicVinDecoder(private val client: OkHttpClient, private val decodeUrl: String = VPIC_DECODE_URL) : VinDecoder {
    override suspend fun decode(vin: Vin): VinDecode = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(vpicDecodeUrl(vin, decodeUrl)).build()
        try {
            client.newCall(request).execute().use { response -> vpicAnswer(response.code, response.body?.string().orEmpty()) }
        } catch (_: IOException) {
            VinDecode.Failed(LookupProblem.Unreachable)
        }
    }
}
