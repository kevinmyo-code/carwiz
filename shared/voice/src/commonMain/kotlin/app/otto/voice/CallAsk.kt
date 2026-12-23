package app.otto.voice

import app.otto.model.RepairKind
import app.otto.model.ServiceItem

class CallAsk private constructor(val words: String) {
    companion object {
        fun cameBack(codes: List<String>, fix: RepairKind?): CallAsk = CallAsk("${joined(codes)} came back after the ${fixed(fix)}. What now?")

        fun checkFirst(codes: List<String>, first: RepairKind): CallAsk = CallAsk("Help me check the ${first.said} for ${joined(codes)}.")

        fun service(item: ServiceItem): CallAsk = CallAsk("Help me with the ${ServiceWords.due(item)}. Log it if I've done it.")

        fun findCause(codes: List<String>): CallAsk = CallAsk("Help me find the cause of ${joined(codes)}.")

        fun deeperLook(codes: List<String>): CallAsk = CallAsk("Take a deeper look at ${joined(codes)} for me.")

        fun confirmFix(codes: List<String>, fix: RepairKind?): CallAsk = CallAsk("Did the ${fixed(fix)} clear ${joined(codes)}?")

        fun openIssue(text: String): CallAsk = CallAsk("Let's look at this: ${text.trim()}")

        fun reportIssue(): CallAsk = CallAsk("Something in the app isn't working right. Help me sort it out, or send it to the team.")

        private fun joined(codes: List<String>): String {
            require(codes.isNotEmpty()) { "an ask about codes names at least one" }
            return codes.joinToString()
        }

        private fun fixed(fix: RepairKind?): String = fix?.let { "${it.said} fix" } ?: "fix"
    }
}
