package app.otto.graph

import app.otto.garage.logService
import app.otto.model.CarId
import app.otto.model.UserName
import app.otto.model.Vin
import app.otto.sync.SyncState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PhoneSyncTest {
    private val cloud = Cloud()

    private fun TestScope.phone(remembers: Boolean = true) = SyncedPhone(this, cloud, remembers)

    @Test
    fun theNextPhoneGetsTheCarsTheLogbookTheNotesAndTheName() = runTest {
        val old = phone()
        old.change { it.add(gti, "GTI").logService(gti, oilChange).name(UserName.Known("Sam")) }
        old.callsAbout(gti, "It shakes above sixty")
        old.signIn()

        val new = phone()
        new.signIn()

        assertEquals(listOf("GTI"), new.garage().cars.map { it.name })
        assertEquals(listOf(oilChange), new.garage().cars.single().maintenance.entries)
        assertEquals(setOf<Pair<CarId?, String>>(gti to "It shakes above sixty"), new.notes())
        assertEquals(UserName.Known("Sam"), new.garage().userName)
        assertEquals(SyncState.InStep, new.sync.state.value)
    }

    @Test
    fun aNoteAboutACarThatBothPhonesHadIsAboutEachPhonesOwnCar() = runTest {
        val old = phone()
        old.change { it.add(gti, "GTI", vin) }
        old.callsAbout(gti, "It shakes above sixty")
        old.signIn()

        val sameGti = CarId("gti-on-the-next-phone")
        val new = phone()
        new.change { it.add(sameGti, "GTI", vin) }
        new.callsAbout(sameGti, "The belt was done in May")
        new.signIn()
        aWhilePasses()

        assertEquals(listOf(sameGti), new.garage().cars.map { it.id })
        assertEquals(setOf<Pair<CarId?, String>>(sameGti to "It shakes above sixty", sameGti to "The belt was done in May"), new.notes())
        assertEquals(setOf<Pair<CarId?, String>>(gti to "It shakes above sixty", gti to "The belt was done in May"), old.notes())
    }

    @Test
    fun aCarDeletedOnOnePhoneLeavesTheOtherWithAllThatWasKeptOfIt() = runTest {
        val here = phone()
        here.change { it.add(gti, "GTI").add(e36, "E36") }
        here.signIn()
        val there = phone()
        there.signIn()
        there.callsAbout(gti, "It shakes above sixty")
        there.callsAbout(e36, "It slips in third gear")
        there.drives.save(driveIn(gti))
        there.drives.save(driveIn(e36))
        aWhilePasses()

        here.change { it.delete(gti) }
        aWhilePasses()

        assertEquals(listOf(e36), there.garage().cars.map { it.id })
        assertEquals(setOf<Pair<CarId?, String>>(e36 to "It slips in third gear"), there.notes())
        assertEquals(emptyList(), there.drives.startTimes(gti))
        assertEquals(1, there.drives.startTimes(e36).size)
        assertEquals(listOf(gti), there.photosRemoved)
    }

    @Test
    fun aNameThatOttoLearnsReachesTheOtherPhoneWhenItsAppIsOpened() = runTest {
        val here = phone()
        here.signIn()
        val there = phone()
        there.signIn()

        here.change { it.name(UserName.Known("Sam")) }
        aWhilePasses()
        there.opensTheApp()

        assertEquals(UserName.Known("Sam"), there.garage().userName)
    }

    @Test
    fun signingOutKeepsTheCarsHereAndStopsSync() = runTest {
        val here = phone()
        here.change { it.add(gti, "GTI") }
        here.signIn()
        val there = phone()
        there.signIn()

        there.signOut()
        here.change { it.add(e36, "E36") }
        aWhilePasses()

        assertEquals(listOf(gti), there.garage().cars.map { it.id })
        assertEquals(SyncState.Off, there.sync.state.value)
    }

    @Test
    fun aPhoneThatRemembersNothingSyncsItsCars() = runTest {
        val old = phone(remembers = false)
        old.change { it.add(gti, "GTI") }
        old.signIn()

        val new = phone(remembers = false)
        new.signIn()

        assertEquals(listOf(gti), new.garage().cars.map { it.id })
    }

    private companion object {
        val vin = checkNotNull(Vin.parse("WVWZZZ1KZAW000001"))
    }
}
