package app.otto.ios

import app.otto.cartools.leakCheck

object SampleChecks {
    val leaks: List<LeakFluidView> get() = leakCheck(SampleDecks.crv).map(::leakFluidView)

    val port: PortView get() = portView(SampleDecks.crv)
}
