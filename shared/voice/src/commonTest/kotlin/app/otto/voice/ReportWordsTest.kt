package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class ReportWordsTest {
    @Test
    fun anAskToReportIsHeardOnlyWhenItSaysNothingElse() {
        val heard = listOf(
            CallAsk.reportIssue().words to true,
            "Report an issue." to true,
            "Hey Otto, can I report a bug?" to true,
            "I'd like to file a bug report." to true,
            "I want to report a problem in the app please" to true,
            "I want to report a problem, the app keeps disconnecting." to false,
            "I have a problem with my brakes." to false,
            "Report a problem with my car." to false,
            "Can you log a brake job?" to false,
            "What does the report say?" to false,
        )
        assertEquals(heard, heard.map { (said, _) -> said to ReportWords.asksToReport(said) })
    }

    @Test
    fun anAnswerIsAYesOnlyWhenEveryWordFitsOne() {
        val answers = listOf(
            "Yes." to ReportAnswer.Yes,
            "Yeah, that's it." to ReportAnswer.Yes,
            "That's my issue." to ReportAnswer.Yes,
            "Alright, do it, yes." to ReportAnswer.Yes,
            "Go ahead." to ReportAnswer.Yes,
            "Sounds good." to ReportAnswer.Yes,
            "OK" to ReportAnswer.Yes,
            CallCard.Report.SEND_WORDS to ReportAnswer.Send,
            "Yes, send it to the team." to ReportAnswer.Send,
            "Yep, file that as an issue." to ReportAnswer.Send,
            "Is that right?" to ReportAnswer.Other,
            "Do you send it to the team?" to ReportAnswer.Other,
            "Send it later." to ReportAnswer.Other,
            "Okay, but not now." to ReportAnswer.Other,
            "Yes, and the map froze too." to ReportAnswer.Other,
            "What would it say?" to ReportAnswer.Other,
            "No." to ReportAnswer.No,
            "No, never mind." to ReportAnswer.No,
            "Don't send it." to ReportAnswer.No,
            "Not right now." to ReportAnswer.No,
            "No, it's the logbook card." to ReportAnswer.Correction,
            "No, that's not it, it's the leak map." to ReportAnswer.Correction,
            "Wait, no, not the map, the leak map." to ReportAnswer.Correction,
            "Also the map froze." to ReportAnswer.Correction,
            "No, don't bother." to ReportAnswer.No,
            "Don't worry about it." to ReportAnswer.No,
            "Actually, leave it." to ReportAnswer.No,
            "No, it's fine, forget about it." to ReportAnswer.No,
            "No, that's not right." to ReportAnswer.Other,
            "Actually, what's my coolant temperature?" to ReportAnswer.Other,
            "Wait, what's that noise?" to ReportAnswer.Other,
            "And how much is an oil change?" to ReportAnswer.Other,
            "Also, what does P0420 mean?" to ReportAnswer.Other,
            "Also can you check my tires" to ReportAnswer.Other,
            "Well, my engine is overheating right now!" to ReportAnswer.Other,
            "No, it's overheating right now!" to ReportAnswer.Other,
            "Stop the car or keep driving?" to ReportAnswer.Other,
            "Um, hold on." to ReportAnswer.Hold,
        )
        assertEquals(answers, answers.map { (said, _) -> said to ReportWords.answer(said) })
    }
}
