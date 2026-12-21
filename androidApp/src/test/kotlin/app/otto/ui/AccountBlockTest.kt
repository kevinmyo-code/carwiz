package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import app.otto.theme.OttoTheme
import app.otto.voice.PastCalls
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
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

    private fun show(saved: Account? = null) {
        store.saved = saved?.saved()
        val viewModel = AccountViewModel(accountLink(server, identity, store))
        compose.setContent {
            val view by viewModel.view.collectAsStateWithLifecycle()
            OttoTheme {
                SettingsScreen(
                    appearance = Appearance.FollowSystem,
                    onChoose = {},
                    helpImprove = true,
                    onHelpImprove = {},
                    recallAlerts = true,
                    onRecallAlerts = {},
                    remembers = true,
                    onRemembers = {},
                    onOpenMemory = {},
                    pastCalls = PastCalls.Kept(emptyList()),
                    onPastCalls = {},
                    account = view,
                    accountActions = AccountActions(viewModel::signIn, viewModel::signOut, DeleteDataActions(viewModel::askDelete, viewModel::delete, viewModel::closeDelete)),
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
    fun signedOutSaysWhyAndSigningInShowsTheNameWithGoogle() {
        identity.answer = CompletableDeferred()
        show()
        compose.onNodeWithText("Sign in so Otto knows you on your next phone. Your cars and calls stay on this phone for now.").assertExists()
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
        compose.onNodeWithText("Deletes your account and your name from Otto's server, and signs out every phone that uses it. What this phone keeps stays.").assertExists()
    }

    @Test
    fun deletingTheAccountAsksFirstThenSaysItIsDeletedAndSignsOut() {
        show(Account(SignInProvider.Google, "Kevin"))
        compose.onNodeWithText("Delete my account").performClick()
        compose.onNodeWithText("Delete your account?").assertExists()
        compose.onNodeWithText(
            "Otto deletes your account, your name, and what its server keeps about every phone signed in to it, including uploaded call transcripts. " +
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
}
