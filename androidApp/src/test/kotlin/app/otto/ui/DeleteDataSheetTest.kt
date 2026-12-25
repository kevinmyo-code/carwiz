package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.backend.AccountState
import app.otto.backend.BackendRefused
import app.otto.backend.InstallToken
import app.otto.backend.MemoryTokenStore
import app.otto.graph.DataDeletion
import app.otto.graph.UnsentUploads
import app.otto.obd.DebugLog
import app.otto.settings.Appearance
import app.otto.theme.OttoTheme
import app.otto.voice.OttoVoice
import app.otto.voice.PastCalls
import java.security.ProviderException
import java.util.concurrent.CountDownLatch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private object NothingUnsent : UnsentUploads {
    override suspend fun <T> held(work: suspend () -> T): T = work()

    override suspend fun withhold() = Unit
}

@RunWith(RobolectricTestRunner::class)
class DeleteDataSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val store = MemoryTokenStore("old-token")
    private var serverAnswers = true
    private var serverHolds: CountDownLatch? = null
    private var io: CoroutineDispatcher = Dispatchers.Unconfined
    private var phoneDeletions = 0
    private var phoneClears = true
    private var callRunning = false
    private val synced = MutableStateFlow<Boolean?>(false)

    private fun deletion() = DataDeletion(
        InstallToken(store, CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)) { "fresh-token" },
        server = {
            serverHolds?.await()
            if (!serverAnswers) throw BackendRefused("install deletion answered 503")
        },
        phone = {
            phoneDeletions++
            synced.value = false
            phoneClears
        },
        NothingUnsent,
        callRunning = { callRunning },
        onAnAccount = synced,
        log = DebugLog.Off,
        io = io,
    )

    private fun show() {
        val viewModel = DeleteDataViewModel(deletion())
        compose.setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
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
                    account = AccountView(AccountState.SignedOut),
                    accountActions = noAccountActions,
                    deleteData = state,
                    deleteDataActions = DeleteDataActions(viewModel::ask, viewModel::delete, viewModel::close),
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

    private fun askAndDelete() {
        compose.onNodeWithText("Delete my data").performScrollTo().performClick()
        compose.onNodeWithText("Delete my data?").assertExists()
        compose.onNodeWithText("Delete").performClick()
    }

    @Test
    fun deleteMyDataAsksFirstAndSaysWhatGoes() {
        show()
        compose.onNodeWithText("Delete my data").performScrollTo().performClick()
        compose.onNodeWithText(
            "Otto deletes your cars, scans, adapters, past calls, notes from your calls and debug log from this phone. " +
                "It also deletes this phone's install, voice turn records, uploaded call transcripts, diagnostic logs, diagnoses and fix results from Otto's server. " +
                "A car transfer link that nobody has opened stops working. " +
                "Your appearance, Help improve Otto and Call memory settings stay.",
        ).assertExists()
        assertEquals(0, phoneDeletions)
    }

    @Test
    fun cancellingDeletesNothing() {
        show()
        compose.onNodeWithText("Delete my data").performScrollTo().performClick()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Delete my data?").assertDoesNotExist()
        assertEquals(0, phoneDeletions)
        assertEquals("old-token", store.token)
    }

    @Test
    fun aDeleteThatWorksSaysTheDataIsDeleted() {
        show()
        askAndDelete()
        compose.onNodeWithText("Your data is deleted").assertExists()
        compose.onNodeWithText("Otto deleted your data from its server and from this phone.").assertExists()
        assertEquals(1, phoneDeletions)
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("Your data is deleted").assertDoesNotExist()
    }

    @Test
    fun aPhoneWhoseCarsAreOnAnAccountIsToldBeforeAndAfterThatTheAccountKeepsItsCopy() {
        synced.value = true
        show()
        compose.onNodeWithText("Delete my data").performScrollTo().performClick()
        compose.onNodeWithText(ACCOUNT_STAYS).assertExists()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText(DELETED_ACCOUNT_STAYS).assertExists()
        compose.onNodeWithText("Otto deleted your data from its server and from this phone.").assertDoesNotExist()
    }

    @Test
    fun aPhoneWhoseCarsAreOnNoAccountHearsNothingOfOne() {
        show()
        compose.onNodeWithText("Delete my data").performScrollTo().performClick()
        compose.onNodeWithText(ACCOUNT_STAYS).assertDoesNotExist()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Your data is deleted").assertExists()
        compose.onNodeWithText(DELETED_ACCOUNT_STAYS).assertDoesNotExist()
    }

    @Test
    fun aSheetOpenedBeforeTheGarageHasLoadedWaitsForTheRightWords() {
        synced.value = null
        show()
        compose.onNodeWithText("Delete my data").performScrollTo().performClick()
        compose.onNodeWithText("Delete my data?").assertDoesNotExist()
        synced.value = true
        compose.onNodeWithText("Delete my data?").assertExists()
        compose.onNodeWithText(ACCOUNT_STAYS).assertExists()
    }

    @Test
    fun aTryAgainAfterThePhoneSignedOutStillSaysTheAccountKeepsItsCopy() {
        synced.value = true
        phoneClears = false
        show()
        askAndDelete()
        compose.onNodeWithText(ACCOUNT_STAYS).assertExists()
        phoneClears = true
        compose.onNodeWithText("Try again").performClick()
        compose.onNodeWithText(DELETED_ACCOUNT_STAYS).assertExists()
    }

    @Test
    fun anOldTokenThatStayedIsNamedBesideTheAccountsCopy() {
        synced.value = true
        store.clearFails = IllegalStateException("the install token could not be saved")
        show()
        askAndDelete()
        compose.onNodeWithText(DELETED_ACCOUNT_STAYS).assertExists()
        compose.onNodeWithText("Otto could not clear the code this phone uses to reach its server. The server no longer accepts that code.").assertExists()
    }

    @Test
    fun aServerThatCannotBeReachedSaysNothingWasDeletedAndOffersATryAgain() {
        serverAnswers = false
        show()
        askAndDelete()
        compose.onNodeWithText("Nothing was deleted. Otto could not reach its server. Check your connection and try again.").assertExists()
        compose.onNodeWithText("Your data is deleted").assertDoesNotExist()
        assertEquals(0, phoneDeletions)
        serverAnswers = true
        compose.onNodeWithText("Try again").performClick()
        compose.onNodeWithText("Your data is deleted").assertExists()
    }

    @Test
    fun aPhoneThatNeverUsedTheServerIsNotToldItsServerDataWasDeleted() {
        store.token = null
        show()
        askAndDelete()
        compose.onNodeWithText("Otto deleted your data from this phone.").assertExists()
        compose.onNodeWithText("Otto deleted your data from its server and from this phone.").assertDoesNotExist()
        assertEquals(1, phoneDeletions)
    }

    @Test
    fun aTokenThatCannotBeClearedIsNamedUnderTheDeletedData() {
        store.clearFails = IllegalStateException("the install token could not be saved")
        show()
        askAndDelete()
        compose.onNodeWithText("Your data is deleted").assertExists()
        compose.onNodeWithText("Otto could not clear the code this phone uses to reach its server. The server no longer accepts that code.").assertExists()
    }

    @Test
    fun aPhoneWithNoTokenThatCouldNotClearSaysOnlyThePhoneFailed() {
        store.token = null
        phoneClears = false
        show()
        askAndDelete()
        compose.onNodeWithText("Otto could not delete all of your data from this phone. Try again.").assertExists()
        compose.onNodeWithText("Otto deleted your data from its server, but could not delete all of it from this phone. Try again.").assertDoesNotExist()
    }

    @Test
    fun aPhoneWithNoTokenIsNotToldAnOldTokenStayed() {
        store.token = null
        store.clearFails = IllegalStateException("the install token could not be saved")
        show()
        askAndDelete()
        compose.onNodeWithText("Otto deleted your data from this phone.").assertExists()
        compose.onNodeWithText("Otto could not clear the code this phone uses to reach its server. The server no longer accepts that code.").assertDoesNotExist()
    }

    @Test
    fun aTokenThatCannotBeReadSaysNothingWasDeleted() {
        store.readFails = ProviderException("keystore is locked")
        show()
        askAndDelete()
        compose.onNodeWithText("Nothing was deleted. Otto could not read the code this phone uses to reach its server. Try again.").assertExists()
        assertEquals(0, phoneDeletions)
    }

    @Test
    fun aRunningCallSaysToHangUpFirst() {
        callRunning = true
        show()
        askAndDelete()
        compose.onNodeWithText("Nothing was deleted. Hang up the call first, then try again.").assertExists()
        assertEquals(0, phoneDeletions)
    }

    @Test
    fun whileDeletingTheSheetCannotBeCancelled() {
        val hold = CountDownLatch(1)
        serverHolds = hold
        io = Dispatchers.IO
        show()
        compose.onNodeWithText("Delete my data").performScrollTo().performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Deleting").assertIsNotEnabled()
        compose.onNodeWithText("Cancel").assertIsNotEnabled()
        hold.countDown()
    }

    private companion object {
        const val ACCOUNT_STAYS = "Your account keeps its copy of your cars and notes. Delete my account deletes that copy."
        const val DELETED_ACCOUNT_STAYS =
            "Otto deleted your data from this phone, and what its server kept about this phone. Your account keeps its copy of your cars and notes."
    }
}
