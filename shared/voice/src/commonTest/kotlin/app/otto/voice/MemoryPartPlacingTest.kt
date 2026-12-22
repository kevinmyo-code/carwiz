package app.otto.voice

import app.otto.model.CarId
import app.otto.sync.Arriving
import app.otto.sync.PartsChange
import app.otto.sync.partKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class MemoryPartPlacingTest {
    private val sharedGti = FakeAccountCars(mapOf(gtiId to "account-gti"))

    @Test
    fun aWholeMemoryComesOutOfAnEmptyPhoneTheSame() = runTest {
        val sent = phoneHolding(wholeMemory).parts()
        val phone = MemoryPhone()
        assertTrue(phone.take(sent))
        assertEquals(sent, phone.parts())
        assertEquals(sent, phone.reopened().parts())
        assertEquals(wholeMemory.memories.map { it.id to it.text }, phone.store().memories.map { it.id to it.text })
        assertEquals(wholeMemory.notes to wholeMemory.profile, phone.store().notes to phone.store().profile)
        assertEquals(emptyMap(), phone.store().ledger)
    }

    @Test
    fun placingWhatIsHereAlreadyWritesNothing() = runTest {
        val phone = phoneHolding(wholeMemory, someMarks)
        assertTrue(phone.take(phone.parts()))
        assertEquals(0, phone.file.writes)
        assertEquals(wholeMemory.ledger, phone.store().ledger)
    }

    @Test
    fun aPartThatIsHereIsReplacedWhereItIsAndANewOneGoesBehind() = runTest {
        val phone = phoneHolding(wholeMemory)
        val changed = winterTyres.copy(text = "Runs summer tyres", wordings = winterTyres.wordings.map { it.copy(text = "Runs summer tyres") })
        val new = userFact("Has a dog", callAt(FIRST_CALL))
        val note = CallNote(callAt(FIRST_CALL), gtiId, "Changed")
        val late = CallNote(callAt(THIRD_CALL), gtiId, "Late")
        val tools = ProfileTrait(ProfileChoice.FullGarage, callAt(SECOND_CALL))
        val arriving = MemoryStore(listOf(new, changed), listOf(late, note), emptyMap(), mapOf(ProfileSlot.Tools to tools))
        phone.take(phoneHolding(arriving).parts())
        assertEquals(listOf(nightDriver, changed, shaking, fixedSqueal, beforeWordings, new), phone.store().memories)
        assertEquals(listOf(note, wholeMemory.notes[1], late), phone.store().notes)
        assertEquals(everyTrait + (ProfileSlot.Tools to tools), phone.store().profile)
    }

    @Test
    fun removedPartsGoAndTheRestStays() = runTest {
        val all = phoneHolding(wholeMemory).parts()
        all.keys.forEach { key ->
            val phone = phoneHolding(wholeMemory, someMarks)
            phone.take(remove = setOf(key))
            assertEquals(all - key, phone.parts(), "$key")
            assertEquals(all - key, phone.reopened().parts(), "$key after a restart")
        }
    }

    @Test
    fun removingWhatIsNotHereWritesNothing() = runTest {
        val phone = phoneHolding(wholeMemory, someMarks)
        assertTrue(phone.take(remove = setOf(factKey("other"), noteKeyAt(5), partKey("fact"), partKey("somethingNew", "night"))))
        assertEquals(0, phone.file.writes)
    }

    @Test
    fun aPartThatIsRemovedAndPutInOneStepIsTheNewOne() = runTest {
        val phone = phoneHolding(memoryOf(nightDriver))
        val new = nightDriver.copy(text = "Drives by day", sources = setOf(callAt(FIRST_CALL)), wordings = emptyList())
        phone.take(phoneHolding(memoryOf(new)).parts(), remove = setOf(factKey("night")))
        assertEquals(listOf<Remembered>(new), phone.store().memories)
    }

    @Test
    fun aCarUnderAnotherIdIsTranslatedBothWays() = runTest {
        val phone = MemoryPhone(cars = sharedGti)
        val sent = jsonParts(
            factKey("tyres") to """{"id":"tyres","kind":"car","text":"Runs winter tyres","learnedMs":$FIRST_CALL,"sourcesMs":[$FIRST_CALL],"car":"account-gti"}""",
            factKey("shake") to """{"id":"shake","kind":"issue","text":"Shakes","learnedMs":$FIRST_CALL,"sourcesMs":[$FIRST_CALL],"car":"account-gti"}""",
            noteKeyAt(FIRST_CALL) to """{"callMs":$FIRST_CALL,"car":"account-gti","text":"Asked"}""",
        )
        phone.take(sent)
        assertEquals(setOf<CarId?>(gtiId), (phone.store().memories.map { it.car } + phone.store().notes.map { it.car }).toSet())
        assertEquals(sent, phone.parts())
    }

    @Test
    fun aFactThatComesBeforeItsCarIsKeptUnderTheAccountsId() = runTest {
        val phone = MemoryPhone()
        phone.take(phoneHolding(memoryOf(winterTyres.copy(car = CarId("new-car")))).parts())
        assertEquals(CarId("new-car"), phone.store().memories.single().car)
    }

    @Test
    fun factsAndNotesMoveToTheCarHereOnceTheirCarTurnsOutToBeIt() = runTest {
        val phone = MemoryPhone()
        val early = MemoryStore(listOf(winterTyres.copy(car = CarId("account-gti"))), listOf(CallNote(callAt(FIRST_CALL), CarId("account-gti"), "Asked")), emptyMap())
        val sent = phoneHolding(early).parts()
        phone.take(sent)
        phone.cars.accountNames = sharedGti.accountNames
        phone.synced.update(Arriving.Nothing) { kept ->
            assertEquals(sent, kept.parts)
            PartsChange(emptyMap(), emptySet()) { someMarks }
        }
        val moved = phone.reopened()
        assertEquals(gtiId to gtiId, moved.store().memories.single().car to moved.store().notes.single().car)
        assertEquals(sent, moved.parts())
    }

    @Test
    fun aFactOfAnUnknownCarIsNotFiledUnderAnotherCarThatHasTheSameIdHere() = runTest {
        val phone = MemoryPhone(cars = sharedGti)
        var placed: Set<Any>? = null
        val parts = phoneHolding(memoryOf(winterTyres.copy(car = gtiId), nightDriver)).parts()
        phone.synced.update(Arriving.Nothing) { PartsChange(parts, emptySet()) { after -> null.also { placed = after.keys } } }
        assertEquals(listOf<Remembered>(nightDriver).map { it.id }, phone.store().memories.map { it.id })
        assertEquals(setOf<Any>(factKey("night")), placed)
    }

    @Test
    fun aGarageThatCannotBeReadStopsTheSyncAndNamesNoCar() = runTest {
        val phone = phoneHolding(wholeMemory, cars = FakeAccountCars(sharedGti.accountNames, fails = true))
        assertNull(phone.synced.read())
        assertNull(phone.synced.update(Arriving.Nothing) { error("nothing may be asked") })
        assertEquals(0, phone.file.writes)
        assertEquals(2, phone.lines.size)
        assertTrue(phone.lines.none { "gti" in it.lowercase() }, phone.lines.toString())
    }
}
