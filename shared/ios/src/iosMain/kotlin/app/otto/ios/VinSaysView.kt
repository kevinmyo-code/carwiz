package app.otto.ios

import app.otto.model.BuildFacts
import app.otto.voice.GuestCar
import app.otto.voice.VinLookup

class VinSaysView internal constructor(val vin: String, val decoded: DecodedVinView?)

class DecodedVinView internal constructor(val build: BuildView, val trim: String?, val warnings: List<String>)

internal fun vinSaysView(guest: GuestCar): VinSaysView? = guest.vin?.let { VinSaysView(it.vin.value, (it.lookup as? VinLookup.Decoded)?.let(::decodedView)) }

private fun decodedView(decoded: VinLookup.Decoded): DecodedVinView {
    val build = decoded.details.build
    return DecodedVinView(buildView(BuildFacts(null, decoded.details.engine, build)), build.trim, decoded.warnings.sorted().map { it.name })
}
