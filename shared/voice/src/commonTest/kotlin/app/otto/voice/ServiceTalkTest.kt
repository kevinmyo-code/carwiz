package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.LocalDate

class ServiceTalkTest {
    private val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-01-09")), Miles(118_400), EntrySource.Call)
    private val crank = ServiceEntry(checkNotNull(ServiceWork.Described.of("Crankshaft sensor replaced")), DoneWhen.On(LocalDate.parse("2026-01-08")), null, EntrySource.Call)
    private val tires = ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.On(LocalDate.parse("2025-07-02")), Miles(112_000), EntrySource.App)
    private val bulb = ServiceEntry(checkNotNull(ServiceWork.Described.of("Brake light bulb replaced")), DoneWhen.On(LocalDate.parse("2025-03-01")), null, EntrySource.App)
    private val oilDue = ServiceDue.NotDue(ServiceItem.OilChange, Miles(4_400), null)
    private val tiresDue = ServiceDue.DueSoon(ServiceItem.TireRotation, Miles(200), null)
    private val padsDue = ServiceDue.NoHistory(ServiceItem.BrakePads)
    private val car = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(log = listOf(tires, bulb, crank, oil), due = listOf(oilDue, tiresDue, padsDue)))

    private fun asked(words: String) = ServiceTalk.asked(words, car, Units.UsCustomary)
    private fun told(words: String) = ServiceTalk.told(words, car, Units.UsCustomary)?.card

    private fun logbook(vararg entries: ServiceEntry, lit: Int) = CallCard.ServiceHistory(entries.toList(), Units.UsCustomary, lit)
    private fun upcoming(vararg due: ServiceDue, lit: Int) = CallCard.Upcoming(due.toList(), Units.UsCustomary, lit)

    @Test
    fun askingWhenAServiceWasLastDoneShowsTheLogbookWithThatEntryLit() {
        assertEquals(logbook(oil, crank, tires, bulb, lit = 1), asked("Good idea. When did I last change my oil?"))
        assertEquals(logbook(tires, oil, crank, bulb, lit = 1), asked("When were the tires last rotated?"))
        assertEquals(logbook(crank, oil, tires, bulb, lit = 1), asked("When did I replace the crankshaft sensor?"))
    }

    @Test
    fun theLogbookLightsTheServiceThatSharesTheMostWordsNotTheNewestThatSharesOne() {
        fun work(text: String, day: String) = ServiceEntry(checkNotNull(ServiceWork.Described.of(text)), DoneWhen.On(LocalDate.parse(day)), null, EntrySource.Call)
        val transmission = work("Changed the transmission fluid", "2024-05-01")
        val airFilter = work("Replaced the engine air filter", "2025-05-01")
        val cabinFilter = work("Replaced the cabin filter", "2026-09-01")
        val brakeFluid = work("Flushed the brake fluid", "2026-10-01")
        val olderBrakeFluid = work("Flushed the brake fluid", "2023-10-01")
        val logged = car.copy(setup = car.setup.copy(log = listOf(transmission, airFilter, cabinFilter, brakeFluid, olderBrakeFluid)))
        val lit = listOf("transmission fluid", "engine air filter", "brake fluid").map { asked ->
            (ServiceTalk.asked("When did I last change the $asked?", logged, Units.UsCustomary) as CallCard.ServiceHistory).let { it.entries.take(it.lit) }
        }
        assertEquals(listOf(listOf(transmission), listOf(airFilter), listOf(brakeFluid)), lit)
    }

    @Test
    fun askingWhatIsComingUpShowsUpcomingService() {
        assertEquals(upcoming(oilDue, tiresDue, padsDue, lit = 0), asked("What's due next?"))
        assertEquals(upcoming(oilDue, tiresDue, padsDue, lit = 0), asked("Is any maintenance coming up?"))
        assertEquals(upcoming(tiresDue, oilDue, padsDue, lit = 1), asked("Is my tire rotation due?"))
    }

    @Test
    fun wordsThatAskForNoRecordShowNoCard() {
        listOf(
            "I just changed the oil, at 118,400 miles.",
            "I got the oil changed last week.",
            "And my brakes squeal every morning.",
            "Not yet. I keep forgetting.",
            "The stall was due to a bad sensor.",
            "When did the check engine light come on?",
            "What's coming up on my calendar?",
            "What day is my car payment due?",
            "I have a road trip coming up, anything I should know?",
        ).forEach { assertNull(asked(it), it) }
    }

    @Test
    fun ottosAdviceOnAServiceShowsItInUpcomingService() {
        assertEquals(upcoming(padsDue, oilDue, tiresDue, lit = 1), told("Most likely the pads are worn down"))
        assertEquals(upcoming(tiresDue, oilDue, padsDue, lit = 1), told("Also, your tire rotation is due in about 200 miles, so do both in one visit"))
    }

    @Test
    fun singaporesWordsBringUpTheSameCards() {
        assertEquals(upcoming(tiresDue, oilDue, padsDue, lit = 1), told("Your tyre rotation is due in about 320 kilometres"))
        assertEquals(upcoming(tiresDue, oilDue, padsDue, lit = 1), asked("Is my tyre rotation due?"))
        assertEquals(logbook(tires, oil, crank, bulb, lit = 1), asked("When were the tyres last rotated?"))
        assertEquals(logbook(tires, oil, crank, bulb, lit = 1), asked("When did the workshop rotate my tyres?"))
    }

    @Test
    fun aRepairWrittenInOneCountrysWordsIsFoundInTheOthers() {
        val windshield = ServiceEntry(checkNotNull(ServiceWork.Described.of("Windshield replaced")), DoneWhen.On(LocalDate.parse("2025-05-01")), null, EntrySource.Call)
        val fixed = car.copy(setup = car.setup.copy(log = listOf(oil, windshield)))
        assertEquals(logbook(windshield, oil, lit = 1), ServiceTalk.asked("When did I replace the windscreen?", fixed, Units.UsCustomary))
    }

    @Test
    fun ottosOtherWordsShowNoUpcomingService() {
        listOf("Got it, oil change on January 9th, at 118,400 miles", "Did you get those brake pads done?", "Check the sensor's plug and wire first", "Let me check when your last oil change was", "Replace the pads at 2 millimeters", "The misfire is due to a bad coil").forEach { assertNull(told(it), it) }
    }
}
