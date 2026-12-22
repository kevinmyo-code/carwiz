package app.otto.backend

import app.otto.model.UserName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class AccountNameTest {
    private val server = FakeAccountServer()
    private val store = MemoryAccountStore()
    private val names = PhoneNames()
    private var givenName: String? = null

    private fun link() = AccountLink(
        server,
        { _, nonce -> ProviderToken.Issued("id-token-for-$nonce", givenName) },
        store,
        names,
        InstallToken(MemoryTokenStore("install-1"), registrations()) { "install-2" },
        log = {},
    )

    private fun linked(onPhone: UserName, agreed: String?, onAccount: String?): AccountLink {
        names.name = onPhone
        store.saved = Account(SignInProvider.Google, name = agreed, agreed).saved()
        server.profile = ProfileAnswer.Kept(onAccount)
        return link()
    }

    private suspend fun signedIn(onPhone: UserName, onAccount: String?): AccountLink {
        names.name = onPhone
        server.signIn = SignInAnswer.SignedIn(onAccount, newUser = false)
        server.profile = ProfileAnswer.Kept(onAccount)
        server.renamed.clear()
        return link().also { assertEquals(SignInEnd.SignedIn, it.signIn(SignInProvider.Google)) }
    }

    private fun assertNames(link: AccountLink, onPhone: UserName, shown: String?, agreed: String? = shown, sent: List<String> = emptyList()) {
        assertEquals(onPhone, names.name)
        assertEquals(AccountState.SignedIn(Account(SignInProvider.Google, shown, agreed)), link.state.value)
        assertEquals(link.state.value, link().state.value)
        assertEquals(sent, server.renamed)
    }

    @Test
    fun aNameTheUserGaveOttoLaterGoesToTheAccount() = runTest {
        for (onAccount in listOf("Kevin", "Kev from another phone", null)) {
            server.renamed.clear()
            val link = linked(UserName.Known("Kev"), agreed = "Kevin", onAccount)
            link.agreeOnName()
            assertNames(link, UserName.Known("Kev"), shown = "Kev", sent = listOf("Kev"))
        }
    }

    @Test
    fun aPhoneWhoseNameDidNotChangeTakesTheAccountsNewName() = runTest {
        val link = linked(UserName.Known("Kevin"), agreed = "Kevin", onAccount = "Kev")
        link.agreeOnName()
        assertNames(link, UserName.Known("Kev"), shown = "Kev")
    }

    @Test
    fun anAccountThatLostItsNameGetsThePhonesName() = runTest {
        val link = linked(UserName.Known("Kevin"), agreed = "Kevin", onAccount = null)
        link.agreeOnName()
        assertNames(link, UserName.Known("Kevin"), shown = "Kevin", sent = listOf("Kevin"))
    }

    @Test
    fun aPhoneThatWasNotAskedTakesTheAccountsName() = runTest {
        val link = linked(UserName.NotAsked, agreed = null, onAccount = "Kevin")
        link.agreeOnName()
        assertNames(link, UserName.Known("Kevin"), shown = "Kevin")
    }

    @Test
    fun aPhoneWhoseUserDeclinedStaysDeclinedAndShowsTheAccountsName() = runTest {
        for (onAccount in listOf("Kevin", null)) {
            val link = linked(UserName.Declined, agreed = "Old name", onAccount)
            link.agreeOnName()
            assertNames(link, UserName.Declined, shown = onAccount)
        }
    }

    @Test
    fun agreeingWithNothingChangedReadsTheProfileOnceAndSendsNothing() = runTest {
        for ((onPhone, name) in listOf(UserName.Known("Kevin") to "Kevin", UserName.NotAsked to null)) {
            server.profileReads = 0
            val link = linked(onPhone, agreed = name, onAccount = name)
            link.agreeOnName()
            assertEquals(1, server.profileReads)
            assertNames(link, onPhone, shown = name)
        }
    }

    @Test
    fun aNameTheAccountAlreadyHasIsNotSentAgain() = runTest {
        val link = linked(UserName.Known("Kev"), agreed = "Kevin", onAccount = "Kev")
        link.agreeOnName()
        assertNames(link, UserName.Known("Kev"), shown = "Kev")
    }

    @Test
    fun signingInKeepsTheAccountsNameAndMovesNone() = runTest {
        for (onPhone in listOf(UserName.Known("Alex"), UserName.NotAsked, UserName.Declined)) {
            for (onAccount in listOf("Kevin", null)) assertNames(signedIn(onPhone, onAccount), onPhone, shown = onAccount, agreed = null)
        }
    }

    @Test
    fun theFirstAgreementAfterASignInTakesTheAccountsNameOnABorrowedPhone() = runTest {
        val link = signedIn(UserName.Known("Alex"), onAccount = "Kevin")
        link.agreeOnName()
        assertNames(link, UserName.Known("Kevin"), shown = "Kevin")
    }

    @Test
    fun anAccountWithNoNameGetsThePhonesAtTheFirstAgreementThatReachesIt() = runTest {
        val link = signedIn(UserName.Known("Kevin"), onAccount = null)
        server.refusesRenames = true
        link.agreeOnName()
        assertNames(link, UserName.Known("Kevin"), shown = null)

        server.refusesRenames = false
        link.agreeOnName()
        assertNames(link, UserName.Known("Kevin"), shown = "Kevin", sent = listOf("Kevin"))
    }

    @Test
    fun aRefreshShowsTheAccountsNameAndMovesNone() = runTest {
        for (agreed in listOf("Kevin", null)) {
            for (onAccount in listOf("Kevin M", null)) {
                val link = linked(UserName.Known("Kev"), agreed, onAccount)
                link.refresh()
                assertNames(link, UserName.Known("Kev"), shown = onAccount, agreed = agreed)
            }
        }
    }

    @Test
    fun theNameGoogleOrAppleGaveGoesOnlyToAnAccountWithNoneFromAPhoneThatKnowsNone() = runTest {
        givenName = " Kev "
        assertNames(signedIn(UserName.NotAsked, onAccount = null), UserName.NotAsked, shown = "Kev", agreed = null, sent = listOf("Kev"))
        assertNames(signedIn(UserName.NotAsked, onAccount = "Kevin"), UserName.NotAsked, shown = "Kevin", agreed = null)
        assertNames(signedIn(UserName.Known("Alex"), onAccount = null), UserName.Known("Alex"), shown = null)
    }

    @Test
    fun aGivenNameThatDidNotReachTheAccountIsNotShownAsItsName() = runTest {
        givenName = "Kev"
        server.refusesRenames = true
        assertNames(signedIn(UserName.NotAsked, onAccount = null), UserName.NotAsked, shown = null)
    }

    @Test
    fun aNameGivenAfterDecliningGoesToTheAccount() = runTest {
        val link = signedIn(UserName.Declined, onAccount = "Kevin")
        link.agreeOnName()
        assertNames(link, UserName.Declined, shown = "Kevin")

        names.name = UserName.Known("Kev")
        link.agreeOnName()
        assertNames(link, UserName.Known("Kev"), shown = "Kev", sent = listOf("Kev"))
    }

    @Test
    fun anAccountSavedWithNoAgreedNameLoads() = runTest {
        store.saved = """{"provider":"google","name":"Kevin"}"""
        assertNames(link(), UserName.NotAsked, shown = "Kevin", agreed = null)
    }

    @Test
    fun aRenameThatFailedIsSentTheNextTime() = runTest {
        val link = linked(UserName.Known("Kev"), agreed = "Kevin", onAccount = "Kevin M")
        server.refusesRenames = true
        link.agreeOnName()
        assertNames(link, UserName.Known("Kev"), shown = "Kevin M", agreed = "Kevin")

        server.refusesRenames = false
        link.agreeOnName()
        assertNames(link, UserName.Known("Kev"), shown = "Kev", sent = listOf("Kev"))
    }

    @Test
    fun aNameThePhoneCouldNotReadOrSaveIsTakenTheNextTime() = runTest {
        val link = linked(UserName.Known("Kevin"), agreed = "Kevin", onAccount = "Kev")
        names.unreadable = true
        link.agreeOnName()
        names.unreadable = false
        names.full = true
        link.agreeOnName()
        assertNames(link, UserName.Known("Kevin"), shown = "Kev", agreed = "Kevin")

        names.full = false
        link.agreeOnName()
        assertNames(link, UserName.Known("Kev"), shown = "Kev")
    }
}
