package app.otto.ios

import app.otto.model.BuildFacts
import app.otto.voice.VinLookup
import app.otto.voice.check.CarCheck
import app.otto.voice.check.LookupTrouble
import app.otto.voice.check.canEdit
import app.otto.voice.check.troubleUnderHeadline

class VinSaysView internal constructor(val vin: String, val decoded: DecodedVinView?, val lookupTrouble: String?, val canLookUpAgain: Boolean)

class DecodedVinView internal constructor(val build: BuildView, val trim: String?, val warnings: List<String>)

internal fun vinSaysView(check: CarCheck.Known, callLive: Boolean): VinSaysView? = check.guest.vin?.let {
    val trouble = check.troubleUnderHeadline
    VinSaysView(it.vin.value, (it.lookup as? VinLookup.Decoded)?.let(::decodedView), trouble?.name, canLookUpAgain = trouble == LookupTrouble.NoAnswer && check.canEdit(callLive))
}

private fun decodedView(decoded: VinLookup.Decoded): DecodedVinView {
    val build = decoded.details.build
    return DecodedVinView(buildView(BuildFacts(null, decoded.details.engine, build)), build.trim, decoded.warnings.sorted().map { it.name })
}
