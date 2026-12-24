package app.otto.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.otto.garage.CarToTake
import app.otto.garage.TakeEnd
import app.otto.garage.Taking
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TakeCarScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val done = mutableListOf<String>()
    private val mine = CarId("mine")
    private val sent = car("2018 Toyota Corolla", reads(stored = codes("P0420"))).copy(vin = corollaVin).drivenTo(84_210)

    private fun offered(joins: CarId? = null, confirmed: Boolean = true) = Taking.Offered(CarToTake(sent, Instant.parse("2026-12-22T18:00:00Z"), confirmed, joins))

    private fun show(taking: Taking, callLive: Boolean = false) = compose.setContent {
        OttoTheme {
            TakeCarScreen(taking, Units.UsCustomary, nameOf = { "My Corolla".takeIf { _ -> it == mine } }, TakeActions(onAdd = { done += "add"; Unit }.takeUnless { callLive }, onTryAgain = { done += "again" }, onClose = { done += "close" }))
        }
    }

    @Test
    fun theNewOwnerSeesWhatTheyGetBeforeTheyAddIt() {
        show(offered())
        compose.onNodeWithText("VIN 2T1BURHE0JC000001").assertExists()
        compose.onNodeWithText("84,210", substring = true).assertExists()
        compose.onNodeWithText("from a phone that runs the real Otto app", substring = true).assertExists()
        compose.onNodeWithText("Otto did not check them", substring = true).performScrollTo().assertExists()
        compose.onNodeWithText("Add car").performClick()
        assertEquals(listOf("add"), done)
    }

    @Test
    fun aSenderOttoCannotConfirmIsNotCalledReal() {
        show(offered(confirmed = false))
        compose.onNodeWithText("could not confirm", substring = true).assertExists()
        compose.onNodeWithText("runs the real Otto app", substring = true).assertDoesNotExist()
    }

    @Test
    fun aCarTheyAlreadyHaveGetsTheHistory() {
        show(offered(joins = mine))
        compose.onNodeWithText("You already have this car as My Corolla", substring = true).performScrollTo().assertExists()
        compose.onNodeWithText("Add history").performClick()
        assertEquals(listOf("add"), done)
    }

    @Test
    fun addingLocksTheButtons() {
        show(offered().copy(adding = true))
        compose.onNodeWithText("Adding the car").assertIsNotEnabled()
        compose.onNodeWithText("Not now").assertIsNotEnabled()
    }

    @Test
    fun aLostConnectionOffersAnotherTry() {
        show(Taking.Ended(TakeEnd.NoAnswer))
        compose.onNodeWithText("Try again").performClick()
        assertEquals(listOf("again"), done)
    }

    @Test
    fun aTakenLinkOnlyCloses() {
        show(Taking.Ended(TakeEnd.Taken))
        compose.onNodeWithText("Already claimed").assertExists()
        compose.onNodeWithText("Try again").assertDoesNotExist()
        compose.onNodeWithText("Close").performClick()
        assertEquals(listOf("close"), done)
    }

    @Test
    fun aCarIsNotAddedDuringACall() {
        show(offered(), callLive = true)
        compose.onNodeWithText("You can add this car after the call.").assertExists()
        compose.onNodeWithText("Add car").assertIsNotEnabled()
    }

    @Test
    fun theSellersOwnLinkSaysThatItStillWorks() {
        show(Taking.Ended(TakeEnd.Own))
        compose.onNodeWithText("It still works for them", substring = true).assertExists()
    }

    @Test
    fun anAddedCarNoLongerSaysTheLinkIsOpening() {
        show(Taking.Added(mine))
        compose.onNodeWithText("Car added").assertExists()
        compose.onNodeWithText("Opening link").assertDoesNotExist()
    }
}
