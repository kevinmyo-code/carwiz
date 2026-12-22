package app.otto.voice

import app.otto.model.IgnitionCoils
import app.otto.model.MisfireSpot
import app.otto.model.NumberedEngine

data class MisfireMap(val code: String, val spot: MisfireSpot, val engine: MisfireEngine, val counts: MisfireCount?) {
    init {
        require(engine !is MisfireEngine.Known || spot.cylinders.all { engine.engine.seatOf(it) != null }) { "$code names a cylinder that the engine does not have" }
    }

    val swap: Pair<Int, Int>?
        get() {
            val known = (engine as? MisfireEngine.Known)?.engine?.takeIf { it.plan.coils == IgnitionCoils.OnePerCylinder } ?: return null
            val cylinder = (spot as? MisfireSpot.One)?.cylinder ?: return null
            return known.swapPartnerOf(cylinder)?.let { cylinder to it }
        }
}

sealed interface MisfireEngine {
    data class Known(val engine: NumberedEngine) : MisfireEngine

    data class Unmapped(val cylinders: Int?) : MisfireEngine
}

data class MisfireCount(val span: CountSpan, val byCylinder: Map<Int, Int>)

enum class CountSpan { ThisDrive, LastTenDrives }
