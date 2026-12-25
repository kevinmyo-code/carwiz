package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.backend.Account
import app.otto.backend.ProviderToken
import app.otto.backend.SignInProvider
import app.otto.settings.Appearance
import app.otto.sync.SyncState
import app.otto.theme.OttoTheme
import app.otto.voice.OttoVoice
import app.otto.voice.PastCalls
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AccountBlockTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val server = FakeAccountServer()
    private val identity = HeldIdentity()
    private val store = MemoryAccountStore()
    private val sync = MutableStateFlow(SyncState.Off)
    private var added = 0

    private fun show(saved: Account? = null, canSignIn: Boolean = true) {
        store.saved = saved?.saved()
        val viewModel = accountViewModel(accountLink(server, identity, store), sync, addToAccount = { added++ }, canSignIn = canSignIn)
        compose.setContent {
            val view by viewModel.view.collectAsStateWithLifecycle()
            OttoTheme {
                SettingsScreen(
                    appearance = Appearance.FollowSystem,
                    onChoose = {},
                    voice = OttoVoice.Standard,
                    voices = emptyList(),
                    onChooseVoice = {},
                    helpImprove = true,
                    onHelpImprove = {},
                    recallAlerts = true,
                    onRecallAlerts = {},
                    carAlerts = true,
                    onCarAlerts = {},
                    remembers = true,
                    onRemembers = {},
                    onOpenMemory = {},
                    pastCalls = PastCalls.Kept(emptyList()),
                    onPastCalls = {},
                    account = view,
                    accountActions = AccountActions(viewModel::signIn, viewModel::signOut, viewModel::addToThisAccount, DeleteDataActions(viewModel::askDelete, viewModel::delete, viewModel::closeDelete)),
                    deleteData = DeleteData.Closed,
                    deleteDataActions = DeleteDataActions(onAsk = {}, onDelete = {}, onClose = {}),
                    deleteUploads = DeleteUploads.Closed,
                    deleteUploadsActions = DeleteDataActions(onAsk = {}, onDelete = {}, onClose = {}),
                    onReportIssue = {},
                    onNotices = {},
                    onBack = {},
                    modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
                )
            }
        }
    }

    @Test
    fun theAccountBlockComesFirstInSettings() {
        show()
        val account = compose.onNodeWithText("Account").getUnclippedBoundsInRoot().top
        val pastCalls = compose.onNodeWithText("Past calls").getUnclippedBoundsInRoot().top
        assertTrue(account < pastCalls)
    }

    @Test
    fun aBuildThatCannotSignInShowsNoAccountBlock() {
        show(canSignIn = false)
        compose.onNodeWithText("Continue with Google").assertDoesNotExist()
        compose.onNodeWithText("Past calls").assertExists()
    }

    @Test
    fun signedOutSaysWhyAndSigningInShowsTheNameWithGoogle() {
        identity.answer = CompletableDeferred()
        show()
        compose.onNodeWithText("Sign in to sync your cars, logbook, and Otto's notes across your phones. Past calls stay on this phone.").assertExists()
        compose.onNodeWithText("Continue with Google").performClick()
        compose.onNode(hasText("Signing in") and hasClickAction()).assertIsNotEnabled()
        identity.answer.complete(ProviderToken.Issued("google-id-token"))
        compose.waitForIdle()
        compose.onNodeWithText("Kevin").assertExists()
        compose.onNodeWithText("With Google").assertExists()
        compose.onNodeWithText("Sign out").assertIsEnabled()
        compose.onNodeWithText("Continue with Google").assertDoesNotExist()
    }

    @Test
    fun anAccountWithNoNameSaysSignedIn() {
        show(Account(SignInProvider.Google, name = null))
        compose.onNodeWithText("Signed in").assertExists()
        compose.onNodeWithText("Deletes your account, your name and your synced cars and notes from Otto's server, and signs out every phone that uses it. What this phone keeps stays.").assertExists()
    }

    @Test
    fun deletingTheAccountAsksFirstThenSaysItIsDeletedAndSignsOut() {
        show(Account(SignInProvider.Google, "Kevin"))
        compose.onNodeWithText("Delete my account").performClick()
        compose.onNodeWithText("Delete your account?").assertExists()
        compose.onNodeWithText(
            "Otto deletes your account, your name, your synced cars and notes, and what its server keeps about every phone signed in to it, including uploaded call transcripts. " +
                "Cars, calls, and notes on this phone stay.",
        ).assertExists()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Your account is deleted").assertExists()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("Your account is deleted").assertDoesNotExist()
        compose.onNodeWithText("Continue with Google").assertExists()
    }

    @Test
    fun aDeleteThatCannotReachTheServerSaysNothingWasDeletedAndOffersATryAgain() {
        server.reached = false
        show(Account(SignInProvider.Google, "Kevin"))
        compose.onNodeWithText("Delete my account").performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Nothing was deleted. Otto couldn't reach its server.").assertExists()
        server.reached = true
        compose.onNodeWithText("Try again").performClick()
        compose.onNodeWithText("Your account is deleted").assertExists()
    }

    private fun shows(state: SyncState) {
        sync.value = state
        compose.waitForIdle()
        lines.forEach { (of, line) ->
            if (of == state) {
                compose.onNodeWithText(line).assertExists().assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            } else {
                compose.onNodeWithText(line).assertDoesNotExist()
            }
        }
    }

    @Test
    fun eachSyncStateShowsOnlyItsLineAndOnlyAnotherAccountOffersToAddTheCars() {
        show(Account(SignInProvider.Google, "Kevin"))
        SyncState.entries.forEach { state ->
            shows(state)
            if (state == SyncState.AnotherAccount) compose.onNodeWithText(ADD).assertExists() else compose.onNodeWithText(ADD).assertDoesNotExist()
        }
    }

    @Test
    fun addThemToThisAccountCallsItsActionWithNoSheet() {
        sync.value = SyncState.AnotherAccount
        show(Account(SignInProvider.Google, "Kevin"))
        compose.onNodeWithText(ADD).performClick()
        compose.waitForIdle()
        assertEquals(1, added)
        compose.onNodeWithText("Cancel").assertDoesNotExist()
    }

    @Test
    fun signedOutShowsNoSyncLineWhateverSyncSays() {
        show()
        SyncState.entries.forEach { state ->
            sync.value = state
            compose.waitForIdle()
            lines.values.forEach { compose.onNodeWithText(it).assertDoesNotExist() }
            compose.onNodeWithText(ADD).assertDoesNotExist()
        }
    }

    private companion object {
        const val ADD = "Add to this account"
        val lines = mapOf(
            SyncState.Working to "Syncing",
            SyncState.InStep to "Synced across your phones.",
            SyncState.Waiting to "Couldn't sync. Otto tries again automatically.",
            SyncState.AnotherAccount to "The cars and notes on this phone came from another account, so Otto doesn't sync them.",
            SyncState.Full to "Your account is full, so new cars and notes stay on this phone.",
            SyncState.NotSetUp to "Sync isn't set up yet. Your cars and notes stay on this phone.",
        )
    }
}
