package app.otto.ios

import app.otto.cartools.LeakCheckFluid

class LeakFluidView internal constructor(val key: String, val name: String, val signs: String, val warning: String, val places: List<LeakPlaceView>)

class LeakPlaceView internal constructor(val part: String, val look: String, val guide: String?)

internal fun leakFluidView(fluid: LeakCheckFluid): LeakFluidView =
    LeakFluidView(fluid.fluid.name, fluid.name, fluid.signs, fluid.warning, fluid.places.map { LeakPlaceView(it.part.capitalized(), it.look, it.guide) })
