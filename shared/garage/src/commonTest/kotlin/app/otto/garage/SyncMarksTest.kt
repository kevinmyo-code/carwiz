package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.sync.Arriving
import app.otto.sync.PartKey
import app.otto.sync.PartsChange
import app.otto.sync.SyncMarks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private const val MARKS = """{"account":"user-1","keyId":"key-1","build":"build-1","head":7,"seen":{"record-1":"digest-1"}}"""

@OptIn(ExperimentalCoroutinesApi::class)
class SyncMarksTest {
    private val car = parts(carKey("a") to "{}", carKey("a", "name") to """{"name":"A"}""")

    private suspend fun marksOf(text: String): SyncMarks? = SyncedPhone(MemoryFile(text)).marks()

    @Test
    fun theMarksAndThePartsTheyDescribeGoInOneWrite() = runTest {
        val phone = SyncedPhone()
        lateinit var described: Set<Any>
        assertNotNull(phone.synced.update(Arriving.Nothing) { PartsChange(car, emptySet()) { someMarks.also { _ -> described = it.keys } } })
        assertEquals<Set<Any>>(car.keys, described)
        assertEquals(1, phone.file.writes)
        assertEquals("""{"cars":[{"id":"a","name":"A","nameByOtto":false}],"selected":"a","introduced":false,"sync":$MARKS}""", phone.file.text)
        assertEquals(someMarks, phone.reopened().marks())
        assertEquals(car, phone.reopened().parts())
    }

    @Test
    fun theMarksDescribeWhatArrivedAlsoWhenTheGaragesOwnRulesDropItAtOnce() = runTest {
        fun scan(at: Int) = Scan(ms(at.toLong()), bareScan.reads)
        fun diagnosis(at: Int) = openDiagnosis.copy(call = ms(at.toLong()), codes = setOf(dtc("P0${at.toString().padStart(3, '0')}")))
        val full = bareCar.copy(
            told = CarDetails.None.copy(make = "Honda"),
            scans = List(SavedCar.SCANS_KEPT) { scan(at = 100 + it) },
            diagnoses = List(Diagnosis.MOST_PER_CAR) { diagnosis(at = 100 + it) },
        )
        val arriving = SyncedPhone().holds(Garage(listOf(bareCar.copy(notKnown = mapOf(CriticalDetail.Make to ms(5)), scans = listOf(scan(at = 5)), diagnoses = listOf(diagnosis(at = 5)))))).parts()
        val phone = SyncedPhone().holds(Garage(listOf(full)))
        lateinit var described: Set<PartKey>
        assertNotNull(phone.synced.update(Arriving.Nothing) { PartsChange(arriving, emptySet()) { someMarks.also { _ -> described = it.keys } } })
        assertEquals(full, phone.garage().cars.single())
        assertEquals(arriving.keys - carKey("bare"), described - phone.parts().keys)
    }

    @Test
    fun aChangeOfTheMarksAloneIsWrittenAndNoChangeIsNot() = runTest {
        val phone = SyncedPhone()
        phone.take(car)
        assertTrue(phone.take(marks = someMarks.copy(head = 8)))
        assertEquals(8, phone.reopened().marks()?.head)
        assertTrue(phone.take(marks = someMarks.copy(head = 8)))
        assertEquals(2, phone.file.writes)
        assertTrue(phone.take(marks = null))
        assertNull(phone.reopened().marks())
    }

    @Test
    fun remarkingChangesTheMarksAloneAndNullLeavesThem() = runTest {
        val phone = SyncedPhone()
        phone.take(car)
        assertTrue(phone.synced.remark { it?.copy(signedOut = true) })
        val reopened = phone.reopened()
        assertEquals(someMarks.copy(signedOut = true), reopened.marks())
        assertEquals(car, reopened.parts())
        assertEquals(false, phone.synced.remark { null })
        assertEquals(2, phone.file.writes)
        phone.file.full = true
        assertEquals(false, phone.synced.remark { SyncMarks("user-2") })
    }

    @Test
    fun aSaveByTheUserKeepsTheMarks() = runTest {
        val phone = SyncedPhone()
        phone.take(car)
        phone.saved.update { it.rename(CarId("a"), "B") }
        assertEquals(someMarks, phone.marks())
        val reopened = phone.reopened()
        assertEquals(someMarks, reopened.marks())
        reopened.saved.update { it.rename(CarId("a"), "C") }
        assertEquals(someMarks, reopened.reopened().marks())
    }

