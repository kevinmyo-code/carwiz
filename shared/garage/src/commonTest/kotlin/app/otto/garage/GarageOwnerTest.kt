package app.otto.garage

import app.otto.sync.SyncMarks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

private const val MARKS = """{"account":"user-1","keyId":"key-1","build":"build-1","head":7,"seen":{"record-1":"digest-1"}}"""

class GarageOwnerTest {
    private val ownerAlone = SyncMarks("user-1")

    private fun phoneWith(car: String, introduced: String = "true", marks: String = MARKS) =
        SyncedPhone(MemoryFile("""{"cars":[{"id":"a","name":"A"$car}],"introduced":$introduced,"sync":$marks}"""))

    @Test
    fun aFileThatLoadsWithAProblemKeepsItsOwnerAlone() = runTest {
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
            val phone = phoneWith(",$bad")
            assertEquals(ownerAlone, phone.marks(), bad)
            assertEquals(1, phone.saved.problems.value.size, bad)
            val restarted = phone.reopened()
            assertEquals(ownerAlone, restarted.marks(), bad)
            assertEquals(emptyList(), restarted.saved.problems.value, bad)
        }
    }

    @Test
    fun aPartThatLoadsWithALossAndNoProblemKeepsItsOwnerAlone() = runTest {
        val garbledScan = """{"at":5,"vin":{"failure":"NoData"},"stored":{"value":["X9999"]},"pending":{"value":[]},"permanent":{"value":[]},"readiness":{"failure":"NoData"}}"""
        val lossy = listOf(
            phoneWith(""","scans":[$garbledScan]"""),
            phoneWith(""","told":{"make":"Honda","engineCode":"L15B7"}"""),
            phoneWith("", introduced = "\"yes\""),
        )
        lossy.forEach { phone ->
            assertEquals(ownerAlone, phone.marks())
            assertEquals(emptyList(), phone.saved.problems.value)
            assertEquals("kept only the owner of the sync marks, because a part that syncs loaded with a loss", phone.lines.last())
            assertEquals(ownerAlone, phone.reopened().marks())
        }
    }

    @Test
    fun marksThatCannotBeReadKeepTheirOwnerAndTheUserSeesNoProblem() = runTest {
        val broken = mapOf(
            MARKS.replace("7", "\"seven\"") to ownerAlone,
            """{"account":"user-1","seen":5}""" to ownerAlone,
            """{"account":"","seen":5}""" to SyncMarks.OwnerUnknown,
            """{"account":5}""" to SyncMarks.OwnerUnknown,
            """{"account":{"id":"user-1"}}""" to SyncMarks.OwnerUnknown,
            """{"keyId":"key-1"}""" to SyncMarks.OwnerUnknown,
            "5" to SyncMarks.OwnerUnknown,
            "[$MARKS]" to SyncMarks.OwnerUnknown,
        )
        broken.forEach { (marks, owner) ->
            val phone = phoneWith("", marks = marks)
            assertEquals(owner, phone.marks(), marks)
            assertEquals(listOf("A"), phone.garage().cars.map { it.name })
            assertEquals(emptyList(), phone.saved.problems.value)
            assertEquals(emptyList(), phone.kept.texts)
            assertEquals(listOf("dropped unreadable sync marks"), phone.lines)
            assertEquals(owner, phone.reopened().marks(), marks)
        }
    }

    @Test
    fun whetherTheGarageIsOnAnAccountIsKnownOnceItHasLoaded() = runTest {
        suspend fun onAnAccount(phone: SyncedPhone): List<Boolean?> = listOf(phone.saved.onAnAccount.value, phone.garage().let { phone.saved.onAnAccount.value })
        assertEquals(listOf(null, true), onAnAccount(phoneWith("")))
        assertEquals(listOf(null, true), onAnAccount(phoneWith("", marks = MARKS.replace("}}", "},\"signedOut\":true}"))))
        assertEquals(listOf(null, false), onAnAccount(phoneWith("", marks = "5")))
        assertEquals(listOf(null, false), onAnAccount(phoneWith("", marks = "null")))
        val erased = phoneWith("")
        erased.saved.erase()
        assertEquals(false, erased.saved.onAnAccount.value)
    }

    @Test
    fun theOwnerOutlivesASaveByTheUser() = runTest {
        listOf(phoneWith(""","vin":"NOT-A-VIN"""") to ownerAlone, phoneWith("", marks = "5") to SyncMarks.OwnerUnknown).forEach { (phone, owner) ->
            phone.saved.update { it.introduce().add(bareCar.id, "B") }
            assertEquals(owner, phone.reopened().marks())
        }
    }

    @Test
    fun aDamagedGarageWithUnreadableMarksKeepsTheirOwner() = runTest {
        val phone = phoneWith(""","vin":"NOT-A-VIN"""", marks = """{"account":"user-1","seen":5}""")
        assertEquals(ownerAlone, phone.marks())
        assertEquals(ownerAlone, phone.reopened().marks())
        assertEquals(SyncMarks.OwnerUnknown, phoneWith(""","vin":"NOT-A-VIN"""", marks = "5").marks())
    }

    @Test
    fun aDamagedGarageThatNeverSyncedHasNoOwner() = runTest {
        val phone = phoneWith(""","vin":"NOT-A-VIN"""", marks = "null")
        assertNull(phone.marks())
        assertNull(phone.reopened().marks())
    }

    @Test
    fun aFileThatCannotBeReadAtAllHasNoOwner() = runTest {
        listOf("{ not json", """{"cars":[{"id":"a"}],"introduced":true,"sync":$MARKS}""").forEach { text ->
            val phone = SyncedPhone(MemoryFile(text))
            assertNull(phone.marks())
            assertEquals(Garage(), phone.garage())
            assertNull(phone.reopened().marks())
        }
    }
}
