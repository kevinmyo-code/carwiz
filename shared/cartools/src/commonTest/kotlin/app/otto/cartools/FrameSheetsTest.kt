package app.otto.cartools

import app.otto.garage.FrameCondition
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Fuel
import app.otto.model.Units
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import app.otto.voice.Measured
import app.otto.voice.readFigure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

class FrameSheetsTest {
    private val lean = DtcCode.parse("P0171")!!
    private val catalyst = DtcCode.parse("P0420")!!

    private fun frame(code: DtcCode, vararg values: Pair<LivePid, Reading<Double>>) =
        FreezeFrame.Stored(code, values.toMap(), OxygenSensorLayout.Unknown)

    private fun scan(epochSeconds: Long, frame: Reading<FreezeFrame>?) = Scan(
        Instant.fromEpochSeconds(epochSeconds),
        CarScan(Reading.NotRead.NoData, Reading.Read(listOf(lean)), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.NotRead.NoData, null, frame),
    )

    private fun car(vararg scans: Scan) = SavedCar(CarId("civic"), "Civic", null, scans.toList())

    private fun sheet(vararg values: Pair<LivePid, Reading<Double>>, units: Units = Units.Metric): FrameSheet {
        val found = car(scan(1_000, Reading.Read(frame(lean, *values)))).frameFor(lean, units)
        return assertIs<FrameLookup.Saved>(found).sheet
    }

    private fun FrameSheet.bar(name: String): FrameBar? = rows.single { it.value.name == name }.bar

    private val idling = arrayOf(LivePid.VehicleSpeed to Reading.Read(0.0))

    @Test
    fun aValueAboveItsNormalRangeIsHighAndOneBelowIsLow() {
        val shown = sheet(*idling, LivePid.LongTermFuelTrimBank1 to Reading.Read(14.0), LivePid.MassAirFlow to Reading.Read(0.5))
        assertEquals(FrameBar(0.78, FrameNormal(0.3, 0.7, FrameVerdict.High)), shown.bar("long term fuel trim bank 1"))
        assertEquals(FrameBar(0.01, FrameNormal(0.02, 0.18, FrameVerdict.Low)), shown.bar("mass air flow"))
    }

    @Test
    fun aValueInsideItsNormalRangeIsInRange() {
        val shown = sheet(*idling, LivePid.CoolantTemperature to Reading.Read(88.0))
        assertEquals(FrameVerdict.InRange, shown.bar("coolant temperature")?.normal?.verdict)
    }

    @Test
    fun aValuePastTheScaleSitsAtItsEnd() {
        val shown = sheet(*idling, LivePid.EngineSpeed to Reading.Read(7600.0), LivePid.ShortTermFuelTrimBank1 to Reading.Read(-40.0))
        assertEquals(1.0, shown.bar("engine speed")?.dot)
        assertEquals(FrameVerdict.High, shown.bar("engine speed")?.normal?.verdict)
        assertEquals(0.0, shown.bar("short term fuel trim bank 1")?.dot)
        assertEquals(FrameVerdict.Low, shown.bar("short term fuel trim bank 1")?.normal?.verdict)
    }

    @Test
    fun aValueWithNoNormalRangeHasADotAndNoShading() {
        val driving = sheet(LivePid.VehicleSpeed to Reading.Read(50.0), LivePid.EngineSpeed to Reading.Read(2100.0))
        assertEquals(FrameCondition.Driving, driving.condition)
        assertEquals(FrameBar(0.25, null), driving.bar("vehicle speed"))
        assertEquals(FrameBar(0.3, null), driving.bar("engine speed"))
    }

    @Test
    fun aWarmHondaIsNotCalledColdForItsCoolerThermostat() {
        fun coolantVerdict(make: String): FrameVerdict? {
            val car = car(scan(1_000, Reading.Read(frame(lean, LivePid.CoolantTemperature to Reading.Read(78.0)))))
                .copy(told = CarDetails(make, null, null, null, null))
            return assertIs<FrameLookup.Saved>(car.frameFor(lean, Units.Metric)).sheet.bar("coolant temperature")?.normal?.verdict
        }
        assertEquals(FrameVerdict.InRange, coolantVerdict("Honda"))
        assertEquals(FrameVerdict.Low, coolantVerdict("Jeep"))
    }

    @Test
    fun theAirADieselBreathesAtIdleIsNotCalledHigh() {
        fun airFlow(fuel: Fuel): FrameNormal? {
            val car = car(scan(1_000, Reading.Read(frame(lean, *idling, LivePid.MassAirFlow to Reading.Read(35.0)))))
                .copy(told = CarDetails("Chevrolet", null, null, null, fuel))
            return assertIs<FrameLookup.Saved>(car.frameFor(lean, Units.Metric)).sheet.bar("mass air flow")?.normal
        }
        assertEquals(FrameVerdict.High, airFlow(Fuel.Gasoline)?.verdict)
        assertNull(airFlow(Fuel.Diesel))
    }

