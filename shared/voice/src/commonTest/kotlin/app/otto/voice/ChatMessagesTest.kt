package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ChatMessagesTest {
    private val toolRound = listOf(
        ModelMessage.UserSaid("How hot is it?"),
        ModelMessage.OttoSaid("Let me look."),
        ModelMessage.ToolCalled(ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "30"))),
        ModelMessage.ToolCalled(ModelEvent.ToolCall("read_freeze_frame", emptyMap())),
        ModelMessage.ToolAnswered("summarize_live_data", "Coolant 90 C."),
        ModelMessage.ToolAnswered("read_freeze_frame", "No freeze frame.", told = "No freeze frame."),
    )
    private val twoQuestions = listOf(ModelMessage.UserSaid("Any codes?"), ModelMessage.OttoSaid("One, P0420."), ModelMessage.UserSaid("Say again?"))
    private val toldNote = ModelMessage.ToolAnswered("read_freeze_frame", "No freeze frame.", told = "No freeze frame.").note

    private fun messages(vararg conversation: ModelMessage, toolUse: ToolUse = ToolUse.Allowed, cue: UserCue? = null): List<ChatMessage> {
        val request = ModelRequest(CarSnapshot.NoCar, Brief("You are Otto.", emptyList()), FACTS, Units.UsCustomary, conversation.toList(), LiveBlock(LIVE, null, LiveState.NoAdapter), OttoTool.entries, toolUse, cue)
        return ChatMessages.of(ModelPrompt.turns(request), toolBlocks = toolUse != ToolUse.Undeclared)
    }

    private fun user(vararg blocks: ChatBlock) = ChatMessage(ChatRole.User, blocks.toList())

    private fun otto(vararg blocks: ChatBlock) = ChatMessage(ChatRole.Assistant, blocks.toList())

    private fun words(vararg paragraphs: String) = ChatBlock.Words(paragraphs.joinToString("\n\n"))

    @Test
    fun theFactsTheQuestionTheLiveValuesAndTheLengthNoteShareOneTextBlock() {
        assertEquals(listOf(user(words(FACTS, "Any codes?", LIVE, ReplyLength.Short.note))), messages(ModelMessage.UserSaid("Any codes?")))
    }

    @Test
    fun theLiveValuesTheCueAndTheLengthNoteRideOnTheLatestUserMessageOnly() {
        val sent = messages(*twoQuestions.toTypedArray(), cue = UserCue.Repeat)

        assertEquals(user(words(FACTS, "Any codes?")), sent.first())
        assertEquals(user(words("Say again?", LIVE, checkNotNull(UserCue.Repeat.line), ReplyLength.Short.note)), sent.last())
    }

    @Test
    fun aCachePointClosesTheMessageBeforeTheLatestUserMessage() {
        val sent = messages(*twoQuestions.toTypedArray())

        assertEquals(listOf(ChatRole.User, ChatRole.Assistant, ChatRole.User), sent.map { it.role })
        assertEquals(otto(words("One, P0420."), ChatBlock.CachePoint), sent[1])
        assertFalse(listOf(sent[0], sent[2]).any { ChatBlock.CachePoint in it.blocks })
    }

    @Test
    fun aFirstQuestionCarriesNoCachePoint() {
        assertFalse(ChatBlock.CachePoint in messages(ModelMessage.UserSaid("Any codes?")).single().blocks)
    }

    @Test
    fun ottosWordsInARowJoinIntoOneBlockAndABlankLineAloneIsDropped() {
        val sent = messages(ModelMessage.UserSaid("Hi"), ModelMessage.OttoSaid(" "), ModelMessage.OttoSaid("Hey."), ModelMessage.OttoSaid("\n"), ModelMessage.OttoSaid("What's up?"))

        assertEquals(otto(words("Hey.\nWhat's up?")), sent[1])
    }

    @Test
    fun aToolRoundGoesBackAsOttosToolUsesAndOneUserMessageOfResultsMatchedByOrder() {
        assertEquals(
            listOf(
                user(words(FACTS, "How hot is it?", LIVE)),
                otto(
                    words("Let me look."),
                    ChatBlock.ToolUse("call_0", ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "30"))),
                    ChatBlock.ToolUse("call_1", ModelEvent.ToolCall("read_freeze_frame", emptyMap())),
                ),
                user(
                    ChatBlock.ToolResult("call_0", "Coolant 90 C.", note = null),
                    ChatBlock.ToolResult("call_1", "No freeze frame.", toldNote),
                    words(ReplyLength.Told.note),
                ),
            ),
            messages(*toolRound.toTypedArray()),
        )
    }

    @Test
    fun toolResultsLeadTheirUserMessageEvenWhenTheAppSpokeFirst() {
        val sent = messages(
            ModelMessage.UserSaid("Read it."),
            ModelMessage.ToolCalled(ModelEvent.ToolCall("read_freeze_frame", emptyMap())),
            ModelMessage.AppRan("Adapter reconnected."),
            ModelMessage.ToolAnswered("read_freeze_frame", "No freeze frame."),
        )

        assertEquals(user(ChatBlock.ToolResult("call_0", "No freeze frame.", note = null), words("Adapter reconnected."), words(ReplyLength.Told.note)), sent[2])
    }

    @Test
    fun aRequestThatWithholdsToolsKeepsPastToolRoundsAsToolBlocksAndEndsWithTheNotes() {
        val allowed = messages(*toolRound.toTypedArray())
        val withheld = messages(*toolRound.toTypedArray(), toolUse = ToolUse.Withheld)

        assertEquals(allowed.dropLast(1), withheld.dropLast(1))
        assertEquals(allowed.last().blocks.dropLast(1) + words(ModelPrompt.ANSWER_WITHOUT_TOOLS, ReplyLength.Told.note), withheld.last().blocks)
    }

    @Test
    fun aRequestThatWithholdsToolsBeforeAnyToolRoundAddsTheNotesToTheLatestUserMessage() {
        val sent = messages(ModelMessage.UserSaid("Hi"), toolUse = ToolUse.Withheld)

        assertEquals(listOf(user(words(FACTS, "Hi", LIVE, ModelPrompt.ANSWER_WITHOUT_TOOLS, ReplyLength.Short.note))), sent)
    }

    @Test
    fun aRequestWithoutToolBlocksTellsPastToolRoundsAsTextInTheSameRoles() {
        assertEquals(
            listOf(
                user(words(FACTS, "How hot is it?", LIVE)),
                otto(words("Let me look."), words("(called summarize_live_data with seconds=30)"), words("(called read_freeze_frame)")),
                user(words("(summarize_live_data returned) Coolant 90 C."), words("(read_freeze_frame returned) No freeze frame.\n$toldNote", ReplyLength.Told.note)),
            ),
            messages(*toolRound.toTypedArray(), toolUse = ToolUse.Undeclared),
        )
    }

    @Test
    fun aPhotoGoesAsItsOwnBlockBetweenTheTexts() {
        val photo = Photo(byteArrayOf(1, 2, 3), PhotoType.Jpeg)

        assertEquals(listOf(user(words(FACTS), ChatBlock.Picture(photo), words(LIVE, ReplyLength.Told.note))), messages(ModelMessage.UserShowed(photo)))
    }

    private companion object {
        const val FACTS = "Car: GTI. Codes: P0420."
        const val LIVE = "Live values: none."
    }
}
