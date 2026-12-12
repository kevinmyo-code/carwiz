package app.otto.car

import app.otto.garage.LookupProblem
import app.otto.garage.VinDecode
import app.otto.garage.VinDecoder
import app.otto.model.Vin
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class VpicVinDecoder(private val client: OkHttpClient, private val decodeUrl: String = DECODE_URL) : VinDecoder {
    override suspend fun decode(vin: Vin): VinDecode = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("$decodeUrl${vin.value}?format=json").build()
        try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) vpicDecode(response.body?.string().orEmpty()) else VinDecode.Failed(LookupProblem.BadAnswer)
            }
        } catch (_: IOException) {
            VinDecode.Failed(LookupProblem.Unreachable)
        }
    }

    private companion object {
        const val DECODE_URL = "https://vpic.nhtsa.dot.gov/api/vehicles/DecodeVinValues/"
    }
}
