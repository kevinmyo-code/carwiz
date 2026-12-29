package app.otto.graph

import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.garage.VinDecode
import app.otto.garage.typeVin
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.CarOdometer
import app.otto.obd.CarScan
import app.otto.obd.Readiness
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class MixedUpVinSyncTest {
    private val cloud = Cloud()
    private val vin = checkNotNull(Vin.parse("1HGCM82633A004352"))
    private val moose = CarId("moose")
    private val truck = CarId("truck")
    private val ford = CarDetails("Ford", "F-150", 2016, null, null)
    private val decode = VinDecode.Decoded(ford, emptySet())
    private val scan = Scan(now - 1.hours, CarScan(Reading.Read(vin), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.Read(Readiness(false, 0, emptyMap())), Reading.Read(CarOdometer.NotSupported)))
    private val mixedUp = SavedCar(moose, "Moose", vin, listOf(scan), decode = decode, told = CarDetails("Jeep", "Cherokee", 1998, null, null))

    private fun Garage.told() = cars.sortedBy { it.name }.map { "${it.name} ${it.told.make} vin=${it.vin != null} scans=${it.scans.size} services=${it.maintenance.entries.size}" }

    @Test
    fun signingInOnThePhoneWithTheMixUpKeepsBothCarsAndGivesTheVinAndItsScansToTheRightOne() = runTest {
        val (one, two) = List(2) { SyncedPhone(this, cloud) }
        one.change { it.add(truck, "F-150", vin).tell(truck, ford) }
        one.signIn()
        two.change { Garage(listOf(mixedUp)).logService(moose, oilChange) }
        two.drives.save(driveIn(moose))
        two.signIn()
        meet(one, two)
        val apart = listOf("F-150 Ford vin=true scans=1 services=0", "Moose Jeep vin=false scans=0 services=1")
        assertEquals(apart, one.garage().told())
        assertEquals(apart, two.garage().told())
        assertEquals(listOf(0, 1), listOf(moose, truck).map { two.drives.startTimes(it).size })
    }

    @Test
    fun aVinGivenBackOnOnePhoneMovesTheDrivesOfTheOtherPhoneToo() = runTest {
        val (one, two) = List(2) { SyncedPhone(this, cloud) }
        one.change { Garage(listOf(mixedUp)) }
        one.signIn()
        two.signIn()
        two.change { it.decoded(moose, vin, decode) }
        two.drives.save(driveIn(moose))
        one.change { it.add(truck, "F-150").typeVin(truck, vin.value) }
        meet(one, two)
        assertEquals(listOf("F-150 null vin=true scans=1 services=0", "Moose Jeep vin=false scans=0 services=0"), one.garage().told())
        assertEquals(one.garage().told(), two.garage().told())
        assertEquals(listOf(0, 1), listOf(moose, truck).map { two.drives.startTimes(it).size })
    }
}
