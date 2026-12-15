package app.otto.garage

import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class DriveRulesTest {
    private val clock = TestTimeSource()
    private val rules = DriveRules()
    private val none = emptyList<DriveAlert>()

    private fun code(text: String) = DtcCode.parse(text)!!

    private fun codes(stored: List<String> = emptyList(), pending: List<String> = emptyList()) =
        rules.hear(DriveReading.Codes(mapOf(CodeKind.Stored to stored.map(::code), CodeKind.Pending to pending.map(::code))), clock.markNow())

    private fun codesRead(vararg found: Pair<CodeKind, List<String>>) =
        rules.hear(DriveReading.Codes(found.associate { (kind, texts) -> kind to texts.map(::code) }), clock.markNow())

    private fun live(vararg values: Pair<LivePid, Double>) = rules.hear(DriveReading.Live(values.toMap()), clock.markNow())

    private fun coolant(celsius: Double) = live(LivePid.CoolantTemperature to celsius)

    private fun trims(short: Double, long: Double) = live(LivePid.ShortTermFuelTrimBank1 to short, LivePid.LongTermFuelTrimBank1 to long)

    private fun speed(kmh: Double) = live(LivePid.VehicleSpeed to kmh)

    private fun noAnswer() = rules.hear(DriveReading.NoAnswer, clock.markNow())

    private fun after(wait: Duration) {
        clock += wait
    }

    private fun newCodes(vararg found: Pair<String, CodeKind>) = listOf(DriveAlert.NewCodes(found.map { (text, kind) -> NewCode(code(text), kind) }))

    private fun hot(celsius: Double) = listOf(DriveAlert.Overheating(celsius))

    @Test
    fun theFirstCodeReadOfADriveIsWhatTheCarAlreadyHadAndRaisesNothing() {
        assertEquals(none, codes(stored = listOf("P0420"), pending = listOf("P0171")))
    }

    @Test
    fun aNewStoredCodeRaisesOneAlert() {
        codes(stored = listOf("P0420"))
        assertEquals(newCodes("P0301" to CodeKind.Stored), codes(stored = listOf("P0420", "P0301")))
    }

    @Test
    fun theSameCodeAgainRaisesNothing() {
        codes()
        codes(stored = listOf("P0301"))
        after(10.minutes)
        assertEquals(none, codes(stored = listOf("P0301")))
    }

    @Test
    fun aCodeThatClearsAndComesBackInTheSameDriveRaisesNothing() {
        codes()
        codes(pending = listOf("P0301"))
        after(10.minutes)
        codes()
        assertEquals(none, codes(pending = listOf("P0301")))
    }

    @Test
    fun aNewPendingCodeRaisesAnAlertAndRaisesNothingWhenItIsStored() {
        codes()
        assertEquals(newCodes("P0301" to CodeKind.Pending), codes(pending = listOf("P0301")))
        after(10.minutes)
        assertEquals(none, codes(stored = listOf("P0301")))
    }

    @Test
    fun twoNewCodesInOneReadRaiseOneAlert() {
        codes()
        assertEquals(
            newCodes("P0301" to CodeKind.Stored, "P0302" to CodeKind.Pending),
            codes(stored = listOf("P0301"), pending = listOf("P0302", "P0301")),
        )
    }

    @Test
    fun aNewStoredCodeRaisesAnAlertWhenThePendingCodesAreNeverRead() {
        codesRead(CodeKind.Stored to listOf("P0420"))
        assertEquals(newCodes("P0301" to CodeKind.Stored), codesRead(CodeKind.Stored to listOf("P0420", "P0301")))
    }

    @Test
    fun theFirstReadOfOneKindIsWhatTheCarHadOfThatKindAndTheOtherKindStillAlerts() {
        codesRead(CodeKind.Stored to emptyList())
        assertEquals(none, codesRead(CodeKind.Stored to emptyList(), CodeKind.Pending to listOf("P0171")))
        assertEquals(newCodes("P0300" to CodeKind.Pending), codesRead(CodeKind.Pending to listOf("P0171", "P0300")))
        after(2.minutes)
        assertEquals(newCodes("P0301" to CodeKind.Stored), codesRead(CodeKind.Stored to listOf("P0301")))
    }

    @Test
    fun aKindThatIsNotReadNeitherAlertsNorForgetsItsCodes() {
        codes(stored = listOf("P0420"), pending = listOf("P0171"))
        assertEquals(none, codesRead(CodeKind.Stored to listOf("P0420")))
        assertEquals(none, codes(stored = listOf("P0420"), pending = listOf("P0171")))
    }

    @Test
    fun overheatingRaisesOneAlert() {
        assertEquals(none, coolant(95.0))
        assertEquals(hot(116.0), coolant(116.0))
    }

    @Test
    fun stillHotRaisesNothing() {
        coolant(116.0)
        after(10.minutes)
        assertEquals(none, coolant(118.0))
        assertEquals(none, coolant(110.0))
        assertEquals(none, coolant(116.0))
    }

    @Test
    fun coolingBelowTheResetAndThenOverheatingAgainRaisesASecondAlert() {
        coolant(116.0)
        assertEquals(none, coolant(104.0))
        assertEquals(hot(115.0), coolant(115.0))
    }

    @Test
    fun aLongTermTrimThatMovesMoreThanTenPointsFromTheDrivesStartRaisesAnAlert() {
        trims(short = 0.0, long = 2.0)
        assertEquals(none, trims(short = 0.0, long = 12.0))
        assertEquals(listOf(DriveAlert.LongTrimMoved(FuelBank.One, from = 2.0, to = 12.5)), trims(short = 0.0, long = 12.5))
    }

    @Test
    fun aLongTermTrimMoveDownwardAlsoRaisesAnAlert() {
        trims(short = 0.0, long = 3.0)
        assertEquals(listOf(DriveAlert.LongTrimMoved(FuelBank.One, from = 3.0, to = -8.0)), trims(short = 0.0, long = -8.0))
    }

    @Test
    fun theTotalTrimBeyondTwentyFivePercentForTenSecondsRaisesAnAlert() {
        trims(short = 20.0, long = 6.0)
        after(9.seconds)
        assertEquals(none, trims(short = 20.0, long = 6.0))
        after(1.seconds)
        assertEquals(listOf(DriveAlert.TrimTotalBeyond(FuelBank.One, total = 26.0)), trims(short = 20.0, long = 6.0))
    }

    @Test
    fun aRichTotalTrimCountsTooAndADipBackInsideStartsTheTenSecondsAgain() {
        trims(short = -20.0, long = -6.0)
        after(5.seconds)
        trims(short = -10.0, long = -6.0)
        after(5.seconds)
        assertEquals(none, trims(short = -20.0, long = -6.0))
        after(9.seconds)
        assertEquals(none, trims(short = -20.0, long = -6.0))
        after(1.seconds)
        assertEquals(listOf(DriveAlert.TrimTotalBeyond(FuelBank.One, total = -26.0)), trims(short = -20.0, long = -6.0))
    }

    @Test
    fun aSilentCarStartsTheTenSecondsOfATotalTrimAgain() {
        trims(short = 20.0, long = 6.0)
        after(5.seconds)
        noAnswer()
        after(5.seconds)
        assertEquals(none, trims(short = 20.0, long = 6.0))
        after(9.seconds)
        assertEquals(none, trims(short = 20.0, long = 6.0))
        after(1.seconds)
        assertEquals(listOf(DriveAlert.TrimTotalBeyond(FuelBank.One, total = 26.0)), trims(short = 20.0, long = 6.0))
    }

    @Test
    fun aLongTermTrimMoveOnBankTwoRaisesAnAlertForBankTwo() {
        live(LivePid.LongTermFuelTrimBank1 to 1.0, LivePid.LongTermFuelTrimBank2 to -2.0)
        assertEquals(
            listOf(DriveAlert.LongTrimMoved(FuelBank.Two, from = -2.0, to = 9.0)),
            live(LivePid.LongTermFuelTrimBank1 to 1.0, LivePid.LongTermFuelTrimBank2 to 9.0),
        )
    }

    @Test
    fun aTotalTrimOnBankTwoBeyondTwentyFivePercentForTenSecondsRaisesAnAlertForBankTwo() {
        val bankTwoLean = arrayOf(LivePid.ShortTermFuelTrimBank2 to 18.0, LivePid.LongTermFuelTrimBank2 to 9.0)
        live(LivePid.ShortTermFuelTrimBank1 to 0.0, LivePid.LongTermFuelTrimBank1 to 0.0, *bankTwoLean)
        after(10.seconds)
        assertEquals(
            listOf(DriveAlert.TrimTotalBeyond(FuelBank.Two, total = 27.0)),
            live(LivePid.ShortTermFuelTrimBank1 to 0.0, LivePid.LongTermFuelTrimBank1 to 0.0, *bankTwoLean),
        )
    }

    @Test
    fun aMissingShortTermTrimStartsTheTenSecondsAgainAndLeavesTheLongTermMoveWatched() {
        trims(short = 20.0, long = 6.0)
        after(5.seconds)
        assertEquals(none, live(LivePid.LongTermFuelTrimBank1 to 6.0))
        after(5.seconds)
        assertEquals(none, trims(short = 20.0, long = 6.0))
        after(5.seconds)
        assertEquals(listOf(DriveAlert.LongTrimMoved(FuelBank.One, from = 6.0, to = 17.0)), live(LivePid.LongTermFuelTrimBank1 to 17.0))
    }

    @Test
    fun aMissingLongTermTrimRaisesNothing() {
        live(LivePid.ShortTermFuelTrimBank1 to 30.0)
        after(20.seconds)
        assertEquals(none, live(LivePid.ShortTermFuelTrimBank1 to 30.0))
    }

    @Test
    fun aFuelTrimSwingRaisesAgainOnlyAfterTenMinutes() {
        trims(short = 0.0, long = 0.0)
        trims(short = 0.0, long = 11.0)
        after(9.minutes)
        assertEquals(none, trims(short = 0.0, long = 11.0))
        after(1.minutes)
        assertEquals(listOf(DriveAlert.LongTrimMoved(FuelBank.One, from = 0.0, to = 11.0)), trims(short = 0.0, long = 11.0))
    }

    @Test
    fun aCarThatGoesSilentWhileMovingRaisesOneAlert() {
        speed(60.0)
        after(10.seconds)
        assertEquals(none, noAnswer())
        after(10.seconds)
        assertEquals(listOf(DriveAlert.CarWentSilent), noAnswer())
        after(10.minutes)
        speed(60.0)
        after(20.seconds)
        assertEquals(none, noAnswer())
    }

    @Test
    fun aCarSilentForOneSweepRaisesNothing() {
        speed(60.0)
        after(10.seconds)
        assertEquals(none, noAnswer())
        speed(60.0)
        after(10.seconds)
        assertEquals(none, noAnswer())
        speed(60.0)
    }

    @Test
    fun aCarParkedQuicklyFromASlowSpeedRaisesNothing() {
        speed(20.0)
        after(10.seconds)
        assertEquals(none, noAnswer())
        after(10.seconds)
        assertEquals(none, noAnswer())
        after(10.seconds)
        assertEquals(none, noAnswer())
    }

    @Test
    fun aCarThatGoesSilentAtFortyKilometresAnHourRaisesAnAlert() {
        speed(40.0)
        after(20.seconds)
        assertEquals(listOf(DriveAlert.CarWentSilent), noAnswer())
    }

    @Test
    fun aCarThatGoesSilentWhileParkedRaisesNothing() {
        speed(60.0)
        speed(0.0)
        after(20.seconds)
        assertEquals(none, noAnswer())
    }

    @Test
    fun aCarSilentLongAfterItLastMovedRaisesNothing() {
        speed(60.0)
        after(31.seconds)
        assertEquals(none, noAnswer())
    }

    @Test
    fun aSilentCarHeldBackByThePaceRaisesAtTheNextSilenceAfterIt() {
        codes()
        codes(stored = listOf("P0301"))
        speed(60.0)
        after(10.seconds)
        assertEquals(none, noAnswer())
        after(2.minutes)
        assertEquals(listOf(DriveAlert.CarWentSilent), noAnswer())
    }

    @Test
    fun aCarThatNeverAnsweredRaisesNothingWhenItIsSilent() {
        assertEquals(none, noAnswer())
    }

    @Test
    fun aDriveWithNothingWrongNeverSpeaks() {
        codes(stored = listOf("P0420"))
        repeat(60) {
            after(10.seconds)
            assertEquals(none, live(LivePid.CoolantTemperature to 92.0, LivePid.ShortTermFuelTrimBank1 to 2.0, LivePid.LongTermFuelTrimBank1 to 4.0, LivePid.VehicleSpeed to 80.0))
        }
        assertEquals(none, codes(stored = listOf("P0420")))
    }

    @Test
    fun aSecondAlertWithinTwoMinutesWaitsAndRaisesAtTheFirstReadAfterThem() {
        codes()
        codes(stored = listOf("P0301"))
        after(30.seconds)
        trims(short = 0.0, long = 0.0)
        after(30.seconds)
        assertEquals(none, codes(stored = listOf("P0301", "P0302")))
        assertEquals(none, trims(short = 0.0, long = 15.0))
        after(1.minutes)
        assertEquals(newCodes("P0302" to CodeKind.Stored), codes(stored = listOf("P0301", "P0302")))
        assertEquals(none, trims(short = 0.0, long = 15.0))
        after(2.minutes)
        assertEquals(listOf(DriveAlert.LongTrimMoved(FuelBank.One, from = 0.0, to = 15.0)), trims(short = 0.0, long = 15.0))
    }

    @Test
    fun overheatingSpeaksWithinTwoMinutesOfAnotherAlert() {
        codes()
        codes(stored = listOf("P0301"))
        after(10.seconds)
        assertEquals(hot(117.0), coolant(117.0))
    }

    @Test
    fun overheatingCountsAsTheLineForTheNextTwoMinutes() {
        codes()
        coolant(117.0)
        after(1.minutes)
        assertEquals(none, codes(stored = listOf("P0301")))
        after(1.minutes)
        assertEquals(newCodes("P0301" to CodeKind.Stored), codes(stored = listOf("P0301")))
    }

    @Test
    fun theDriveWatchesTheCoolantTheTrimsAndTheSpeed() {
        assertEquals(
            setOf(
                LivePid.CoolantTemperature,
                LivePid.ShortTermFuelTrimBank1,
                LivePid.LongTermFuelTrimBank1,
                LivePid.ShortTermFuelTrimBank2,
                LivePid.LongTermFuelTrimBank2,
                LivePid.VehicleSpeed,
            ),
            DriveRules.WATCHED,
        )
    }
}
