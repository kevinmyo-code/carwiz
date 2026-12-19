package app.otto.cartools

import app.otto.garage.ClearEnd
import app.otto.garage.ClearGate
import app.otto.garage.ClearRefusal
import app.otto.garage.ClearRun
import app.otto.garage.CodeClear
import app.otto.garage.Garage
import app.otto.garage.cleared
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.voice.AdapterSeen
import app.otto.voice.ClearOutcome
import app.otto.voice.ClearSent
import app.otto.voice.ClearStart
import app.otto.voice.ClearStop
import app.otto.voice.OttoBrief
import app.otto.voice.Recall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class CodeClearsTest {
    private val civic = CarId("civic")
    private val p0420 = DtcCode.parse("P0420")!!
    private val clearedAt = Instant.parse("2026-12-10T18:00:00Z")

    @Test
    fun eachRefusalOfTheGarageIsAStopThatSendsNothing() {
        assertEquals(ClearStart.Stopped(ClearStop.Moving), clearCheck(ClearGate.Shut(ClearRefusal.Moving)))
        assertEquals(ClearStart.Ready(listOf("P0420")), clearCheck(ClearGate.Open(listOf(p0420))))
        assertEquals(ClearOutcome.Stopped(ClearStop.SpeedUnknown), clearOutcome(ClearRun.Refused(ClearRefusal.SpeedUnknown)))
    }

    @Test
    fun codesThatCameBackKeepTheirNames() {
        val run = ClearRun.Sent(CodeClear(clearedAt, listOf(p0420), ClearEnd.CameBack(listOf(p0420)), null))
        assertEquals(ClearOutcome.Sent(ClearSent.CameBack(listOf("P0420"))), clearOutcome(run))
    }

    @Test
    fun theBriefTellsALaterCallThatTheUserClearedTheCodes() {
        val garage = Garage().add(civic, "Civic").cleared(civic, CodeClear(clearedAt, listOf(p0420), ClearEnd.Cleared, null))
        val facts = OttoBrief.facts(carSnapshot(garage, clearedAt, Units.UsCustomary), AdapterSeen.Never, "", Recall.Off, Units.UsCustomary, TimeZone.UTC)
        assertEquals(
            "- Codes cleared: the user had you clear P0420 on 2026-12-10, and the read after it found none stored. A code missing since then was cleared by the user, not by a seller.",
            facts.lines().single { it.startsWith("- Codes cleared") },
        )
    }
}
