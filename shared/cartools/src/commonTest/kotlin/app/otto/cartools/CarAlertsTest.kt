package app.otto.cartools

import app.otto.garage.DriveAlert
import app.otto.garage.FuelBank
import app.otto.garage.NewCode
import app.otto.model.TemperatureUnit
import app.otto.model.Units
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.voice.CarAlert
import app.otto.voice.CarCode
import app.otto.voice.MeaningSource
import app.otto.voice.NewCarCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class CarAlertsTest {
    @Test
    fun overheatingIsInThePhonesUnitsBesideTheLimit() {
        assertEquals(CarAlert.HotEngine(241, 239, TemperatureUnit.Fahrenheit), DriveAlert.Overheating(116.0).toCarAlert(Units.UsCustomary, null))
        assertEquals(CarAlert.HotEngine(116, 115, TemperatureUnit.Celsius), DriveAlert.Overheating(116.0).toCarAlert(Units.Metric, null))
    }

    @Test
    fun aNewCodeCarriesItsMeaningAndWhetherItIsPending() {
        val alert = DriveAlert.NewCodes(listOf(NewCode(DtcCode.parse("P0301")!!, CodeKind.Pending), NewCode(DtcCode.parse("P0420")!!, CodeKind.Stored)))
        assertEquals(
            CarAlert.NewCodes(
                listOf(
                    NewCarCode(CarCode("P0301", "Cylinder 1 Misfire Detected"), pending = true),
                    NewCarCode(CarCode("P0420", "Catalyst System Efficiency Below Threshold Bank 1"), pending = false),
                ),
            ),
            alert.toCarAlert(Units.Metric, null),
        )
    }

    @Test
    fun aNewMakerCodeOnAFordReadsTheFordList() {
        val alert = DriveAlert.NewCodes(listOf(NewCode(DtcCode.parse("P1450")!!, CodeKind.Stored)))
        val ford = CarCode("P1450", "Inability of Evaporative Emission Control System to Bleed Fuel Tank (Ford maker code, from a public list)", source = MeaningSource.MakerList)
        assertEquals(CarAlert.NewCodes(listOf(NewCarCode(ford, pending = false))), alert.toCarAlert(Units.Metric, "FORD"))
    }

    @Test
    fun trimsAndSilenceCarryTheBankAndTheRulesTimes() {
        assertEquals(CarAlert.TrimMoved(2, 2.0, 14.0), DriveAlert.LongTrimMoved(FuelBank.Two, 2.0, 14.0).toCarAlert(Units.Metric, null))
        assertEquals(CarAlert.TrimBeyond(1, 27.0, 10.seconds), DriveAlert.TrimTotalBeyond(FuelBank.One, 27.0).toCarAlert(Units.Metric, null))
        assertEquals(CarAlert.CarSilent(20.seconds), DriveAlert.CarWentSilent.toCarAlert(Units.Metric, null))
    }
}
