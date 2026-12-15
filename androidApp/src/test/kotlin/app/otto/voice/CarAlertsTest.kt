package app.otto.voice

import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.garage.DriveAlert
import app.otto.garage.FuelBank
import app.otto.garage.NewCode
import app.otto.model.TemperatureUnit
import app.otto.model.Units
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TestTimeSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class CarAlertsTest {
    private val reposted = mutableListOf<Pair<DriveAlert, AlertUnsaid>>()

    @Test
    fun overheatingIsInThePhonesUnitsBesideTheLimit() {
        assertEquals(CarAlert.HotEngine(241, 239, TemperatureUnit.Fahrenheit), DriveAlert.Overheating(116.0).toCarAlert(Units.UsCustomary))
        assertEquals(CarAlert.HotEngine(116, 115, TemperatureUnit.Celsius), DriveAlert.Overheating(116.0).toCarAlert(Units.Metric))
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
            alert.toCarAlert(Units.Metric),
        )
    }

    @Test
    fun trimsAndSilenceCarryTheBankAndTheRulesTimes() {
        assertEquals(CarAlert.TrimMoved(2, 2.0, 14.0), DriveAlert.LongTrimMoved(FuelBank.Two, 2.0, 14.0).toCarAlert(Units.Metric))
        assertEquals(CarAlert.TrimBeyond(1, 27.0, 10.seconds), DriveAlert.TrimTotalBeyond(FuelBank.One, 27.0).toCarAlert(Units.Metric))
        assertEquals(CarAlert.CarSilent(20.seconds), DriveAlert.CarWentSilent.toCarAlert(Units.Metric))
    }

    @Test
    fun theGaragesToolsGiveTheDriveWatchsAlertsToTheCallAndRepostOnesOttoDidNotSay() = runTest {
        val tools = GarageCarTools(
            { CarSnapshot.NoCar }, { AdapterSeen.Never }, MutableStateFlow(CallLive.Off), NoDetailsBook, NoMaintenance, NoAdapterSetup, NoPortLocations,
            Units.UsCustomary, TestTimeSource(), frame = { CallRead.NoAdapter }, tests = { CallRead.NoAdapter }, now = { Instant.DISTANT_PAST }, { TimeZone.UTC },
            flowOf(DriveAlert.Overheating(116.0)),
            repost = { alert, why -> reposted += alert to why },
        )
        val raised = tools.alerts.first()
        assertEquals(CarAlert.HotEngine(241, 239, TemperatureUnit.Fahrenheit), raised.alert)
        raised.unsaid(AlertUnsaid.CallEnded)
        assertEquals(listOf<Pair<DriveAlert, AlertUnsaid>>(DriveAlert.Overheating(116.0) to AlertUnsaid.CallEnded), reposted)
    }
}
