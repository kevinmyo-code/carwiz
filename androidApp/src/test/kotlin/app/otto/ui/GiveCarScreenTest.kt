package app.otto.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.otto.garage.Giving
import app.otto.garage.SendState
import app.otto.garage.TransferRefusal
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GiveCarScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val gti = car("GTI")
    private val address = "https://otto.test/car/code#key"
    private val done = mutableListOf<String>()

    private fun show(giving: Giving?, synced: Boolean = false, callLive: Boolean = false) = compose.setContent {
        OttoTheme {
            GiveCarRoute(
                gti,
                synced,
                GiveActions(
                    MutableStateFlow(giving),
                    onLook = { done += "look" },
                    onMake = { done += "make" },
                    onSend = { done += "send $it" },
                    onCancel = { done += "cancel" },
                    onDelete = { done += "delete"; Unit }.takeUnless { callLive },
                ),
                onBack = {},
            )
        }
    }

    private fun ready(state: SendState, failed: TransferRefusal? = null) = Giving(gti.id, state, busy = false, failed = failed)

    @Test
    fun beforeTheLinkIsMadeTheSellerSeesWhatMovesAndWhatStays() {
        show(ready(SendState.NotSent))
        compose.onNodeWithText("VIN, make, model, year, and mileage").performScrollTo().assertExists()
        compose.onNodeWithText("What you paid, who did the work, and your notes").performScrollTo().assertExists()
        compose.onNodeWithText("after 7 days at most", substring = true).performScrollTo().assertExists()
        compose.onNodeWithText("Make the link").performClick()
        assertEquals(listOf("look", "make"), done)
    }

    @Test
    fun aWaitingLinkCanBeSentAgainOrCancelled() {
        show(ready(SendState.Waiting(address, Instant.parse("2026-12-28T18:00:00Z"))))
        compose.onNodeWithText("Waiting for the new owner").assertExists()
        compose.onNodeWithText("Send the link").performClick()
        compose.onNodeWithText("Cancel the link").performClick()
        assertEquals(listOf("look", "send $address", "cancel"), done)
    }

    @Test
    fun onceTheNewOwnerHasItTheSellerIsAskedBeforeTheCarIsDeleted() {
        show(ready(SendState.Received), synced = true)
        compose.onNodeWithText("Delete from my garage").performClick()
        assertEquals(listOf("look"), done)
        compose.onNodeWithText("Delete GTI", substring = true).assertExists()
        compose.onNodeWithText("Delete").performClick()
        assertEquals(listOf("look", "delete"), done)
    }

    @Test
    fun theCarCannotBeDeletedDuringACall() {
        show(ready(SendState.Received), callLive = true)
        compose.onNodeWithText("Delete from my garage").assertIsNotEnabled()
        compose.onNodeWithText("after the call", substring = true).assertExists()
    }

    @Test
    fun aRefusalSaysWhyAndLeavesTheButton() {
        show(ready(SendState.NotSent, TransferRefusal.TooMany))
        compose.onNodeWithText("You have too many links waiting. Cancel one first.").assertExists()
        compose.onNodeWithText("Make the link").performClick()
        assertEquals(listOf("look", "make"), done)
    }

    @Test
    fun whatAnotherCarIsDoingIsNotShown() {
        show(Giving(car("Truck").id, SendState.Received, busy = false))
        compose.onNodeWithText("The new owner has it").assertDoesNotExist()
        compose.onNodeWithText("One moment").assertIsNotEnabled()
    }

    @Test
    fun untilTheNewOwnersPhoneHasSavedTheCarTheSellerIsNotOfferedTheDelete() {
        show(ready(SendState.Taken))
        compose.onNodeWithText("Keep your copy until it has", substring = true).assertExists()
        compose.onNodeWithText("Delete from my garage").assertDoesNotExist()
        compose.onNodeWithText("Check again").performClick()
        assertEquals(listOf("look", "look"), done)
    }
}
