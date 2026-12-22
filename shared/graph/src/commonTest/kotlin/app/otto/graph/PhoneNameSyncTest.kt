package app.otto.graph

import app.otto.model.UserName
import app.otto.sync.StoreName
import app.otto.sync.SyncState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class PhoneNameSyncTest {
    private val cloud = Cloud()
    private val sam = UserName.Known("Sam")
    private val alex = UserName.Known("Alex")

    private fun TestScope.phone() = SyncedPhone(this, cloud)

    private suspend fun SyncedPhone.isNamed(name: UserName) = change { it.name(name) }

    @Test
    fun aSignInOnABorrowedPhoneRenamesNoOne() = runTest {
        val own = phone()
        own.isNamed(alex)
        own.signIn(ALEX)
        val borrowed = phone()
        borrowed.change { it.add(gti, "GTI") }
        borrowed.isNamed(sam)
        borrowed.signIn(SAM)
        borrowed.signOut()

        borrowed.signIn(ALEX)
        own.opensTheApp()

        assertEquals(SyncState.AnotherAccount, borrowed.sync.state.value)
        assertEquals(sam, borrowed.garage().userName)
        assertEquals(alex, own.garage().userName)

        borrowed.sync.addToThisAccount()
        aWhilePasses()
        own.opensTheApp()

        assertEquals(alex, borrowed.garage().userName)
        assertEquals(alex, own.garage().userName)
    }

    @Test
    fun aNameChangedAfterTheFirstAgreementReachesTheOtherPhone() = runTest {
        val here = phone()
        here.isNamed(sam)
        here.signIn()
        val there = phone()
        there.signIn()
        assertEquals(sam, there.garage().userName)

        there.isNamed(UserName.Known("Sammy"))
        aWhilePasses()
        here.opensTheApp()

        assertEquals(UserName.Known("Sammy"), here.garage().userName)
    }

    @Test
    fun aFullGarageDoesNotKeepTheNameBack() = runTest {
        val here = phone()
        here.change { it.add(gti, "GTI") }
        here.isNamed(sam)
        here.install.fullStore = StoreName.Garage
        here.signIn()
        assertEquals(SyncState.Full, here.sync.state.value)

        val there = phone()
        there.signIn()

        assertEquals(sam, there.garage().userName)
    }

    @Test
    fun noNameMovesBeforeTheFirstRoundIsInStep() = runTest {
        val here = phone()
        here.isNamed(sam)
        here.signIn()
        val there = phone()
        there.isNamed(alex)

        there.sync.held {
            there.signIn()
            assertEquals(alex, there.garage().userName)
        }
        aWhilePasses()

        assertEquals(sam, there.garage().userName)
    }
}
