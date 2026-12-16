package app.otto.voice

import app.otto.model.UserName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class UserNameToolTest {
    private class HeldNames(var held: UserName = UserName.NotAsked, val broken: Boolean = false) : NameBook {
        override suspend fun name(): UserName = if (broken) error("disk gone") else held

        override suspend fun save(name: UserName) {
            if (broken) error("disk gone")
            held = name
        }
    }

    private val logged = mutableListOf<String>()

    private fun tool(book: NameBook) = UserNameTool(book, VoiceLog(logged::add))

    @Test
    fun aNameTheUserGivesIsSavedTrimmedAndShownInTheNextFacts() = runTest {
        val book = HeldNames()
        val tool = tool(book)
        assertEquals("- The user's name: not known yet.", tool.facts())
        assertEquals("Saved the user's name as Kevin.", tool.answer(mapOf(UserNameTool.NAME to "  Kevin ")))
        assertEquals(UserName.Known("Kevin"), book.held)
        assertEquals("- The user's name: Kevin.", tool.facts())
    }

    @Test
    fun aUserWhoWouldRatherNotSayIsNeverAskedAgain() = runTest {
        val book = HeldNames()
        val tool = tool(book)
        assertTrue("Never ask again" in tool.answer(mapOf(UserNameTool.DECLINED to "true")))
        assertEquals(UserName.Declined, book.held)
        assertEquals("- The user's name: they would rather not say.", tool.facts())
    }

    @Test
    fun aBlankOrOverlongNameIsRefusedAndNothingIsSaved() = runTest {
        val book = HeldNames()
        listOf(mapOf(UserNameTool.NAME to " "), mapOf(UserNameTool.NAME to "x".repeat(UserName.MOST_CHARS + 1)), emptyMap()).forEach {
            assertTrue(tool(book).answer(it).startsWith("Not saved: send the name"))
        }
        assertEquals(UserName.NotAsked, book.held)
    }

    @Test
    fun aNewNameReplacesTheOldOne() = runTest {
        val book = HeldNames(UserName.Known("Kevin"))
        tool(book).answer(mapOf(UserNameTool.NAME to "Kev"))
        assertEquals(UserName.Known("Kev"), book.held)
    }

    @Test
    fun aNameThatCannotBeReadOrSavedSaysSoAndKeepsOttoFromAskingAgain() = runTest {
        val tool = tool(HeldNames(broken = true))
        assertEquals("- The user's name: it could not be read right now. Do not ask for it.", tool.facts())
        assertTrue(tool.answer(mapOf(UserNameTool.NAME to "Kevin")).startsWith("Not saved: the phone could not save it."))
        assertEquals(listOf("user name not read: IllegalStateException", "user name not saved: IllegalStateException"), logged)
    }
}
