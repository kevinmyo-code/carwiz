package app.otto.ui

import app.otto.backend.Account
import app.otto.backend.AccountState
import app.otto.backend.NonceAnswer
import app.otto.backend.ProviderToken
import app.otto.backend.SignInAnswer
import app.otto.backend.SignInProvider
import app.otto.sync.SyncState
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {
    private val main = StandardTestDispatcher()
    private val server = FakeAccountServer()
    private val identity = HeldIdentity()
    private val store = MemoryAccountStore()
    private val sync = MutableStateFlow(SyncState.Off)
    private var marksDropped = 0
    private var added = 0
    private val kevin = AccountState.SignedIn(Account(SignInProvider.Google, "Kevin"))

    @BeforeTest
    fun useTestMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private fun viewModel() = accountLink(server, identity, store).let { link ->
        accountViewModel(link, sync, deleteAccount = { link.deleteAccount().also { if (it) marksDropped++ } }, addToAccount = { added++ })
    }

    private fun signedIn(): AccountViewModel {
        store.saved = kevin.account.saved()
        return viewModel()
    }

    @Test
    fun aSignInShowsSigningInUntilGoogleAnswersThenTheSignedInAccount() = runTest(main) {
        identity.answer = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.signIn()
        runCurrent()
        assertEquals(AccountView(AccountState.SignedOut, AccountWork.SigningIn), viewModel.view.value)
        identity.answer.complete(ProviderToken.Issued("google-id-token"))
        runCurrent()
        assertEquals(AccountView(kevin), viewModel.view.value)
        assertEquals(listOf("nonce-1"), identity.nonces)
        assertEquals(listOf("google-id-token"), server.signedInWith)
        assertEquals(null, viewModel.notice.value)
    }

    @Test
    fun aSecondTapWhileSigningInStartsNoSecondSignIn() = runTest(main) {
        identity.answer = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.signIn()
        runCurrent()
        viewModel.signIn()
        runCurrent()
        assertEquals(1, identity.nonces.size)
    }

    @Test
    fun aCancelledSignInStaysSignedOutAndShowsNothing() = runTest(main) {
        identity.answer = CompletableDeferred(ProviderToken.Cancelled)
        val viewModel = viewModel()
        viewModel.signIn()
        runCurrent()
        assertEquals(AccountView(AccountState.SignedOut), viewModel.view.value)
        assertEquals(null, viewModel.notice.value)
    }

    @Test
    fun eachFailedSignInStaysSignedOutAndShowsItsToast() = runTest(main) {
        val failures: List<Pair<AccountToast, (FakeAccountServer, HeldIdentity) -> Unit>> = listOf(
            AccountToast.SignInNotSetUp to { _, google -> google.answer = CompletableDeferred(ProviderToken.NotSetUp) },
            AccountToast.SignInNotSetUp to { otto, _ -> otto.signInAnswer = SignInAnswer.NotSetUp },
            AccountToast.SignInTooMany to { otto, _ -> otto.nonceAnswer = NonceAnswer.TooManyTries },
            AccountToast.SignInTooMany to { otto, _ -> otto.signInAnswer = SignInAnswer.TooManyTries },
            AccountToast.SignInUnreachable to { otto, _ -> otto.reached = false },
            AccountToast.SignInUnreachable to { otto, _ -> otto.signInAnswer = SignInAnswer.ProviderDown },
            AccountToast.SignInFailed to { otto, _ -> otto.signInAnswer = SignInAnswer.Refused },
            AccountToast.SignInFailed to { _, google -> google.answer = CompletableDeferred(ProviderToken.Failed) },
        )
        for ((toast, failure) in failures) {
            val otto = FakeAccountServer()
            val google = HeldIdentity()
            failure(otto, google)
            val viewModel = accountViewModel(accountLink(otto, google))
            viewModel.signIn()
            runCurrent()
            assertEquals(AccountView(AccountState.SignedOut), viewModel.view.value)
            assertEquals(toast, viewModel.notice.value?.toast)
        }
    }

    @Test
    fun theSyncStateReachesTheView() = runTest(main) {
        val viewModel = signedIn()
        sync.value = SyncState.Full
        runCurrent()
        assertEquals(AccountView(kevin, sync = SyncState.Full), viewModel.view.value)
    }

    @Test
    fun addThemToThisAccountActsAtOnceAndAsksNothing() = runTest(main) {
        val viewModel = signedIn()
        viewModel.addToThisAccount()
        runCurrent()
        assertEquals(1, added)
        assertEquals(AccountView(kevin), viewModel.view.value)
        assertEquals(null, viewModel.notice.value)
    }

    @Test
    fun signingOutShowsSignedOutAndTheSignedOutBlock() = runTest(main) {
        val viewModel = signedIn()
        viewModel.signOut()
        runCurrent()
        assertEquals(AccountView(AccountState.SignedOut), viewModel.view.value)
        assertEquals(AccountToast.SignedOut, viewModel.notice.value?.toast)
        assertEquals(null, store.saved)
    }

    @Test
    fun aSignOutThatCannotReachTheServerStaysSignedInAndSaysSo() = runTest(main) {
        server.reached = false
        val viewModel = signedIn()
        viewModel.signOut()
        runCurrent()
        assertEquals(AccountView(kevin), viewModel.view.value)
        assertEquals(AccountToast.SignOutFailed, viewModel.notice.value?.toast)
    }

    @Test
    fun aGoneToastClearsOnlyItself() = runTest(main) {
        server.reached = false
        val viewModel = signedIn()
        viewModel.signOut()
        runCurrent()
        val first = checkNotNull(viewModel.notice.value)
        viewModel.signOut()
        runCurrent()
        viewModel.noticeGone(first)
        assertEquals(AccountToast.SignOutFailed, viewModel.notice.value?.toast)
        viewModel.noticeGone(checkNotNull(viewModel.notice.value))
        assertEquals(null, viewModel.notice.value)
    }

    @Test
    fun deletingTheAccountAsksFirstThenEndsDeletedAndSignedOut() = runTest(main) {
        server.deleteHold = CompletableDeferred()
        val viewModel = signedIn()
        viewModel.delete()
        runCurrent()
        assertEquals(DeleteAccount.Closed, viewModel.view.value.delete)
        viewModel.askDelete()
        runCurrent()
        assertEquals(DeleteAccount.Asking(), viewModel.view.value.delete)
        viewModel.delete()
        runCurrent()
        assertEquals(DeleteAccount.Deleting, viewModel.view.value.delete)
        viewModel.closeDelete()
        runCurrent()
        assertEquals(DeleteAccount.Deleting, viewModel.view.value.delete)
        checkNotNull(server.deleteHold).complete(Unit)
        runCurrent()
        assertEquals(1, marksDropped)
        assertEquals(AccountView(AccountState.SignedOut, delete = DeleteAccount.Deleted), viewModel.view.value)
        viewModel.closeDelete()
        runCurrent()
        assertEquals(AccountView(AccountState.SignedOut), viewModel.view.value)
    }

    @Test
    fun aDeleteThatCannotReachTheServerAsksAgainAndStaysSignedIn() = runTest(main) {
        server.reached = false
        val viewModel = signedIn()
        viewModel.askDelete()
        viewModel.delete()
        runCurrent()
        assertEquals(AccountView(kevin, delete = DeleteAccount.Asking(failed = true)), viewModel.view.value)
        assertEquals(0, marksDropped)
        server.reached = true
        viewModel.delete()
        runCurrent()
        assertEquals(AccountView(AccountState.SignedOut, delete = DeleteAccount.Deleted), viewModel.view.value)
    }
}
