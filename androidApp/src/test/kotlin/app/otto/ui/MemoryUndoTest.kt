package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.model.CarId
import app.otto.model.UserName
import app.otto.theme.OttoTheme
import app.otto.voice.CallMemory
import app.otto.voice.Forgetting
import app.otto.voice.Forgotten
import app.otto.voice.MemoryBook
import app.otto.voice.MemoryEdits
import app.otto.voice.MemoryFile
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryShelf
import app.otto.voice.UnreadableCopy
import app.otto.voice.VoiceLog
import app.otto.voice.demo.NoCallMemory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h1400dp")
class MemoryUndoTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val disk = object : MemoryFile, UnreadableCopy {
        var text: String? = FILE

        override suspend fun read(): String? = text

        override suspend fun write(text: String) {
            this.text = text
        }

        override suspend fun delete() {
            text = null
        }

        override suspend fun keep(text: String) = Unit

        override suspend fun keptAt(): Instant? = null

        override suspend fun drop() = Unit
    }
    private val book = MemoryBook(disk, disk, { Instant.fromEpochMilliseconds(CALL_MS + DAY_MS) }, VoiceLog {})
    private val memory = object : CallMemory by NoCallMemory {
        override val shelf: Flow<MemoryShelf> = book.shown

        override suspend fun forget(item: MemoryItem): Forgetting = book.forget(item)

        override suspend fun restore(item: Forgotten): Boolean = book.restore(item) { true }
    }

    private val onScreen = mutableStateOf(true)

    private fun show(): MemoryEdits {
        runBlocking { book.load() }
        val edits = MemoryViewModel(memory).edits
        compose.setContent {
            OttoTheme {
                if (onScreen.value) MemoryRoute(edits, remembers = true, synced = false, carNames = mapOf(CarId("gti") to "Daily driver"), UserName.NotAsked, onName = {}, onBack = {})
            }
        }
        return edits
    }

    @Test
    fun forgettingAnItemOffersUndoAndUndoPutsItBackAsItWas() {
        val edits = show()
        compose.waitForIdle()
        val before = edits.shelf.value
        compose.onNodeWithContentDescription("Forget Runs winter tyres").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Runs winter tyres").assertDoesNotExist()
        compose.onNodeWithText("Note forgotten").assertExists()
        compose.onNodeWithText("Undo").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Runs winter tyres").assertExists()
        compose.onNodeWithText("Note forgotten").assertDoesNotExist()
        assertEquals(before, edits.shelf.value)
    }

    @Test
    fun theUndoGoesAwayOnItsOwn() {
        show()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Forget Runs winter tyres").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Note forgotten").assertExists()
        compose.mainClock.advanceTimeBy(6_000)
        compose.onNodeWithText("Note forgotten").assertDoesNotExist()
    }

    @Test
    fun leavingTheScreenEndsTheUndo() {
        val edits = show()
        compose.onNodeWithContentDescription("Forget Runs winter tyres").performClick()
        compose.onNodeWithText("Note forgotten").assertExists()
        onScreen.value = false
        compose.waitForIdle()
        assertNull(edits.undo.value)
        onScreen.value = true
        compose.waitForIdle()
        compose.onNodeWithText("Note forgotten").assertDoesNotExist()
        compose.onNodeWithText("Runs winter tyres").assertDoesNotExist()
    }

    private companion object {
        const val CALL_MS = 1_796_893_200_000L
        const val DAY_MS = 86_400_000L
        val FILE = """
            {"memories":[
              {"id":"$CALL_MS-0","kind":"car","text":"Runs winter tyres","learnedMs":$CALL_MS,"sourcesMs":[$CALL_MS],"car":"gti","wordings":[{"callMs":$CALL_MS,"text":"Runs winter tyres"}]},
              {"id":"$CALL_MS-1","kind":"user","text":"Drives the highway to work","learnedMs":$CALL_MS,"sourcesMs":[$CALL_MS],"wordings":[{"callMs":$CALL_MS,"text":"Drives the highway to work"}]}
            ],
            "notes":[{"callMs":$CALL_MS,"car":"gti","text":"Asked about tyres"}],
            "ledger":[{"callMs":$CALL_MS,"state":"done"}]}
        """.trimIndent()
    }
}
