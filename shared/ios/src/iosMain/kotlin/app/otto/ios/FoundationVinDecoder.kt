package app.otto.ios

import app.otto.garage.LookupProblem
import app.otto.garage.VinDecode
import app.otto.garage.VinDecoder
import app.otto.garage.vpicAnswer
import app.otto.garage.vpicDecodeUrl
import app.otto.model.Vin

internal class FoundationVinDecoder(private val http: FoundationHttp) : VinDecoder {
    override suspend fun decode(vin: Vin): VinDecode {
        val answer = try {
            http.send(HttpRequest(vpicDecodeUrl(vin), "GET", emptyMap()))
        } catch (_: TransportFailed) {
            return VinDecode.Failed(LookupProblem.Unreachable)
        }
        return vpicAnswer(answer.status, answer.body)
    }
}
