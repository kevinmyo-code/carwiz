package app.otto.voice

import app.otto.model.CylinderSeat
import app.otto.model.EngineMount
import app.otto.model.MisfireSpot

internal object MisfireCardFacts {
    fun lines(map: MisfireMap): List<String> = listOf("The phone shows a card with the cylinders numbered. ${said(map.spot)} ${place(map)}") + listOfNotNull(coils(map))

    private fun said(spot: MisfireSpot): String = when (spot) {
        is MisfireSpot.One -> "It marks cylinder ${spot.cylinder}${if (spot.cameBack) ", whose code came back" else ""}."
        is MisfireSpot.Moved -> "The misfire was on cylinder ${spot.from} and is on cylinder ${spot.to} now."
        is MisfireSpot.Several -> "It marks cylinders ${listed(spot.now)}."
    }

    private fun place(map: MisfireMap): String = when (val engine = map.engine) {
        is MisfireEngine.Unmapped ->
            "The app does not know how this engine is laid out, so the card is only a numbered row. Do not say where a cylinder sits; have the user check it for their engine."
        is MisfireEngine.Known -> map.spot.now.joinToString(" ") { "Cylinder $it is ${seat(checkNotNull(engine.engine.seatOf(it)), engine)}." }
    }

    private fun seat(seat: CylinderSeat, known: MisfireEngine.Known): String {
        val plan = known.engine.plan
        val end = when (plan.mount) {
            EngineMount.Lengthwise -> "the front of the engine"
            EngineMount.Crosswise -> "the belt end, on the car's right side as seen from its seats"
        }
        val from = if (seat.row == 0) "the one nearest $end" else "number ${seat.row + 1} back from $end"
        if (plan.layout.banks == 1) return from
        val bank = when (plan.mount) {
            EngineMount.Lengthwise -> listOf("car's right side as seen from its seats", "car's left side as seen from its seats")
            EngineMount.Crosswise -> listOf("firewall side", "radiator side")
        }[seat.bank]
        return "$from, in the bank on the $bank"
    }

    private fun coils(map: MisfireMap): String? {
        val swap = map.swap
        val spot = map.spot
        return when {
            map.coilsShared && spot !is MisfireSpot.Several ->
                "The cylinders of this engine share ignition coils, so never suggest swapping one cylinder's coil. Start with the spark plug."
            spot is MisfireSpot.Moved ->
                "Ask if the user swapped the coils on cylinders ${spot.from} and ${spot.to}. If they did, the coil now on cylinder ${spot.to} is bad. If they did not, do not blame the coil."
            swap != null -> "The card shows swapping the coils on cylinders ${pair(swap)}. If you suggest the swap, name that pair."
            else -> null
        }
    }
}
