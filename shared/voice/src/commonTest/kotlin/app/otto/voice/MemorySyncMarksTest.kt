package app.otto.voice

import app.otto.sync.Arriving
import app.otto.sync.PartsChange
import app.otto.sync.SyncMarks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private const val MARKS = """{"account":"user-1","keyId":"key-1","build":"build-1","head":7,"seen":{"record-1":"digest-1"}}"""
private const val FACT = """{"id":"night","kind":"user","text":"Night driver","learnedMs":$FIRST_CALL,"sourcesMs":[$FIRST_CALL]}"""

private class GatedMemoryFile(private val file: FakeMemoryFile) : MemoryFile by file {
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun write(text: String) {
        gate?.await()
        file.write(text)
    }

    override suspend fun delete() {
        gate?.await()
        file.delete()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MemorySyncMarksTest {
    private val fact = jsonParts(factKey("night") to FACT)

    private fun file(sync: String?) = FakeMemoryFile("""{"memories":[$FACT],"notes":[],"ledger":[]${sync?.let { ""","sync":$it""" }.orEmpty()}}""")

    @Test
    fun theMarksAndThePartsTheyDescribeGoInOneWrite() = runTest {
        val phone = MemoryPhone()
        lateinit var described: Set<Any>
        assertNotNull(phone.synced.update(Arriving.Nothing) { PartsChange(fact, emptySet()) { parts -> someMarks.also { described = parts.keys } } })
        assertEquals(setOf<Any>(factKey("night")), described)
        assertEquals(1, phone.file.writes)
        assertEquals(file(MARKS).text, phone.file.text)
        assertEquals(someMarks, phone.reopened().marks())
        assertEquals(fact, phone.reopened().parts())
    }

    @Test
    fun aChangeOfTheMarksAloneIsWrittenAndNoChangeIsNot() = runTest {
        val phone = MemoryPhone()
        phone.take(fact)
        assertTrue(phone.take(marks = someMarks.copy(head = 8)))
        assertEquals(8, phone.reopened().marks()?.head)
        assertTrue(phone.take(marks = someMarks.copy(head = 8)))
        assertEquals(2, phone.file.writes)
        assertTrue(phone.take(marks = null))
        assertNull(phone.reopened().marks())
    }

    @Test
    fun remarkingChangesTheMarksAloneAndNullLeavesThem() = runTest {
        val phone = MemoryPhone()
        phone.take(fact)
        assertTrue(phone.synced.remark { it?.copy(signedOut = true) })
        val reopened = phone.reopened()
        assertEquals(someMarks.copy(signedOut = true), reopened.marks())
        assertEquals(fact, reopened.parts())
        assertEquals(false, phone.synced.remark { null })
        assertEquals(2, phone.file.writes)
    }

    @Test
    fun everySaveByACallOrTheUserKeepsTheMarks() = runTest {
        val phone = MemoryPhone()
        phone.take(fact)
        val saves: List<Pair<String, suspend (MemoryPhone) -> Unit>> = listOf(
            "a call" to { it.hears(today, MemoryChange.Learn(MemoryKind.AboutCar, "Runs winter tyres")) },
            "remembering switched off" to {
                it.book.track(aCall(today + 1.days, question = "Does it still shake above sixty"))
                it.book.skippedPending(MemoryStore.SWITCHED_OFF)
            },
            "a forgotten note" to { it.book.forget(MemoryItem.Note(today)) },
            "a deleted call" to { it.book.forgetCall(today) },
            "a deleted car" to { it.book.forgetCar(gtiId) },
            "forget everything" to { it.book.forgetEverything() },
            "every call deleted" to { it.book.forgetAllCalls() },
        )
        saves.forEach { (what, save) ->
            val before = phone.file.text
            save(phone)
            assertEquals(someMarks, phone.marks(), what)
            assertEquals(someMarks, phone.reopened().marks(), what)
            if (what in setOf("a call", "forget everything", "every call deleted")) assertNotEquals(before, phone.file.text, what)
        }
        val left = phone.reopened().store()
        assertEquals(Triple(emptyList(), emptyList(), emptyMap()), Triple(left.memories, left.notes, left.profile))
    }

    @Test
    fun forgettingEverythingDeletesItOnEveryPhone() = runTest {
        val account = MemoryAccount()
        val (one, two) = listOf(phoneHolding(wholeMemory), MemoryPhone())
        account.sync(one, two)
        assertEquals(one.parts(), two.parts())
        listOf(one, two).forEach { it.now = today + 1.hours }
        two.book.forgetEverything()
        account.sync(two, one)
        assertEquals(setOf(forgotEverythingKey), one.parts().keys)
        assertEquals(one.parts(), two.parts())
    }

    @Test
    fun aWipeDropsTheMarks() = runTest {
        val phone = MemoryPhone()
        phone.take(fact)
        assertTrue(phone.book.wipe())
        assertNull(phone.marks())
        phone.hears(today)
        assertNull(phone.reopened().marks())
    }

    @Test
    fun anUpdateThatWaitsWhileTheMemoryIsWipedSeesNoMarks() = runTest {
        val file = FakeMemoryFile()
        val gated = GatedMemoryFile(file)
        val phone = MemoryPhone(file, gated)
        phone.take(fact)
        gated.gate = CompletableDeferred()
        val wipe = async { phone.book.wipe() }
        runCurrent()
        var seen: Pair<Any, SyncMarks?>? = null
        val update = async { phone.synced.update(Arriving.Nothing) { kept -> null.also { seen = kept.parts to kept.marks } } }
        runCurrent()
        assertNull(seen)
        gated.gate?.complete(Unit)
        assertTrue(wipe.await())
        assertNull(update.await())
        assertEquals(emptyMap<Any, Any>() to null, seen)
        assertNull(file.text)
    }

    @Test
    fun aFailedWriteChangesNeitherTheMemoryNorTheMarks() = runTest {
        val phone = MemoryPhone()
        phone.file.writeFails = true
        assertEquals(false, phone.take(fact))
        assertEquals(emptyMap(), phone.parts())
        assertNull(phone.marks())
        phone.file.writeFails = false
        assertTrue(phone.take(fact))
        assertEquals(someMarks, phone.reopened().marks())
    }

    @Test
    fun aCancelInTheMiddleOfAWriteLeavesTheDiskAndTheMemoryAgreeing() = runTest {
        val file = FakeMemoryFile()
        val gated = GatedMemoryFile(file).apply { gate = CompletableDeferred() }
        val phone = MemoryPhone(file, gated)
        val saving = launch { phone.take(fact) }
        runCurrent()
        saving.cancel()
        gated.gate?.complete(Unit)
        saving.cancelAndJoin()
        assertEquals(fact to someMarks, phone.parts() to phone.marks())
        assertEquals(fact to someMarks, phone.reopened().let { it.parts() to it.marks() })
    }

    @Test
    fun aStopChangesNothingAndWritesNothing() = runTest {
        val phone = phoneHolding(memoryOf(userFact("Old", today - 400.days), userFact("New")), someMarks)
        assertNull(phone.synced.update(Arriving.Nothing) { null })
        assertEquals(0, phone.file.writes)
        assertEquals(2, phone.parts().size)
        assertEquals(someMarks, phone.marks())
    }

    @Test
    fun anOldFileLoadsWithNoMarks() = runTest {
        val phone = MemoryPhone(file(sync = null))
        assertNull(phone.marks())
        assertEquals(fact, phone.parts())
        assertEquals(emptyList(), phone.lines)
    }

    @Test
    fun marksThatCannotBeReadKeepTheirOwnerAndTheMemoriesLoad() = runTest {
        val broken = mapOf(
            "5" to SyncMarks.OwnerUnknown,
            "\"x\"" to SyncMarks.OwnerUnknown,
            "[]" to SyncMarks.OwnerUnknown,
            """{"keyId":"key-1"}""" to SyncMarks.OwnerUnknown,
            MARKS.replace("\"user-1\"", "\"\"").replace("7", "\"seven\"") to SyncMarks.OwnerUnknown,
            MARKS.replace("\"user-1\"", "[]") to SyncMarks.OwnerUnknown,
            MARKS.replace("7", "\"seven\"") to SyncMarks("user-1"),
            MARKS.replace("\"digest-1\"", "{}") to SyncMarks("user-1"),
        )
        broken.forEach { (saved, marks) ->
            val phone = MemoryPhone(file(saved))
            assertEquals(marks, phone.marks(), saved)
            assertEquals(fact, phone.parts(), saved)
            assertNull(phone.copy.text, saved)
            assertEquals(1, phone.lines.size, saved)
        }
    }

    @Test
    fun aDamagedMemoryOffersNothingAndHealsFromTheAccount() = runTest {
        val phone = MemoryPhone(FakeMemoryFile("""{"memories":[{"id":"night"}],"notes":[],"ledger":[],"sync":$MARKS}"""))
        val damaged = phone.file.text
        assertEquals(emptyMap(), phone.parts())
        assertNull(phone.marks())
        assertNull(phone.copy.text)
        assertTrue(phone.take(fact))
        assertEquals(damaged, phone.copy.text)
        assertEquals(fact, phone.reopened().parts())
        assertEquals(someMarks, phone.reopened().marks())
    }

    @Test
    fun aDamagedMemoryThatIsEmptiedBeforeItHealsIsEmptiedOnEveryPhone() = runTest {
        val empties: List<Pair<String, suspend (MemoryBook) -> Boolean>> = listOf("forget everything" to { it.forgetEverything() }, "every call deleted" to { it.forgetAllCalls() })
        empties.forEach { (what, empty) ->
            val phone = MemoryPhone(FakeMemoryFile("""{"memories":[{"id":"night"}],"notes":[],"ledger":[],"sync":$MARKS}"""))
            assertTrue(empty(phone.book), what)
            assertEquals(someMarks, phone.reopened().marks(), what)
            assertEquals(setOf(forgotEverythingKey), phone.reopened().parts().keys, what)
            assertNull(phone.copy.text, what)
        }
    }

    @Test
    fun aDamagedFileWithNoReadableMarksIsEmptiedWithoutThem() = runTest {
        listOf("{not json", "[]", "5", """{"memories":5}""", """{"memories":5,"sync":null}""", """{"memories":5,"sync":"x"}""").forEach { damaged ->
            val phone = MemoryPhone(FakeMemoryFile(damaged))
            assertTrue(phone.book.forgetEverything(), damaged)
            assertNull(phone.reopened().marks(), damaged)
            assertEquals(emptyMap(), phone.reopened().parts(), damaged)
        }
    }

    @Test
    fun aDamagedMemoryIsReplacedEvenWhenNothingArrives() = runTest {
        val phone = MemoryPhone(FakeMemoryFile("{not json"))
        assertTrue(phone.take(marks = null))
        assertEquals(emptyMap(), phone.reopened().parts())
        assertEquals("""{"memories":[],"notes":[],"ledger":[]}""", phone.file.text)
    }

    @Test
    fun aStopOrACopyThatFailsLeavesTheDamagedFile() = runTest {
        val phone = MemoryPhone(FakeMemoryFile("{not json"))
        assertNull(phone.synced.update(Arriving.Nothing) { null })
        assertNull(phone.copy.text)
        phone.copy.fails = true
        assertEquals(false, phone.take(fact))
        assertEquals("{not json", phone.file.text)
        assertEquals(emptyMap(), phone.parts())
    }

    @Test
    fun aSaveByACallThatReplacesADamagedFileDropsItsMarks() = runTest {
        val phone = MemoryPhone(FakeMemoryFile("""{"memories":5,"notes":[],"ledger":[],"sync":$MARKS}"""))
        phone.hears(today)
        assertNull(phone.reopened().marks())
        assertEquals(setOf(noteKeyAt(today.toEpochMilliseconds())), phone.reopened().parts().keys)
    }

    @Test
    fun aFileThatCannotBeOpenedStopsTheSyncUntilItCanBe() = runTest {
        val phone = MemoryPhone(file(MARKS).apply { readFails = true })
        assertNull(phone.synced.read())
        assertNull(phone.synced.update(Arriving.Nothing) { error("nothing may be asked") })
        phone.file.readFails = false
        assertEquals(someMarks, phone.marks())
        assertEquals(fact, phone.parts())
        assertNull(phone.copy.text)
    }

    @Test
    fun theLogNamesNoMemoryAndNoId() = runTest {
        val phone = MemoryPhone(FakeMemoryFile("""{"memories":[{"id":"secret-id","kind":"dream","text":"Night driver","learnedMs":5,"sourcesMs":[5]}],"notes":[],"ledger":[]}"""))
        phone.take(fact)
        assertTrue(phone.lines.isNotEmpty())
        assertTrue(phone.lines.none { "secret-id" in it || "Night driver" in it }, phone.lines.toString())
    }

    @Test
    fun everyChangeOfTheMemoryIsAnEdit() = runTest {
        val phone = MemoryPhone()
        var edits = 0
        backgroundScope.launch { phone.synced.edits.collect { edits++ } }
        runCurrent()
        assertEquals(0, edits)
        phone.book.load()
        runCurrent()
        val loaded = edits
        phone.book.track(aCall(today))
        runCurrent()
        assertTrue(edits > loaded)
    }
}
