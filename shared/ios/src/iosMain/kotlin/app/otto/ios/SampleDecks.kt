package app.otto.ios

import app.otto.cartools.GarageLeakMaps
import app.otto.cartools.GarageMisfireMaps
import app.otto.garage.playbook.MisfireCounts
import app.otto.model.CarDetails
import app.otto.model.DoneWhen
import app.otto.model.Engine
import app.otto.model.EntrySource
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.obd.CylinderMisfires
import app.otto.obd.DtcCode
import app.otto.voice.Amount
import app.otto.voice.CallCard
import app.otto.voice.CardDeck
import app.otto.voice.CardLine
import app.otto.voice.FactTopic
import app.otto.voice.FeedbackType
import app.otto.voice.GuidedTest
import app.otto.voice.OttoVoice
import app.otto.voice.ReportState
import app.otto.voice.TestRun
import app.otto.voice.TestStep
import app.otto.voice.WebPage
import kotlinx.datetime.LocalDate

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

    val report: DeckView get() = DeckView(CardDeck.Empty.showing(CallCard.Report(FeedbackType.Problem, "The map freezes when you rotate your phone", ReportState.Asking)))

    val logbook: DeckView
        get() {
            val entries = listOf(
                ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 1, 9)), Miles(118_400), EntrySource.Call),
                ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.On(LocalDate(2025, 7, 2)), Miles(113_600), EntrySource.App),
            )
            return DeckView(CardDeck.Empty.showing(CallCard.ServiceHistory(entries, Units.UsCustomary, lit = 1)))
        }

    val upcoming: DeckView get() = upcoming(OttoVoice.Standard)

    val upcomingInSingapore: DeckView get() = upcoming(OttoVoice.Singaporean)

    private fun upcoming(voice: OttoVoice): DeckView {
        val due = listOf(ServiceDue.DueSoon(ServiceItem.TireRotation, Miles(200), null), ServiceDue.NotDue(ServiceItem.OilChange, Miles(4_400), null), ServiceDue.NoHistory(ServiceItem.BrakePads))
        return DeckView(CardDeck.Empty.copy(voice = voice).showing(CallCard.Upcoming(due, Units.UsCustomary, lit = 1)))
    }

    val facts: DeckView
        get() {
            val lines = listOf(
                CardLine.Fact("Time", "2 to 3 hours"),
                CardLine.Point("New sensor", "With its O-ring"),
                CardLine.Step(1, "Let the engine cool, and disconnect the battery."),
                CardLine.Step(2, "Unplug the sensor and look at the plug for oil or broken pins."),
            )
            val others = FactTopic.entries.filter { it != FactTopic.RepairGuide }.map { CallCard.Facts(it, "Sample") }
            val guide = CallCard.Facts(FactTopic.RepairGuide, "Crankshaft position sensor", lines)
            return DeckView((others + guide).fold(CardDeck.Empty, CardDeck::showing))
        }

    val guidedTest: DeckView
        get() {
            val hold = TestStep.ParkedRev(fromRpm = 2400, toRpm = 2600, seconds = 20)
            val steps = listOf(TestStep.WarmUp(Amount(158.0, "°F", decimals = 0)), TestStep.Idle(belowRpm = 1000, seconds = 20), hold)
            return DeckView(CardDeck.Empty.showing(CallCard.GuidedTest("P0302", GuidedTest("fuel trims at idle and at a parked rpm hold", steps, TestRun.StepsLeft(listOf(hold))))))
        }
}
