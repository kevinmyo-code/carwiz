package app.otto.car

import app.otto.backend.Http
import app.otto.backend.HttpMethod
import app.otto.backend.HttpRequest
import app.otto.garage.LookupProblem
import app.otto.garage.VPIC_DECODE_URL
import app.otto.garage.VinDecode
import app.otto.garage.VinDecoder
import app.otto.garage.vpicAnswer
import app.otto.garage.vpicDecodeUrl
import app.otto.model.Vin
import java.io.IOException

class VpicVinDecoder(private val http: Http, private val decodeUrl: String = VPIC_DECODE_URL) : VinDecoder {
    override suspend fun decode(vin: Vin): VinDecode {
        val answer = try {
            http.send(HttpRequest(HttpMethod.Get, vpicDecodeUrl(vin, decodeUrl)))
        } catch (_: IOException) {
            return VinDecode.Failed(LookupProblem.Unreachable)
        }
        return vpicAnswer(answer.status, answer.body)
    }
}
