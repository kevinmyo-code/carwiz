package app.otto.backend

import app.otto.model.UserName
import app.otto.voice.NameBook
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class AccountSessionTest {
    private val server = FakeAccountServer()
    private val store = MemoryAccountStore()
    private val names = PhoneNames()
    private val tokens = MemoryTokenStore("install-1")
    private var issued: (String) -> ProviderToken = { ProviderToken.Issued("id-token-for-$it") }
    private val logged = mutableListOf<String>()

    private fun session() = AccountSession(
        server,
        { _, nonce -> issued(nonce) },
        store,
        names,
        InstallToken(tokens, registrations()) { "install-2" },
        logged::add,
    )

    @Test
    fun signingInPassesTheServerNonceToTheProviderAndItsTokenToTheServer() = runTest {
        server.nonce = NonceAnswer.Issued("n-42")
        assertEquals(SignInEnd.SignedIn, session().signIn(SignInProvider.Google))
        assertEquals(listOf(SignInProvider.Google to "id-token-for-n-42"), server.signedInWith)
    }

    @Test
    fun aSignedInAccountIsRememberedAcrossLaunches() = runTest {
        names.name = UserName.Known("Kevin")
        session().signIn(SignInProvider.Apple)
        assertEquals(AccountState.SignedIn(Account(SignInProvider.Apple, "Kevin")), session().state.value)
    }

    @Test
    fun thePhonesNameGoesToTheAccount() = runTest {
        names.name = UserName.Known("Kevin")
        server.signIn = SignInAnswer.SignedIn(name = "Old name", newUser = false)
        session().signIn(SignInProvider.Google)
        assertEquals(listOf("Kevin"), server.renamed)
    }

    @Test
    fun aNewPhoneTakesTheAccountsName() = runTest {
        server.signIn = SignInAnswer.SignedIn(name = "Kevin", newUser = false)
        session().signIn(SignInProvider.Google)
        assertEquals(UserName.Known("Kevin"), names.name)
        assertEquals(emptyList(), server.renamed)
    }

    @Test
    fun aPhoneWhoseUserDeclinedKeepsDecliningButShowsTheAccountsName() = runTest {
        names.name = UserName.Declined
        server.signIn = SignInAnswer.SignedIn(name = "Kevin", newUser = false)
        val session = session()
        session.signIn(SignInProvider.Google)
        assertEquals(UserName.Declined, names.name)
        assertEquals(AccountState.SignedIn(Account(SignInProvider.Google, "Kevin")), session.state.value)
    }

    @Test
    fun applesNameFromTheFirstSignInGoesToTheAccountAndThePhone() = runTest {
        issued = { ProviderToken.Issued("apple-token", givenName = " Kev ") }
        session().signIn(SignInProvider.Apple)
        assertEquals(listOf("Kev"), server.renamed)
        assertEquals(UserName.Known("Kev"), names.name)
    }

    @Test
    fun aCancelledSignInAsksNothingOfTheServer() = runTest {
        issued = { ProviderToken.Cancelled }
        val session = session()
        assertEquals(SignInEnd.Cancelled, session.signIn(SignInProvider.Google))
        assertEquals(emptyList(), server.signedInWith)
        assertEquals(AccountState.SignedOut, session.state.value)
    }

    @Test
    fun eachServerRefusalHasItsOwnEnd() = runTest {
        val ends = mapOf(
            SignInAnswer.Refused to SignInEnd.Failed,
            SignInAnswer.NotSetUp to SignInEnd.NotSetUp,
            SignInAnswer.ProviderDown to SignInEnd.Unreachable,
            SignInAnswer.TooManyTries to SignInEnd.TooManyTries,
        )
        ends.forEach { (answer, end) ->
            server.signIn = answer
            val session = session()
            assertEquals(end, session.signIn(SignInProvider.Google))
            assertEquals(AccountState.SignedOut, session.state.value)
        }
    }

    @Test
    fun aNonceLimitStopsBeforeTheProvider() = runTest {
        server.nonce = NonceAnswer.TooManyTries
        issued = { error("the provider was asked") }
        assertEquals(SignInEnd.TooManyTries, session().signIn(SignInProvider.Google))
    }

    @Test
    fun aLostConnectionIsUnreachable() = runTest {
        server.unreachable = true
        assertEquals(SignInEnd.Unreachable, session().signIn(SignInProvider.Google))
    }

    @Test
    fun signingOutForgetsTheAccountOnThePhone() = runTest {
        val session = signedIn()
        assertEquals(true, session.signOut())
        assertEquals(AccountState.SignedOut, session.state.value)
        assertNull(store.saved)
    }

    @Test
    fun aSignOutThatCannotReachTheServerStaysSignedIn() = runTest {
        val session = signedIn()
        server.unreachable = true
        assertEquals(false, session.signOut())
        assertEquals(AccountState.SignedIn(Account(SignInProvider.Google, null)), session.state.value)
    }

    @Test
    fun deletingTheAccountAlsoDropsTheDeletedInstallsToken() = runTest {
        val session = signedIn()
        assertEquals(true, session.deleteAccount())
        assertEquals(1, server.deleted)
        assertNull(tokens.token)
        assertEquals(AccountState.SignedOut, session.state.value)
    }

    @Test
    fun aDeletionThatCannotReachTheServerKeepsEverything() = runTest {
        val session = signedIn()
        server.unreachable = true
        assertEquals(false, session.deleteAccount())
        assertEquals("install-1", tokens.token)
        assertEquals(AccountState.SignedIn(Account(SignInProvider.Google, null)), session.state.value)
    }

    @Test
    fun aRefreshTakesANameChangedOnAnotherPhone() = runTest {
        val session = signedIn()
        server.profile = ProfileAnswer.Kept("Kevin M")
        session.refresh()
        assertEquals(AccountState.SignedIn(Account(SignInProvider.Google, "Kevin M")), session.state.value)
    }

    @Test
    fun aRefreshOfAnAccountDeletedElsewhereSignsOut() = runTest {
        val session = signedIn()
        server.profile = ProfileAnswer.SignedOut
        session.refresh()
        assertEquals(AccountState.SignedOut, session.state.value)
    }

    @Test
    fun anUnreadableSavedAccountLoadsSignedOutAndSaysSo() = runTest {
        store.saved = "{not json"
        assertEquals(AccountState.SignedOut, session().state.value)
        assertEquals(listOf("saved account was unreadable"), logged)
    }

    private suspend fun signedIn(): AccountSession = session().also { it.signIn(SignInProvider.Google) }

    private class PhoneNames(var name: UserName = UserName.NotAsked) : NameBook {
        override suspend fun name(): UserName = name

        override suspend fun save(name: UserName) {
            this.name = name
        }
    }
}
