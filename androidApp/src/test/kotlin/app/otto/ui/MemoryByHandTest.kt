package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import app.otto.model.CarId
import app.otto.model.UserName
import app.otto.theme.OttoTheme
import app.otto.voice.CallMemory
import app.otto.voice.Forgetting
import app.otto.voice.Forgotten
import app.otto.voice.HandMemory
import app.otto.voice.MemoryBook
import app.otto.voice.MemoryFile
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryShelf
import app.otto.voice.MemoryStore
import app.otto.voice.PreferredShop
import app.otto.voice.ProfileAnswer
import app.otto.voice.ProfileChoice
import app.otto.voice.ProfileSlot
import app.otto.voice.Remembered
import app.otto.voice.RepairBudget
import app.otto.voice.UnreadableCopy
import app.otto.voice.VoiceLog
import app.otto.voice.demo.NoCallMemory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MemoryByHandTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val disk = object : MemoryFile, UnreadableCopy {
        override suspend fun read(): String? = null

        override suspend fun write(text: String) {
            check(!full) { "the disk is full" }
        }

        override suspend fun delete() = Unit

        override suspend fun keep(text: String) = Unit

        override suspend fun keptAt(): Instant? = null

        override suspend fun drop() = Unit
    }
    private var full = false
    private val book = MemoryBook(disk, disk, Clock.System::now, VoiceLog {})
    private val memory = object : CallMemory by NoCallMemory {
        override val shelf: Flow<MemoryShelf> = book.shown

        override suspend fun learn(text: String, car: CarId?): HandMemory = book.learn(text, car, carKnown = { true })

        override suspend fun answer(answer: ProfileAnswer): HandMemory = book.answer(answer)

        override suspend fun forget(item: MemoryItem): Forgetting = book.forget(item)

        override suspend fun restore(item: Forgotten): Boolean = book.restore(item) { true }
    }
    private var name by mutableStateOf<UserName>(UserName.NotAsked)
    private val gti = CarId("gti")

    private fun show() {
        runBlocking { book.load() }
        val edits = MemoryViewModel(memory).edits
        compose.setContent {
            OttoTheme { MemoryRoute(edits, remembers = true, synced = false, carNames = mapOf(gti to "GTI"), name, onName = { name = it }, onBack = {}, Modifier.fillMaxSize()) }
        }
        compose.waitForIdle()
    }

    private fun open(row: String) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(row))
        compose.onNodeWithText(row).performClick()
    }

    private fun type(label: String, text: String) = compose.onNode(hasSetTextAction() and hasText(label)).performTextReplacement(text)

    private fun save() = compose.onNodeWithText("Save").performClick()

    private fun kept(): MemoryStore = (runBlocking { book.shown.first() } as MemoryShelf.Kept).store

    private fun assertRow(row: String, answer: String) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(row))
        compose.onNode(hasText(row) and hasText(answer)).assertExists()
    }

    @Test
    fun everyPartOfTheProfileIsListedEvenWhenNothingIsSet() {
        show()
        listOf("Your name", "Working on cars", "Tools", "Answers", "Repairs", "Repair budget", "Your shop").forEach { assertRow(it, "Not set") }
    }

    @Test
    fun aTypedNameIsKeptAndRemovingItDeclinesIt() {
        show()
        open("Your name")
        compose.onNodeWithText("Otto calls you this.").assertExists()
        type("Your name", " Kim ")
        save()
        assertEquals(UserName.Known("Kim"), name)
        assertRow("Your name", "Kim")
        compose.onNodeWithText("Saved").assertExists()
        open("Your name")
        compose.onNodeWithText("Remove").performClick()
        assertEquals(UserName.Declined, name)
        assertRow("Your name", "Not set")
    }

    @Test
    fun aNameThatIsTooLongCannotBeSaved() {
        show()
        open("Your name")
        type("Your name", "K".repeat(41))
        compose.onNodeWithText("Use 40 characters or fewer.").assertExists()
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun aChoiceIsPickedAndSavedAndHasNoRemoveUntilThen() {
        show()
        open("Tools")
        compose.onNodeWithText("Remove").assertDoesNotExist()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNode(isSelectable() and hasText("Has basic hand tools")).performClick()
        save()
        assertEquals(ProfileChoice.HandTools, kept().profile[ProfileSlot.Tools]?.answer)
        assertRow("Tools", "Has basic hand tools")
    }

    @Test
    fun aRemovedAnswerCanBePutBack() {
        show()
        open("Tools")
        compose.onNodeWithText("Has basic hand tools").performClick()
        save()
        open("Tools")
        compose.onNodeWithText("Remove").performClick()
        assertRow("Tools", "Not set")
        compose.onNodeWithText("Saved").assertDoesNotExist()
        compose.onNodeWithText("Undo").performClick()
        assertRow("Tools", "Has basic hand tools")
    }

    @Test
    fun aBudgetMustBeAWholeNumber() {
        show()
        open("Repair budget")
        type("Most you'd spend on a repair", "a lot")
        compose.onNodeWithText("Use a whole number, like 500.").assertExists()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        type("Most you'd spend on a repair", "1,500")
        save()
        assertEquals(RepairBudget(1500), kept().profile[ProfileSlot.RepairBudget]?.answer)
    }

    @Test
    fun aShopNeedsANameAndItsPlaceIsOptional() {
        show()
        open("Your shop")
        type("Where it is, optional", "Springfield")
        compose.onNodeWithText("Save").assertIsNotEnabled()
        type("Shop name", "Joe's Garage")
        type("Where it is, optional", "")
        save()
        assertEquals(PreferredShop("Joe's Garage", null), kept().profile[ProfileSlot.PreferredShop]?.answer)
    }

    @Test
    fun aWrittenMemoryIsAboutYouOrACar() {
        show()
        open("Add something to remember")
        compose.onNodeWithText("Save").assertIsNotEnabled()
        type("What should Otto remember?", "Drives the highway to work")
        save()
        open("Add something to remember")
        type("What should Otto remember?", "Runs winter tyres")
        compose.onNode(isSelectable() and hasText("GTI")).performClick()
        save()
        assertEquals(listOf(null to "Drives the highway to work", gti to "Runs winter tyres"), kept().memories.map { (it as? Remembered.AboutCar)?.car to it.text })
        assertRow("Drives the highway to work", "Drives the highway to work")
        compose.onNodeWithText("Nothing yet.").assertDoesNotExist()
    }

    @Test
    fun aRefusedMemorySaysWhyAndEditingItClearsTheReason() {
        show()
        open("Add something to remember")
        val refusals = mapOf(
            "x ".repeat(80) to "Keep it to 140 characters.",
            "Call me on 555 123 4567 8901" to "Leave out phone and card numbers.",
            "The VIN is 2T1BURHE0JC000001" to "Leave out the VIN. It has its own place on the Car page.",
            "The adapter is 00:11:22:33:44:55" to "Leave out device addresses.",
        )
        refusals.forEach { (text, why) ->
            type("What should Otto remember?", text)
            save()
            compose.onNodeWithText(why).assertExists()
        }
        type("What should Otto remember?", "Runs winter tyres")
        compose.onNodeWithText("Leave out device addresses.").assertDoesNotExist()
        compose.onNodeWithText("Save").assertIsEnabled()
        assertEquals(emptyList(), kept().memories)
    }

    @Test
    fun aMemoryOttoAlreadyHasIsNotAddedTwice() {
        show()
        repeat(2) {
            open("Add something to remember")
            type("What should Otto remember?", "Runs winter tyres")
            save()
        }
        compose.onNodeWithText("Otto already remembers this.").assertExists()
        assertEquals(1, kept().memories.size)
    }

    @Test
    fun anAnswerThatCouldNotBeSavedSaysSoAndKeepsTheSheetOpen() {
        show()
        full = true
        open("Tools")
        compose.onNodeWithText("Has basic hand tools").performClick()
        save()
        compose.onNodeWithText("Couldn't save that. Try again.").assertExists()
        assertNull(kept().profile[ProfileSlot.Tools])
    }
}
