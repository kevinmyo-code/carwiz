package app.otto.graph

import app.otto.backend.AccountState
import app.otto.sync.SyncState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PhoneOwnerTest {
    private val cloud = Cloud()

    private suspend fun TestScope.samsPhoneWithACar() = SyncedPhone(this, cloud).also { phone ->
        phone.change { it.add(gti, "GTI") }
        phone.signIn(SAM)
        assertEquals(SyncState.InStep, phone.sync.state.value)
    }

    private fun assertAsksFor(identity: String, phone: SyncedPhone) {
        assertEquals(SyncState.AnotherAccount, phone.sync.state.value)
        assertEquals(0, cloud.held(identity))
    }

    @Test
    fun anotherAccountGetsNothingOfThisPhoneUntilTheUserAddsIt() = runTest {
        val phone = samsPhoneWithACar()
        phone.signOut()
        phone.signIn(ALEX)
        assertAsksFor(ALEX, phone)

        phone.sync.addToThisAccount()
        aWhilePasses()

        assertEquals(SyncState.InStep, phone.sync.state.value)
        assertTrue(cloud.held(ALEX) > 0)
    }

    @Test
    fun afterTheAccountIsDeletedTheNextOneIsAskedForEvenWhenItIsTheSamePersons() = runTest {
        for (next in listOf(ALEX, SAM)) {
            val phone = samsPhoneWithACar()
            assertTrue(phone.account.deleteAccount())
            aWhilePasses()
            assertEquals(AccountState.SignedOut, phone.account.state.value)
            assertEquals(listOf(gti), phone.cars())

            phone.signIn(next)

            assertAsksFor(next, phone)
        }
    }

    @Test
    fun afterSomeoneElseDeletedTheirAccountHereTheNextOneIsAskedFor() = runTest {
        val phone = samsPhoneWithACar()
        phone.signOut()
        phone.signIn(ALEX)
        assertTrue(phone.account.deleteAccount())
        aWhilePasses()

        phone.signIn(KIM)

        assertAsksFor(KIM, phone)
    }

    @Test
    fun aYesForOneAccountIsNoYesForTheNext() = runTest {
        val phone = samsPhoneWithACar()
        phone.signOut()
        phone.signIn(ALEX)
        phone.sync.held {
            backgroundScope.launch { phone.sync.addToThisAccount() }
            runCurrent()
            phone.account.signOut()
        }
        aWhilePasses()

        phone.signIn(KIM)

        assertAsksFor(KIM, phone)
    }

    @Test
    fun aSwitchOfAccountWhileSyncIsHeldIsAskedFor() = runTest {
        val phone = samsPhoneWithACar()

        phone.sync.held {
            phone.account.signOut()
            phone.signInOnly(ALEX)
        }
        aWhilePasses()

        assertAsksFor(ALEX, phone)
    }

    @Test
    fun whatAnotherUserDeletesOnABorrowedPhoneStaysOnThatPhone() = runTest {
        val borrowed = samsPhoneWithACar()
        val own = SyncedPhone(this, cloud)
        own.signIn(SAM)
        borrowed.signOut()
        borrowed.signIn(ALEX)
        borrowed.change { it.delete(gti) }
        aWhilePasses()
        borrowed.signOut()

        borrowed.signIn(SAM)
        aWhilePasses()

        assertEquals(listOf(gti), own.cars())
        assertEquals(listOf(gti), borrowed.cars())
    }
}
