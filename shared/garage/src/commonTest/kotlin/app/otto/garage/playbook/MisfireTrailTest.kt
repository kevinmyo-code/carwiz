package app.otto.garage.playbook

import app.otto.model.CodeHistory
import app.otto.model.InLatestScan
import app.otto.model.MisfireSpot
import app.otto.model.ScanHistory
import app.otto.obd.CylinderMisfires
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class MisfireTrailTest {
    private val monday = Instant.parse("2026-12-21T15:00:00Z")

    private fun code(text: String) = checkNotNull(DtcCode.parse(text))

    private fun present(text: String, first: Instant = monday, cameBack: Instant? = null) = CodeHistory(code(text), first, monday, cameBack, InLatestScan.Present)

    private fun gone(text: String, last: Instant) = CodeHistory(code(text), last, last, cameBack = null, InLatestScan.NotPresent(monday, monitorsReset = true))

    private fun scans(vararg codes: CodeHistory<DtcCode>) = ScanHistory(2, monday - 1.days, monday, codes.toList(), odometer = null)

    private fun counted(vararg thisDrive: Int) = MisfireCounts.Reported(thisDrive.mapIndexed { index, misfires -> CylinderMisfires(index + 1, misfires, lastTenAverage = 9) })

    private fun spot(asked: String, history: ScanHistory<DtcCode>?, counts: MisfireCounts = MisfireCounts.NotRead) = misfireSpot(code(asked), counts, history)

    @Test
    fun aCodeInTheLatestScanPointsAtItsOwnCylinder() {
        assertEquals(MisfireSpot.One(2), spot("P0302", scans(present("P0302"))))
        assertEquals(MisfireSpot.One(12), spot("P0312", history = null))
    }

    @Test
    fun aCodeThatCameBackSaysSo() {
        assertEquals(MisfireSpot.One(2, cameBack = true), spot("P0302", scans(present("P0302", first = monday - 1.days, cameBack = monday))))
    }

    @Test
    fun aNewCodeOnAnotherCylinderAfterTheOldOneWentAwayIsAMove() {
        val history = scans(present("P0303"), gone("P0302", last = monday - 1.days))
        assertEquals(MisfireSpot.Moved(2, 3), spot("P0303", history))
        assertEquals(MisfireSpot.Moved(2, 3), spot("P0302", history))
    }

    @Test
    fun countsOnAnotherCylinderShowTheMoveBeforeTheNewCodeSets() {
        assertEquals(MisfireSpot.Moved(2, 3), spot("P0302", scans(gone("P0302", last = monday - 1.days)), counted(0, 0, 96, 0)))
    }

    @Test
    fun anOldRepairOnAnotherCylinderIsNotAMove() {
        assertEquals(MisfireSpot.One(3), spot("P0303", scans(present("P0303"), gone("P0302", last = monday - 90.days))))
    }

    @Test
    fun aCylinderThatMisfiredAllAlongDidNotGetTheMisfireFromTheOther() {
        val history = scans(present("P0303", first = monday - 2.days), gone("P0302", last = monday - 1.days))
        assertEquals(MisfireSpot.One(3), spot("P0303", history))
    }

    @Test
    fun twoCylindersAtOnceAreNotOneBadCoil() {
        assertEquals(MisfireSpot.Several(listOf(1, 4)), spot("P0304", scans(present("P0304"), present("P0301"))))
        assertEquals(MisfireSpot.Several(listOf(1, 3)), spot("P0300", scans(present("P0300")), counted(80, 2, 90, 0)))
    }

    @Test
    fun aRandomMisfireNamesACylinderOnlyWhenTheCarCountsOne() {
        assertEquals(MisfireSpot.One(4), spot("P0300", scans(present("P0300")), counted(0, 0, 0, 55)))
        assertNull(spot("P0300", scans(present("P0300"))))
    }

    @Test
    fun aCodeTheCarNeverSetIsNotTiedToTheCarsOwnMisfire() {
        assertEquals(MisfireSpot.One(5), spot("P0305", scans(present("P0303")), counted(0, 0, 96, 0)))
    }

    @Test
    fun aCodeThatIsNoMisfireHasNoCylinder() {
        assertNull(code("P0313").misfireCylinder)
        assertNull(code("P0171").misfireCylinder)
        assertNull(code("P0325").misfireCylinder)
    }
}
