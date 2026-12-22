package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.model.CarId
import app.otto.theme.OttoTheme
import app.otto.voice.CallNote
import app.otto.voice.DistillState
import app.otto.voice.IssueState
import app.otto.voice.MemoryId
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryShelf
import app.otto.voice.MemoryStore
import app.otto.voice.PreferredShop
import app.otto.voice.ProfileChoice
import app.otto.voice.ProfileSlot
import app.otto.voice.ProfileTrait
import app.otto.voice.Remembered
import app.otto.voice.RepairBudget
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MemoryScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val call = Instant.parse("2026-12-12T09:00:00Z")
    private val gti = CarId("gti")
    private val gone = CarId("gone")
    private val forgotten = mutableListOf<MemoryItem>()
    private var forgotAll = 0

    private val store = MemoryStore(
        memories = listOf(
            Remembered.AboutUser(MemoryId("u1"), "Drives the highway to work", call, setOf(call)),
            Remembered.AboutCar(MemoryId("c1"), "Runs winter tyres", call, setOf(call), gti),
            Remembered.OpenIssue(MemoryId("i1"), "Shakes above 60 mph", call, setOf(call), gti, IssueState.Open),
            Remembered.OpenIssue(MemoryId("i2"), "Squeaky brakes", call, setOf(call), gone, IssueState.Resolved(call)),
        ),
        notes = listOf(CallNote(call, gti, "Asked about a shake at speed")),
        ledger = mapOf(call to DistillState.Done, call + 1.days to DistillState.Pending(0), call + 2.days to DistillState.GaveUp("timeout")),
    )

    private fun reach(matcher: SemanticsMatcher) = compose.onNode(hasScrollToNodeAction()).performScrollToNode(matcher)

    private fun show(shelf: MemoryShelf, remembers: Boolean = true, failed: Boolean = false, synced: Boolean = false) = compose.setContent {
        OttoTheme {
            MemoryScreen(
                shelf = shelf,
                remembers = remembers,
                synced = synced,
                carNames = mapOf(gti to "Daily driver"),
                failed = failed,
                onForget = { forgotten += it },
                onForgetEverything = { forgotAll++ },
                onBack = {},
                modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
            )
        }
    }

    @Test
    fun itListsFactsIssuesAndNotesUnderYouAndEachCar() {
        show(MemoryShelf.Kept(store))
        compose.onNodeWithText("About you").assertExists()
        compose.onNodeWithText("Drives the highway to work").assertExists()
        compose.onNodeWithText("Daily driver").assertExists()
        compose.onNodeWithText("Runs winter tyres").assertExists()
        compose.onNodeWithText("Shakes above 60 mph").assertExists()
        compose.onNodeWithText("Open issue").assertExists()
        reach(hasText("A car no longer in your garage"))
        compose.onNodeWithText("A car no longer in your garage").assertExists()
        reach(hasText("Closed"))
        compose.onNodeWithText("Closed").assertExists()
        reach(hasText("Asked about a shake at speed"))
        compose.onNodeWithText("Asked about a shake at speed").assertExists()
    }

    @Test
    fun itSaysWhichCallsItCouldNotTakeNotesFrom() {
        show(MemoryShelf.Kept(store))
        reach(hasText("Notes not taken"))
        compose.onNodeWithText("Notes not taken").assertExists()
        reach(hasText("are not ready yet", substring = true))
        compose.onNodeWithText("are not ready yet", substring = true).assertExists()
        reach(hasText("Otto could not take notes from your call on", substring = true))
        compose.onNodeWithText("Otto could not take notes from your call on", substring = true).assertExists()
    }

    @Test
    fun forgettingAFactOrANoteForgetsOnlyThatItem() {
        show(MemoryShelf.Kept(store))
        compose.onNodeWithContentDescription("Forget Runs winter tyres").performClick()
        reach(hasContentDescription("Forget Asked about a shake at speed"))
        compose.onNodeWithContentDescription("Forget Asked about a shake at speed").performClick()
        assertEquals(listOf(MemoryItem.Learned(MemoryId("c1")), MemoryItem.Note(call)), forgotten)
    }

    @Test
    fun forgetEverythingAsksFirst() {
        show(MemoryShelf.Kept(store))
        reach(hasText("Forget everything"))
        compose.onNodeWithText("Forget everything").performClick()
        assertEquals(0, forgotAll)
        compose.onNodeWithText("Forget everything?").assertExists()
        compose.onNodeWithText("Forget").performClick()
        assertEquals(1, forgotAll)
    }

    @Test
    fun forgettingEverythingWhileSignedInSaysThatItGoesOnAllPhones() {
        show(MemoryShelf.Unreadable, synced = true)
        compose.onNodeWithText("Forget everything").performClick()
        compose.onNodeWithText("You're signed in, so this happens on all your phones.").assertExists()
    }

    @Test
    fun forgettingEverythingWhileSignedOutSaysNothingOfOtherPhones() {
        show(MemoryShelf.Unreadable, synced = false)
        compose.onNodeWithText("Forget everything").performClick()
        compose.onNodeWithText("Forget everything?").assertExists()
        compose.onNodeWithText("You're signed in, so this happens on all your phones.").assertDoesNotExist()
    }

    @Test
    fun cancellingForgetEverythingForgetsNothing() {
        show(MemoryShelf.Kept(store))
        reach(hasText("Forget everything"))
        compose.onNodeWithText("Forget everything").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(0, forgotAll)
        compose.onNodeWithText("Forget everything?").assertDoesNotExist()
    }

    @Test
    fun withTheSwitchOffItStillListsAndForgetsWhatIsKept() {
        show(MemoryShelf.Kept(store), remembers = false)
        compose.onNodeWithText("Remember between calls is off.").assertExists()
        compose.onNodeWithContentDescription("Forget Drives the highway to work").performClick()
        assertEquals(listOf<MemoryItem>(MemoryItem.Learned(MemoryId("u1"))), forgotten)
    }

    @Test
    fun anEmptyStoreSaysNothingYetAndOffersNoForgetEverything() {
        show(MemoryShelf.Kept(MemoryStore.Empty))
        compose.onNodeWithText("Nothing yet.").assertExists()
        compose.onNodeWithText("Forget everything").assertDoesNotExist()
    }

    @Test
    fun anUnreadableStoreSaysSoNeverNothingYetAndCanStillBeForgotten() {
        show(MemoryShelf.Unreadable)
        compose.onNodeWithText("Otto could not read the notes from your calls.").assertExists()
        compose.onNodeWithText("Nothing yet.").assertDoesNotExist()
        compose.onNodeWithText("Forget everything").performClick()
        compose.onNodeWithText("Forget").performClick()
        assertEquals(1, forgotAll)
    }

    @Test
    fun theProfileComesFirstWithEachFieldNamedAndEachCanBeForgotten() {
        val profile = mapOf(ProfileSlot.Tools to ProfileTrait(ProfileChoice.HandTools, call), ProfileSlot.HandsOn to ProfileTrait(ProfileChoice.DoesRepairs, call))
        show(MemoryShelf.Kept(store.copy(profile = profile)))
        compose.onNodeWithText("Hands-on").assertExists()
        compose.onNodeWithText("Does their own repairs").assertExists()
        compose.onNodeWithText("Tools").assertExists()
        val profileTop = compose.onNodeWithText("Your profile").getBoundsInRoot().top
        assertTrue(profileTop < compose.onNodeWithText("About you").getBoundsInRoot().top)
        compose.onNodeWithContentDescription("Forget Has basic hand tools").performClick()
        assertEquals(listOf<MemoryItem>(MemoryItem.Profile(ProfileSlot.Tools)), forgotten)
    }

    @Test
    fun theBudgetAndTheShopAreProfileRowsThatCanEachBeForgotten() {
        val profile = mapOf(
            ProfileSlot.RepairBudget to ProfileTrait(RepairBudget(500), call),
            ProfileSlot.PreferredShop to ProfileTrait(PreferredShop("Joe's Garage", "Springfield"), call),
        )
        show(MemoryShelf.Kept(store.copy(profile = profile)))
        compose.onNodeWithText("Budget").assertExists()
        compose.onNodeWithText("Keeps repairs under about 500").assertExists()
        compose.onNodeWithText("Shop").assertExists()
        compose.onNodeWithText("Trusts the shop Joe's Garage, Springfield").assertExists()
        compose.onNodeWithContentDescription("Forget Keeps repairs under about 500").performClick()
        compose.onNodeWithContentDescription("Forget Trusts the shop Joe's Garage, Springfield").performClick()
        assertEquals(listOf<MemoryItem>(MemoryItem.Profile(ProfileSlot.RepairBudget), MemoryItem.Profile(ProfileSlot.PreferredShop)), forgotten)
    }

    @Test
    fun anEmptyProfileShowsNoProfileGroup() {
        show(MemoryShelf.Kept(store))
        compose.onNodeWithText("Your profile").assertDoesNotExist()
    }

    @Test
    fun aForgetThatFailedSaysSo() {
        show(MemoryShelf.Kept(store), failed = true)
        compose.onNodeWithText("Otto could not change the notes. Try again.").assertExists()
    }
}
