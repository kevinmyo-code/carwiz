package app.otto.ios

import app.otto.cartools.GarageLeakMaps
import app.otto.cartools.GarageMisfireMaps
import app.otto.garage.playbook.MisfireCounts
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.obd.CylinderMisfires
import app.otto.obd.DtcCode
import app.otto.voice.Amount
import app.otto.voice.CallCard
import app.otto.voice.CardDeck
import app.otto.voice.GuidedTest
import app.otto.voice.TestRun
import app.otto.voice.TestStep
import app.otto.voice.WebPage

object SampleDecks {
    internal val crv = CarDetails("Honda", "CR-V", 2009, Engine.Combustion(2.4, 4), Fuel.Gasoline)

    val misfire: DeckView
        get() {
            val counts = MisfireCounts.Reported(listOf(0, 214, 0, 0).mapIndexed { index, misfires -> CylinderMisfires(index + 1, misfires, lastTenAverage = null) })
            val map = checkNotNull(GarageMisfireMaps.of(checkNotNull(DtcCode.parse("P0302")), crv, counts, history = null))
            return DeckView(CardDeck.Empty.showing(CallCard.Misfire(map)))
        }

    val leaks: DeckView get() = DeckView(CardDeck.Empty.showing(CallCard.LeakHunt(GarageLeakMaps.of(crv))))

    val pages: DeckView
        get() {
            val pages = listOf(WebPage("Rough idle when cold", "https://www.example.com/rough-idle"), WebPage("Cold start shake on a 2.0 engine", "https://forum.example.org/t/1"))
            return DeckView(CardDeck.Empty.showing(CallCard.WebPages(pages)))
        }

    val guidedTest: DeckView
        get() {
            val hold = TestStep.ParkedRev(fromRpm = 2400, toRpm = 2600, seconds = 20)
            val steps = listOf(TestStep.WarmUp(Amount(158.0, "°F", decimals = 0)), TestStep.Idle(belowRpm = 1000, seconds = 20), hold)
            return DeckView(CardDeck.Empty.showing(CallCard.GuidedTest("P0302", GuidedTest("fuel trims at idle and at a parked rpm hold", steps, TestRun.StepsLeft(listOf(hold))))))
        }
}