    @Test
    fun aVoltageIsNeverCalledHighOrLowBecauseSmartChargingMovesItOnHealthyCars() {
        listOf(12.4, 14.2, 15.1).forEach { volts ->
            assertNull(sheet(*idling, LivePid.ControlModuleVoltage to Reading.Read(volts)).bar("control module voltage")?.normal, "$volts V")
        }
    }

    @Test
    fun withNoSpeedReadOnlyRangesThatHoldBothIdlingAndDrivingAreShaded() {
        val shown = sheet(LivePid.LongTermFuelTrimBank1 to Reading.Read(0.0), LivePid.EngineLoad to Reading.Read(20.0))
        assertEquals(FrameCondition.Unknown, shown.condition)
        assertEquals(FrameVerdict.InRange, shown.bar("long term fuel trim bank 1")?.normal?.verdict)
        assertNull(shown.bar("engine load")?.normal)
    }

    @Test
    fun aValueTheCarCouldNotReadHasNoBar() {
        val row = sheet(*idling, LivePid.CoolantTemperature to Reading.NotRead.NoData).rows.single { it.value.name == "coolant temperature" }
        assertIs<Measured.Failed>(row.value.measured)
        assertNull(row.bar)
    }

    @Test
    fun theFigureIsInTheUsersUnitsAndTheBarJudgesTheCarsOwnValue() {
        val row = sheet(*idling, LivePid.CoolantTemperature to Reading.Read(88.0), units = Units.UsCustomary).rows.single { it.value.name == "coolant temperature" }
        assertEquals("190" to "°F", row.value.readFigure to row.value.unit)
        assertEquals(FrameVerdict.InRange, row.bar?.normal?.verdict)
    }

    @Test
    fun valuesComeInTheOrderAMechanicReadsThem() {
        val shown = sheet(
            LivePid.ControlModuleVoltage to Reading.Read(14.1),
            LivePid.VehicleSpeed to Reading.Read(0.0),
            LivePid.EngineSpeed to Reading.Read(780.0),
            LivePid.CoolantTemperature to Reading.Read(88.0),
            LivePid.ShortTermFuelTrimBank1 to Reading.Read(6.0),
            LivePid.LongTermFuelTrimBank1 to Reading.Read(14.0),
        )
        assertEquals(
            listOf("long term fuel trim bank 1", "short term fuel trim bank 1", "coolant temperature", "engine speed", "vehicle speed", "control module voltage"),
            shown.rows.map { it.value.name },
        )
    }

    @Test
    fun theTrendFollowsTheFirstRecordedReadingOutOfItsNormalRange() {
        val shown = sheet(
            *idling,
            LivePid.MassAirFlow to Reading.Read(0.5),
            LivePid.LongTermFuelTrimBank1 to Reading.Read(2.0),
            LivePid.CoolantTemperature to Reading.Read(120.0),
        )
        assertEquals(LivePid.CoolantTemperature, shown.trendReading)
    }

    @Test
    fun withEveryRecordedReadingInRangeTheTrendFollowsTheFirstRecordedOne() {
        val shown = sheet(*idling, LivePid.MassAirFlow to Reading.Read(0.5), LivePid.EngineSpeed to Reading.Read(780.0), LivePid.CoolantTemperature to Reading.Read(88.0))
        assertEquals(LivePid.CoolantTemperature, shown.trendReading)
    }

    @Test
    fun aFrameWithNoReadingTheDrivesRecordHasNoTrend() {
        assertNull(sheet(LivePid.EngineSpeed to Reading.Read(780.0), LivePid.EngineLoad to Reading.Read(20.0)).trendReading)
    }

    @Test
    fun theSheetShowsTheNewestFrameForTheCodeAndWhenAScanFirstReadIt() {
        val older = frame(lean, LivePid.EngineSpeed to Reading.Read(780.0))
        val newer = frame(lean, LivePid.EngineSpeed to Reading.Read(820.0))
        val found = car(scan(1_000, Reading.Read(older)), scan(2_000, Reading.Read(newer)), scan(3_000, Reading.Read(newer)), scan(4_000, Reading.Read(frame(catalyst)))).frameFor(lean, Units.Metric)
        val sheet = assertIs<FrameLookup.Saved>(found).sheet
        assertEquals(Instant.fromEpochSeconds(2_000), sheet.readAt)
        assertEquals("820", sheet.rows.single().value.readFigure)
    }

    @Test
    fun aCodeWhoseFrameTheCarDidNotSaveSaysSo() {
        assertEquals(FrameLookup.NoneForCode, car(scan(1_000, Reading.Read(frame(catalyst)))).frameFor(lean, Units.Metric))
        assertEquals(FrameLookup.NoneForCode, car(scan(1_000, Reading.Read(FreezeFrame.NoneStored))).frameFor(lean, Units.Metric))
    }

    @Test
    fun aFrameTheScanCouldNotReadIsNotShownAsMissing() {
        assertEquals(FrameLookup.NotRead, car(scan(1_000, Reading.NotRead.TimedOut)).frameFor(lean, Units.Metric))
        assertEquals(FrameLookup.NotRead, car(scan(1_000, null)).frameFor(lean, Units.Metric))
    }
}
