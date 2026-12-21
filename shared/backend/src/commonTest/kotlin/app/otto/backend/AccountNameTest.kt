package app.otto.backend

import app.otto.model.UserName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class AccountNameTest {
    private val server = FakeAccountServer()
    private val store = MemoryAccountStore()
    private val names = PhoneNames()

    private fun link() = AccountLink(
        server,
        { _, nonce -> ProviderToken.Issued("id-token-for-$nonce") },
        store,
        names,
        InstallToken(MemoryTokenStore("install-1"), registrations()) { "install-2" },
        log = {},
    )

    private fun linked(onPhone: UserName, agreed: String?, onAccount: String?): AccountLink {
        names.name = onPhone
        store.saved = Account(SignInProvider.Google, agreed).saved()
        server.profile = ProfileAnswer.Kept(onAccount)
        return link()
    }

    private fun assertNames(link: AccountLink, onPhone: UserName, shown: String?, sent: List<String> = emptyList()) {
        assertEquals(onPhone, names.name)
        assertEquals(AccountState.SignedIn(Account(SignInProvider.Google, shown)), link.state.value)
        assertEquals(link.state.value, link().state.value)
        assertEquals(sent, server.renamed)
    }

    @Test
    fun aNameTheUserGaveOttoLaterGoesToTheAccount() = runTest {
        for (onAccount in listOf("Kevin", "Kev from another phone", null)) {
            server.renamed.clear()
            val link = linked(UserName.Known("Kev"), agreed = "Kevin", onAccount)
            link.refresh()
            assertNames(link, UserName.Known("Kev"), shown = "Kev", sent = listOf("Kev"))
        }
    }

    @Test
    fun aPhoneWhoseNameDidNotChangeTakesTheAccountsNewName() = runTest {
        val link = linked(UserName.Known("Kevin"), agreed = "Kevin", onAccount = "Kev")
        link.refresh()
        assertNames(link, UserName.Known("Kev"), shown = "Kev")
    }

    @Test
    fun anAccountThatLostItsNameGetsThePhonesName() = runTest {
        val link = linked(UserName.Known("Kevin"), agreed = "Kevin", onAccount = null)
        link.refresh()
        assertNames(link, UserName.Known("Kevin"), shown = "Kevin", sent = listOf("Kevin"))
    }

    @Test
    fun aPhoneThatWasNotAskedTakesTheAccountsName() = runTest {
        val link = linked(UserName.NotAsked, agreed = null, onAccount = "Kevin")
        link.refresh()
        assertNames(link, UserName.Known("Kevin"), shown = "Kevin")
    }

    @Test
    fun aPhoneWhoseUserDeclinedStaysDeclinedAndShowsTheAccountsName() = runTest {
        for (onAccount in listOf("Kevin", null)) {
            val link = linked(UserName.Declined, agreed = "Old name", onAccount)
            link.refresh()
            assertNames(link, UserName.Declined, shown = onAccount)
        }
    }

    @Test
    fun aRefreshWithNothingChangedReadsTheProfileOnceAndSendsNothing() = runTest {
        for ((onPhone, name) in listOf(UserName.Known("Kevin") to "Kevin", UserName.NotAsked to null)) {
            server.profileReads = 0
            val link = linked(onPhone, agreed = name, onAccount = name)
            link.refresh()
            assertEquals(1, server.profileReads)
            assertNames(link, onPhone, shown = name)
        }
    }

    @Test
    fun aNameTheAccountAlreadyHasIsNotSentAgain() = runTest {
        val link = linked(UserName.Known("Kev"), agreed = "Kevin", onAccount = "Kev")
        link.refresh()
        assertNames(link, UserName.Known("Kev"), shown = "Kev")
    }

    @Test
    fun aRenameThatFailedAtSignInIsSentByTheNextRefresh() = runTest {
        for (onAccount in listOf("Old name", null)) {
            server.renamed.clear()
            names.name = UserName.Known("Kevin")
            server.signIn = SignInAnswer.SignedIn(onAccount, newUser = false)
            server.profile = ProfileAnswer.Kept(onAccount)
            server.refusesRenames = true
            val link = link()
            assertEquals(SignInEnd.SignedIn, link.signIn(SignInProvider.Google))
            assertNames(link, UserName.Known("Kevin"), shown = onAccount)

            server.refusesRenames = false
            link.refresh()
            assertNames(link, UserName.Known("Kevin"), shown = "Kevin", sent = listOf("Kevin"))
        }
    }

    @Test
    fun aRenameThatFailedInARefreshIsSentByTheNextOne() = runTest {
        val link = linked(UserName.Known("Kev"), agreed = "Kevin", onAccount = "Kevin M")
        server.refusesRenames = true
        link.refresh()
        assertNames(link, UserName.Known("Kev"), shown = "Kevin M")

        server.refusesRenames = false
        link.refresh()
        assertNames(link, UserName.Known("Kev"), shown = "Kev", sent = listOf("Kev"))
    }

    @Test
    fun aNameThePhoneCouldNotReadOrSaveIsTakenByTheNextRefresh() = runTest {
        val link = linked(UserName.Known("Kevin"), agreed = "Kevin", onAccount = "Kev")
        names.unreadable = true
        link.refresh()
        names.unreadable = false
        names.full = true
        link.refresh()
        assertNames(link, UserName.Known("Kevin"), shown = "Kevin")

        names.full = false
        link.refresh()
        assertNames(link, UserName.Known("Kev"), shown = "Kev")
    }
}