    @Test
    fun theWholeGarageKeepsItsMarksAcrossARestart() = runTest {
        val phone = SyncedPhone().holds(wholeGarage)
        phone.take()
        assertEquals(someMarks, phone.reopened().marks())
    }

    @Test
    fun anOldFileLoadsWithNoMarks() = runTest {
        val phone = SyncedPhone(MemoryFile("""{"cars":[{"id":"a","name":"A"}],"selected":"a","introduced":true}"""))
        assertNull(phone.marks())
        assertEquals(emptyList(), phone.saved.problems.value)
        assertEquals(emptyList(), phone.lines)
    }

    @Test
    fun aLossOfWhatDoesNotSyncKeepsTheMarks() = runTest {
        val file = """{"cars":[{"id":"a","name":"A","decode":{"outcome":"Maybe"}}],"selected":5,"adapters":{"00:11":5},"introduced":true,"user":5,"sync":$MARKS}"""
        assertEquals(someMarks, marksOf(file))
    }

    @Test
    fun anErasedGarageHasNoMarks() = runTest {
        val phone = SyncedPhone()
        phone.take(car)
        phone.saved.erase()
        assertNull(phone.marks())
        assertNull(phone.reopened().marks())
        assertEquals(emptyMap(), phone.parts())
    }

    @Test
    fun anUpdateThatWaitsWhileTheGarageIsErasedSeesNoMarks() = runTest {
        val file = MemoryFile()
        val writes = GatedWrites(file)
        val phone = SyncedPhone(file, writes)
        phone.take(car)
        writes.hold()
        backgroundScope.launch { phone.saved.erase() }
        runCurrent()
        val seen = CompletableDeferred<Pair<Any, SyncMarks?>>()
        val update = async { phone.synced.update(Arriving.Nothing) { kept -> null.also { seen.complete(kept.parts to kept.marks) } } }
        runCurrent()
        writes.release()
        assertEquals(emptyMap<Any, Any>() to null, seen.await())
        assertNull(update.await())
    }

    @Test
    fun anUpdateThatTheEraseOvertakesIsNotSavedAndLeavesNoMarks() = runTest {
        val file = MemoryFile()
        val writes = GatedWrites(file)
        val phone = SyncedPhone(file, writes)
        writes.hold()
        val update = async { phone.take(car) }
        runCurrent()
        assertFailsWith<IllegalStateException> { phone.saved.erase() }
        writes.release()
        assertEquals(false, update.await())
        assertNull(phone.marks())
        assertNull(phone.reopened().marks())
        assertEquals(Garage(), phone.garage())
    }

    @Test
    fun aFailedWriteKeepsTheChangeAndItsMarksTogetherAndTellsNoOne() = runTest {
        val phone = SyncedPhone()
        phone.file.full = true
        assertEquals(false, phone.take(car))
        assertNull(phone.saved.notSaved.value)
        assertEquals(car, phone.parts())
        assertEquals(someMarks, phone.marks())
        assertEquals(false, phone.take())
        phone.file.full = false
        assertTrue(phone.take())
        assertEquals(car, phone.reopened().parts())
        assertEquals(someMarks, phone.reopened().marks())
    }

    @Test
    fun aStopChangesNothingAndWritesNothing() = runTest {
        val phone = SyncedPhone()
        phone.take(car)
        assertNull(phone.synced.update(Arriving.Nothing) { null })
        assertEquals(1, phone.file.writes)
        assertEquals(someMarks, phone.marks())
    }

    @Test
    fun aGarageThatCannotBeReadIsNotSynced() = runTest {
        val broken = object : TextFile {
            override suspend fun read(): String? = error("the disk is gone")

            override suspend fun write(text: String) = error("nothing may be written")
        }
        val phone = SyncedPhone(writes = broken)
        assertNull(phone.synced.read())
        assertNull(phone.synced.update(Arriving.Nothing) { error("nothing to change") })
        assertEquals(2, phone.lines.size)
    }

    @Test
    fun everyChangeOfTheGarageIsAnEdit() = runTest {
        val phone = SyncedPhone()
        val edits = mutableListOf<Unit>()
        backgroundScope.launch { phone.synced.edits.collect { edits += it } }
        runCurrent()
        assertEquals(0, edits.size)
        phone.saved.load()
        runCurrent()
        val loaded = edits.size
        phone.saved.update { it.introduce() }
        runCurrent()
        assertEquals(loaded + 1, edits.size)
        assertNotNull(phone.synced.edits.first())
    }
}
