package app.otto.sims

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest

class MailboxOwnerTest {
    private val folder: File = createTempDirectory("mailbox").toFile()
    private val quick = TalkLimits(lookEvery = 5.milliseconds)

    @AfterTest
    fun deleteTheMailbox() {
        folder.deleteRecursively()
    }

    private fun mail(name: String, bytes: ByteArray) = File(folder, name).writeBytes(bytes)

    private fun mail(name: String, text: String) = mail(name, text.encodeToByteArray())

    private fun said(turn: SimTurn?): String? = (turn?.said as SimSaid.Words?)?.text

    private fun words(text: String) = SimTurn(SimSaid.Words(text), emptyList(), TurnExpect())

    @Test
    fun theFirstTurnOfTheScenarioIsSaidWithoutWaitingAndTheNextComesFromTheMailbox() = runBlocking {
        val owner = MailboxOwner(folder, words("It shakes at idle."), quick)
        assertEquals("It shakes at idle.", said(owner.next(null)))
        val second = async { owner.next("Which cylinder?") }
        WholeFile.write(File(folder, "owner-2.txt"), "Cylinder 2, I think.")
        assertEquals("Cylinder 2, I think.", said(second.await()))
        assertEquals("Which cylinder?", File(folder, "otto-1.txt").readText())
        assertEquals(setOf("otto-1.txt", "owner-2.txt"), folder.list().orEmpty().toSet())
    }

    @Test
    fun aByteOrderMarkAndWindowsLineEndsAreLeftOut() = runTest {
        mail("owner-1.txt", "\uFEFFIt's 38 °C out.\r\nIt smells of café.\r\n")
        assertEquals("It's 38 °C out.\nIt smells of café.", said(MailboxOwner(folder, null, quick).next(null)))
    }

    @Test
    fun aFileThatIsNotUtf8IsNamed() = runTest {
        mail("owner-1.txt", "Hello".toByteArray(Charsets.UTF_16))
        val refused = assertFailsWith<IllegalArgumentException> { MailboxOwner(folder, null, quick).next(null) }
        assertContains(refused.message.orEmpty(), "owner-1.txt is not UTF-8")
    }

    @Test
    fun theEndFileEndsTheTalkAfterTheLastWordsAreSaid() = runTest {
        val owner = MailboxOwner(folder, null, quick)
        mail("owner-1.txt", "Thanks, bye.")
        mail("end.txt", "")
        assertEquals("Thanks, bye.", said(owner.next(null)))
        assertNull(owner.next("Bye."))
        assertEquals("Bye.", File(folder, "otto-1.txt").readText())
    }

    @Test
    fun theTalkEndsAtItsTurnCapWithTheLastReplyInTheMailbox() = runTest {
        val owner = MailboxOwner(folder, null, quick.copy(turns = 2))
        (1..3).forEach { mail("owner-$it.txt", "Turn $it") }
        assertEquals("Turn 1", said(owner.next(null)))
        assertEquals("Turn 2", said(owner.next("Reply 1")))
        assertNull(owner.next("Reply 2"))
        assertEquals("Reply 2", File(folder, "otto-2.txt").readText())
    }

    @Test
    fun anOwnerWhoNeverWritesStopsTheTalkAndIsNamed() = runTest {
        val refused = assertFailsWith<IllegalStateException> { MailboxOwner(folder, words("Hi"), quick.copy(ownerWait = 30.minutes)).run { next(null); next("Hello") } }
        assertContains(refused.message.orEmpty(), "no owner-2.txt")
        assertContains(refused.message.orEmpty(), "30m")
    }

    @Test
    fun aRewrittenFileHoldsOnlyItsNewText() = runTest {
        val file = File(folder, "spend.json")
        WholeFile.write(file, "a longer first version")
        WholeFile.write(file, "short")
        assertEquals("short", file.readText())
        assertEquals(listOf("spend.json"), folder.list().orEmpty().toList())
    }
}
