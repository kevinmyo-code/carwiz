package app.otto.ios

import app.otto.cartools.GarageLeakMaps
import app.otto.cartools.GarageMisfireMaps
import app.otto.garage.playbook.MisfireCounts
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.obd.CylinderMisfires
import app.otto.obd.DtcCode
import app.otto.voice.CallCard
import app.otto.voice.CardDeck

object SampleDecks {
    private val crv = CarDetails("Honda", "CR-V", 2009, Engine.Combustion(2.4, 4), Fuel.Gasoline)

    val misfire: DeckView
        get() {
            val counts = MisfireCounts.Reported(listOf(0, 214, 0, 0).mapIndexed { index, misfires -> CylinderMisfires(index + 1, misfires, lastTenAverage = null) })
            val map = checkNotNull(GarageMisfireMaps.of(checkNotNull(DtcCode.parse("P0302")), crv, counts, history = null))
            return DeckView(CardDeck.Empty.showing(CallCard.Misfire(map)))
        }

    val leaks: DeckView get() = DeckView(CardDeck.Empty.showing(CallCard.LeakHunt(GarageLeakMaps.of(crv))))
}
