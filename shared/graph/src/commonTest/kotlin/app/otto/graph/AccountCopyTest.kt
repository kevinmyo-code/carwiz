package app.otto.graph

import app.otto.backend.AccountState
import app.otto.sync.SyncState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class AccountCopyTest {
    private val cloud = Cloud()

    private suspend fun TestScope.samsPhone() = SyncedPhone(this, cloud).also { phone ->
        phone.change { it.add(gti, "GTI") }
        phone.signIn(SAM)
        phone.registers()
        assertEquals(SyncState.InStep, phone.sync.state.value)
    }

    private fun deleted(accountKeepsCopy: Boolean) = DeletionEnd.Deleted(ServerPart.Deleted, accountKeepsCopy = accountKeepsCopy)

    @Test
    fun aSignedOutPhoneSaysThatTheAccountKeepsItsCopyUntilItsDataIsGone() = runTest {
        val phone = samsPhone()
        phone.signOut()

        assertEquals(deleted(accountKeepsCopy = true), phone.deletesItsData())

        assertTrue(cloud.held(SAM) > 0)
        assertEquals(deleted(accountKeepsCopy = false), phone.deletesItsData())
    }

    @Test
    fun aPhoneWithTheDataOfAnotherAccountSaysThatThatAccountKeepsItsCopy() = runTest {
        val phone = samsPhone()
        phone.signOut()
        phone.signIn(ALEX)
        phone.registers()
        assertEquals(SyncState.AnotherAccount, phone.sync.state.value)

        assertEquals(deleted(accountKeepsCopy = true), phone.deletesItsData())
    }

    @Test
    fun aPhoneThatNeverSyncedHearsOfNoAccount() = runTest {
        val phone = SyncedPhone(this, cloud)
        phone.change { it.add(gti, "GTI") }
        phone.registers()

        assertEquals(deleted(accountKeepsCopy = false), phone.deletesItsData())
    }

    @Test
    fun noAccountKeepsACopyAfterDeleteMyAccount() = runTest {
        val phone = samsPhone()
        assertTrue(phone.sync.deleteAccount())
        assertEquals(AccountState.SignedOut, phone.account.state.value)
        assertEquals(0, cloud.held(SAM))
        assertEquals(listOf(gti), phone.cars())
        phone.registers()

        assertEquals(deleted(accountKeepsCopy = false), phone.deletesItsData())
    }

    @Test
    fun deletingAnAccountLeavesTheDataOnThisPhoneWithTheAccountThatHoldsIt() = runTest {
        val phone = samsPhone()
        phone.signOut()
        phone.signIn(ALEX)
        assertTrue(phone.sync.deleteAccount())

        phone.signIn(SAM)

        assertEquals(SyncState.InStep, phone.sync.state.value)
        phone.registers()
        assertEquals(deleted(accountKeepsCopy = true), phone.deletesItsData())
    }
}
