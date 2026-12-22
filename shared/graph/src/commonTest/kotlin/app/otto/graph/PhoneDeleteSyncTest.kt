package app.otto.graph

import app.otto.garage.deleteService
import app.otto.garage.logService
import app.otto.model.CarId
import app.otto.sync.StoreName
import app.otto.sync.SyncState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PhoneDeleteSyncTest {
    private val cloud = Cloud()

    private suspend fun TestScope.twoPhones(first: suspend SyncedPhone.() -> Unit = {}): Pair<SyncedPhone, SyncedPhone> {
        val here = SyncedPhone(this, cloud)
        here.change { it.add(gti, "GTI") }
        here.first()
        here.signIn()
        return here to SyncedPhone(this, cloud).also { it.signIn() }
    }

    private suspend fun SyncedPhone.entries() = garage().car(gti)?.maintenance?.entries.orEmpty()

    @Test
    fun whatIsDeletedWhileSignedOutStaysOnTheOtherPhoneAndComesBackHere() = runTest {
        val (here, there) = twoPhones {
            change { it.add(e36, "E36") }
            callsAbout(e36, "It slips in third gear")
            callsAbout(gti, "It shakes above sixty")
        }
        there.drives.save(driveIn(gti))
        val notes = there.notes()
        here.signOut()
        here.change { it.delete(gti) }
        here.forgetsEverythingItRemembers()
        aWhilePasses()

        here.signIn()
        aWhilePasses()

        for (phone in listOf(here, there)) {
            assertEquals(setOf(gti, e36), phone.cars().toSet())
            assertEquals(notes, phone.notes())
        }
        assertEquals(2, notes.size)
        assertEquals(1, there.drives.startTimes(gti).size)
        assertEquals(emptyList(), there.photosRemoved)
    }

    @Test
    fun aCarThatComesBackAtTheNextSignInKeepsItsNewDrives() = runTest {
        val (here, _) = twoPhones()
        here.signOut()
        here.change { it.delete(gti) }
        here.drives.forget(gti)
        here.signIn()
        assertEquals(listOf(gti), here.cars())

        here.drives.save(driveIn(gti))

        assertEquals(1, here.drives.startTimes(gti).size)
    }

    @Test
    fun aCarDeletedAMomentBeforeTheSignOutGoesOnTheOtherPhone() = runTest {
        val (here, there) = twoPhones()

        here.change { it.delete(gti) }
        here.signOut()
        there.opensTheApp()

        assertEquals(emptyList(), there.cars())
    }

    @Test
    fun deleteMyDataEmptiesOnlyThisPhoneAndSigningInAgainBringsItAllBack() = runTest {
        val (here, there) = twoPhones { callsAbout(gti, "It shakes above sixty") }
        val notes = there.notes()

        assertEquals(DeletionEnd.Deleted(ServerPart.NoInstallKnown, accountKeepsCopy = true), here.deletesItsData())
        aWhilePasses()
        there.opensTheApp()
        assertEquals(emptyList<CarId>() to emptySet(), here.cars() to here.notes())
        assertEquals(SyncState.Off, here.sync.state.value)
        assertEquals(listOf(gti) to notes, there.cars() to there.notes())

        here.signIn()
        assertEquals(listOf(gti) to notes, here.cars() to here.notes())
        assertEquals(1, notes.size)
    }

    private suspend fun TestScope.landsWithNoAnswer(here: SyncedPhone, there: SyncedPhone, change: suspend SyncedPhone.() -> Unit) {
        here.install.losesTheNextPushAnswer = true
        here.change()
        advanceTimeBy(11.seconds)
        assertEquals(SyncState.Waiting, here.sync.state.value)
        there.opensTheApp()
    }

    @Test
    fun aNewCarDeletedOnTheOtherPhoneAfterALostAnswerStaysDeleted() = runTest {
        val (here, there) = twoPhones()
        landsWithNoAnswer(here, there) { change { it.add(e36, "E36") } }
        assertEquals(setOf(gti, e36), there.cars().toSet())

        there.change { it.delete(e36) }
        there.opensTheApp()
        aWhilePasses()

        assertEquals(listOf(gti), here.cars())
        assertEquals(listOf(gti), there.cars())
    }

    @Test
    fun aNewEntryDeletedOnTheOtherPhoneAfterALostAnswerStaysDeleted() = runTest {
        val (here, there) = twoPhones()
        landsWithNoAnswer(here, there) { change { it.logService(gti, oilChange) } }
        val entry = there.entries().single()

        there.change { it.deleteService(gti, entry) }
        there.opensTheApp()
        aWhilePasses()

        assertEquals(emptyList(), here.entries())
        assertEquals(emptyList(), there.entries())
    }

    @Test
    fun notesForgottenOnTheOtherPhoneAfterALostAnswerStayForgotten() = runTest {
        val (here, there) = twoPhones()
        landsWithNoAnswer(here, there) { callsAbout(gti, "My son drives it now") }
        assertEquals(1, there.notes().size)

        there.forgetsEverythingItRemembers()
        there.opensTheApp()
        aWhilePasses()

        assertEquals(emptySet(), here.notes())
        assertEquals(emptySet(), there.notes())
    }

    @Test
    fun aRenameOnTheOtherPhoneAfterALostAnswerHolds() = runTest {
        val (here, there) = twoPhones()
        landsWithNoAnswer(here, there) { change { it.rename(gti, "Moms car") } }
        assertEquals("Moms car", there.garage().car(gti)?.name)

        there.change { it.rename(gti, "Track car") }
        there.opensTheApp()
        aWhilePasses()

        assertEquals("Track car", here.garage().car(gti)?.name)
        assertEquals("Track car", there.garage().car(gti)?.name)
    }

    @Test
    fun notesForgottenWhileTheGarageIsFullGoOnTheOtherPhone() = runTest {
        val (here, there) = twoPhones { callsAbout(gti, "It shakes above sixty") }
        here.install.fullStore = StoreName.Garage
        here.change { it.logService(gti, oilChange) }
        here.forgetsEverythingItRemembers()

        aWhilePasses()
        there.opensTheApp()

        assertEquals(SyncState.Full, here.sync.state.value)
        assertEquals(emptySet(), there.notes())
    }
}
