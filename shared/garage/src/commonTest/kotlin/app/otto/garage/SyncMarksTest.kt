package app.otto.garage

import app.otto.model.CarId
import app.otto.sync.Arriving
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
    private val car = parts(carKey("a") to """{"name":"A"}""")

    private suspend fun marksOf(text: String): SyncMarks? = SyncedPhone(MemoryFile(text)).marks()

    @Test
    fun theMarksAndThePartsTheyDescribeGoInOneWrite() = runTest {
        val phone = SyncedPhone()
        lateinit var described: Set<Any>
        assertTrue(phone.synced.update(Arriving.Nothing) { PartsChange(car, emptySet()) { someMarks.also { _ -> described = it.keys } } })
        assertEquals(setOf<Any>(carKey("a")), described)
        assertEquals(1, phone.file.writes)
        assertEquals("""{"cars":[{"id":"a","name":"A"}],"selected":"a","introduced":false,"sync":$MARKS}""", phone.file.text)
        assertEquals(someMarks, phone.reopened().marks())
        assertEquals(car, phone.reopened().parts())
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
    fun marksThatCannotBeReadAreDroppedAndTheUserSeesNoProblem() = runTest {
        listOf("5", """{"keyId":"key-1"}""", MARKS.replace("7", "\"seven\"")).forEach { broken ->
            val phone = SyncedPhone(MemoryFile("""{"cars":[{"id":"a","name":"A"}],"introduced":true,"sync":$broken}"""))
            assertNull(phone.marks())
            assertEquals(listOf("A"), phone.garage().cars.map { it.name })
            assertEquals(emptyList(), phone.saved.problems.value)
            assertEquals(emptyList(), phone.kept.texts)
            assertEquals(listOf("dropped unreadable sync marks"), phone.lines)
        }
    }

    @Test
    fun aFileThatLoadsWithAProblemLosesItsMarksForGood() = runTest {
        val damaged = listOf(
            """"vin":"NOT-A-VIN"""",
            """"odometer":{"miles":"many"}""",
            """"carOdometer":5""",
            """"told":{"fuel":"Steam"}""",
            """"notKnown":{"Colour":5}""",
            """"maintenance":{"entries":[{"source":"App"}]}""",
            """"clears":[{"at":1}]""",
            """"diagnoses":[{"call":1}]""",
        )
        damaged.forEach { bad ->
            val phone = SyncedPhone(MemoryFile("""{"cars":[{"id":"a","name":"A",$bad}],"introduced":true,"sync":$MARKS}"""))
            assertNull(phone.marks(), bad)
            assertEquals(1, phone.saved.problems.value.size, bad)
            assertNull(phone.reopened().marks(), bad)
        }
        assertNull(marksOf("""{"cars":[{"id":"a"}],"introduced":true,"sync":$MARKS}"""))
    }

    @Test
    fun aPartThatLoadsWithALossAndNoProblemAlsoDropsTheMarks() = runTest {
        val garbledScan = """{"at":5,"vin":{"failure":"NoData"},"stored":{"value":["X9999"]},"pending":{"value":[]},"permanent":{"value":[]},"readiness":{"failure":"NoData"}}"""
        assertNull(marksOf("""{"cars":[{"id":"a","name":"A","scans":[$garbledScan]}],"introduced":true,"sync":$MARKS}"""))
        assertNull(marksOf("""{"cars":[{"id":"a","name":"A","told":{"make":"Honda","engineCode":"L15B7"}}],"introduced":true,"sync":$MARKS}"""))
        assertNull(marksOf("""{"cars":[],"introduced":"yes","sync":$MARKS}"""))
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
        assertEquals(false, update.await())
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
        assertEquals(false, phone.synced.update(Arriving.Nothing) { null })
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
        assertEquals(false, phone.synced.update(Arriving.Nothing) { error("nothing to change") })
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
