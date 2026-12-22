package app.otto.garage

import app.otto.model.CarId
import app.otto.sync.Arriving
import app.otto.sync.PartKey
import app.otto.sync.Parts
import app.otto.sync.PartsChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class CarJoiningTest {
    private val theirs = parts(carKey("theirs") to """{"vin":"${civicVin.value}"}""")
    private val mine = SavedCar(CarId("mine"), "Mine", civicVin, emptyList(), clears = listOf(clearThatCameBack))
    private val phone = SyncedPhone()

    private suspend fun keysSeenWhen(arriving: Parts, vararg cars: SavedCar, synced: Set<PartKey> = emptySet()): Set<PartKey> {
        phone.holds(Garage(cars.toList()))
        lateinit var seen: Set<PartKey>
        phone.synced.update(Arriving(arriving, synced::contains)) { kept ->
            seen = kept.parts.keys
            PartsChange(emptyMap(), emptySet()) { someMarks }
        }
        return seen
    }

    @Test
    fun aCarNeverSyncedIsTheArrivingCarWithItsVinAndKeepsItsIdHere() = runTest {
        assertEquals(setOf(carKey("theirs"), carKey("theirs", "name"), carKey("theirs", "clear", "1700000200000")), keysSeenWhen(theirs, mine))
        assertEquals(listOf(mine.copy(syncedAs = AccountCarId("theirs"))), phone.garage().cars)
        assertEquals(phone.garage(), phone.reopened().garage())
    }

    @Test
    fun aCarThatSyncedBeforeStaysApart() = runTest {
        assertEquals(setOf(carKey("mine"), carKey("mine", "name"), carKey("mine", "clear", "1700000200000")), keysSeenWhen(theirs, mine, synced = setOf(carKey("mine"))))
        assertEquals(listOf(mine), phone.garage().cars)
    }

    @Test
    fun aCarThatTheAccountHoldsUnderItsOwnIdStaysApart() = runTest {
        keysSeenWhen(theirs + parts(carKey("mine") to """{"vin":"${civicVin.value}"}"""), mine)
        assertEquals(listOf(mine), phone.garage().cars)
    }

    @Test
    fun anArrivingCarThatIsHereAlreadyJoinsNoOther() = runTest {
        val alreadyHere = SavedCar(CarId("theirs"), "Theirs", null, emptyList())
        keysSeenWhen(theirs, mine, alreadyHere)
        assertEquals(listOf(mine, alreadyHere), phone.garage().cars)
    }

    @Test
    fun carsWithNoVinOrAnotherVinStayApart() = runTest {
        val other = mine.copy(vin = corollaVin)
        keysSeenWhen(theirs, other)
        assertEquals(listOf(other), phone.garage().cars)
        val noVin = mine.copy(vin = null)
        keysSeenWhen(parts(carKey("theirs") to "{}"), noVin)
        assertEquals(listOf(noVin), phone.garage().cars)
    }

    @Test
    fun onlyTheFirstCarHereWithTheVinJoins() = runTest {
        val second = mine.copy(id = CarId("second"))
        keysSeenWhen(theirs, mine, second)
        assertEquals(listOf(mine.copy(syncedAs = AccountCarId("theirs")), second), phone.garage().cars)
    }

    @Test
    fun twoArrivingCarsWithOneVinDoNotBothJoinOneCar() = runTest {
        keysSeenWhen(theirs + parts(carKey("another") to """{"vin":"${civicVin.value}"}"""), mine)
        assertEquals(listOf(mine.copy(syncedAs = AccountCarId("theirs"))), phone.garage().cars)
    }

    @Test
    fun aStopLeavesTheCarUnjoined() = runTest {
        phone.holds(Garage(listOf(mine)))
        assertNull(phone.synced.update(Arriving(theirs) { false }) { null })
        assertEquals(listOf(mine), phone.garage().cars)
    }

    @Test
    fun whatArrivesForAJoinedCarLandsOnTheCarHere() = runTest {
        phone.holds(Garage(listOf(mine)))
        phone.take(theirs + parts(carKey("theirs", "name") to """{"name":"Theirs"}""", carKey("theirs", "odometer") to """{"told":{"miles":9,"at":5}}"""), arriving = Arriving(theirs) { false })
        val car = phone.garage().cars.single()
        assertEquals(CarId("mine") to "Theirs", car.id to car.name)
        assertEquals(told(9, 5), car.odometers.told)
        phone.take(remove = setOf(carKey("theirs")))
        assertEquals(listOf(CarId("mine")), phone.gone)
    }
}
