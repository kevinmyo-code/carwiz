package app.otto.voice

import app.otto.model.Vin
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ManageCarAskTest {
    private val corollaVin = Vin.parse("2T1BURHE0JC000001")!!
    private val deleteAccord = arrayOf("action" to "delete", "car" to "Accord")
    private val vinForGti = arrayOf("action" to "set_vin", "vin" to "2T1-BURHE0 JC 000001")

    @Test
    fun theFirstDeleteCallDeletesNothingAndSaysWhatGoes() = runTest {
        val call = ManageCarCall(this)
        val told = call.manage(*deleteAccord, saying = "Delete the Accord.")
        assertContains(told, "Not deleted yet.")
        assertContains(told, "the Accord")
        assertContains(told, "\"Delete it?\"")
        assertEquals(listOf(gti, accord, truck), call.cars.cars)
        assertEquals(listOf("manage_car delete asked"), call.log)
    }

    @Test
    fun aPlainYesOnTheNextTurnDeletesTheCar() = runTest {
        val call = ManageCarCall(this)
        call.manage(*deleteAccord)
        assertEquals("Deleted the Accord, with everything the app kept about it.", call.manage(*deleteAccord, saying = "Yes, delete it."))
        assertEquals(listOf(gti, truck), call.cars.cars)
        assertEquals(listOf("manage_car delete asked", "manage_car delete outcome=Done"), call.log)
    }

    @Test
    fun deletingTheCarOfTheCallSaysWhichCarItIsAboutNow() = runTest {
        val call = ManageCarCall(this, FakeOwnCars(gti, accord))
        call.manage("action" to "delete")
        assertContains(call.manage("action" to "delete", saying = "Yes."), "This call is now about the Accord.")
        call.manage("action" to "delete")
        assertContains(call.manage("action" to "delete", saying = "Yes."), "The garage is empty now.")
    }

    @Test
    fun whatCouldNotBeRemovedWithTheCarIsTold() = runTest {
        val call = ManageCarCall(this)
        call.cars.leftBehind = setOf(CarLeftBehind.Notes, CarLeftBehind.Photo)
        call.manage(*deleteAccord)
        assertEquals("Deleted the Accord, but its call notes and its photo could not be removed. Tell the user.", call.manage(*deleteAccord, saying = "Yes."))
    }

    @Test
    fun nothingRunsWithoutAPlainYesOnTheVeryNextTurn() = runTest {
        listOf(deleteAccord, vinForGti).forEach { action ->
            val held = ManageCarCall(this)
            held.manage(*action)
            held.manage(*action, saying = "Yes, but wait.")
            val late = ManageCarCall(this)
            late.manage(*action)
            late.says("How old is it?")
            late.manage(*action, saying = "Yes.")
            val sameTurn = ManageCarCall(this)
            sameTurn.says("Yes.", sameTurn.manageCar(*action), sameTurn.manageCar(*action))
            val voided = ManageCarCall(this)
            voided.manage(*action)
            voided.interrupted()
            voided.manage(*action, saying = "Yes.")
            listOf(held, late, sameTurn, voided).forEach {
                assertEquals(listOf(gti, accord, truck), it.cars.cars)
                assertEquals(emptyMap(), it.cars.vins)
            }
            assertContains(voided.log, "manage_car voided")
        }
    }

    @Test
    fun aYesToOneCarOrVinDoesNotCoverAnother() = runTest {
        val call = ManageCarCall(this)
        call.manage(*deleteAccord)
        assertContains(call.manage("action" to "delete", "car" to "GTI", saying = "Yes."), "Not deleted yet.")
        call.manage(*vinForGti)
        assertContains(call.manage("action" to "set_vin", "vin" to "2T1BURHE0JC000002", saying = "Yes."), "Not saved yet.")
        call.manage(*vinForGti)
        assertContains(call.manage("action" to "delete", saying = "Yes."), "Not deleted yet.")
        assertEquals(listOf(gti, accord, truck), call.cars.cars)
        assertEquals(emptyMap(), call.cars.vins)
    }

    @Test
    fun aVinIsReadBackOneCharacterAtATimeAndSavedOnAPlainYes() = runTest {
        val call = ManageCarCall(this)
        val asked = call.manage(*vinForGti)
        assertContains(asked, "Not saved yet.")
        assertContains(asked, "2 T 1 B U R H E 0 J C 0 0 0 0 0 1")
        assertEquals(emptyMap(), call.cars.vins)
        assertContains(call.manage(*vinForGti, saying = "Yes, that's right."), "Saved: the GTI now has that VIN.")
        assertEquals(mapOf(gti.id to corollaVin), call.cars.vins)
    }

    @Test
    fun aVinThatCannotBeSavedIsRefusedWithoutAsking() = runTest {
        val call = ManageCarCall(this)
        assertContains(call.manage("action" to "set_vin", "vin" to "2T1BURHE0JC"), "Nothing was saved: that is not a VIN, which has 17 letters and digits and never I, O, or Q. It had 11.")
        assertContains(call.manage("action" to "set_vin"), "Nothing was saved: ask the user to read out the VIN")
        call.cars.vins[accord.id] = corollaVin
        assertContains(call.manage(*vinForGti), "Nothing was saved: another car in the garage already has that VIN.")
        assertContains(call.manage("action" to "set_vin", "car" to "Accord", "vin" to corollaVin.value), "Nothing to change: the Accord already has that VIN.")
        call.cars.readFromCar += truck.id
        assertContains(call.manage("action" to "set_vin", "car" to "Ford", "vin" to "2T1BURHE0JC000009"), "Nothing was saved: the 2016 Ford F-150 gave its own VIN to the adapter, and that one stays.")
        assertEquals(emptyList(), call.log)
    }

    @Test
    fun aVinTheCarGaveBetweenTheAskAndTheYesWins() = runTest {
        val call = ManageCarCall(this)
        call.manage(*vinForGti)
        call.cars.readFromCar += gti.id
        assertContains(call.manage(*vinForGti, saying = "Yes."), "Nothing was saved: the GTI gave its own VIN")
        assertEquals(emptyMap(), call.cars.vins)
    }
}
