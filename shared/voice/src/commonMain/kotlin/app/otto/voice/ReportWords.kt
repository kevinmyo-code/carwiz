package app.otto.voice

internal enum class ReportAnswer { Yes, Send, No, Correction, Hold, Other }

internal object ReportWords {
    private const val LEAST_WORDS_THAT_CORRECT = 3

    private val asksToReport = Regex(
        "(?:(?:hey|hi|ok|okay|otto|um|uh|so|yeah|please|actually|can|could|may|i|we|you|id|want|wanna|would|like|need|to|let|me|lets|help) )*" +
            "(?:report|file|submit|send|raise) (?:(?:a|an|the|this|some|in|new|app) )*" +
            "(?:issues?|bugs?|problems?|(?:bug|problem|issue) reports?)" +
            "(?: (?:with|in|about|on|to) (?:the |this |your |otto )?(?:app|otto|team))*(?: please| now| thanks)*",
    )
    private val sends = setOf("send", "submit", "file", "filed")
    private val agrees = setOf(
        "yes", "yeah", "yep", "yup", "ya", "sure", "ok", "okay", "alright", "right", "correct", "exactly", "absolutely", "definitely", "perfect", "great", "good",
        "thats", "ahead", "do",
    )
    private val fitsAYes = sends + agrees + setOf(
        "a", "all", "an", "app", "as", "bug", "course", "for", "go", "i", "idea", "in", "is", "issue", "it", "its", "lets", "looks", "me", "my", "now", "of", "off", "one", "over",
        "please", "problem", "report", "sounds", "team", "thank", "thanks", "that", "the", "them", "this", "to", "uh", "um", "want", "would", "you",
    )
    private val refuses = setOf("no", "nope", "nah", "dont", "never", "cancel", "forget", "stop", "not")
    private val fitsANo = refuses + sends + setOf("mind", "it", "that", "this", "the", "report", "thanks", "thank", "you", "please", "now", "right", "okay", "ok", "do", "want", "to", "i", "um", "uh", "actually")
    private val corrects = refuses + setOf("actually", "also", "and", "wait", "but", "almost", "kinda", "sorta", "well")
    private val questions = listOf(listOf("is"), listOf("do", "i"), listOf("do", "you"))
    private val waits = setOf("um", "uh", "hmm", "hold", "on", "wait", "one", "a", "sec", "second", "minute", "just", "let", "me", "think", "so", "well", "hang", "give")

    fun asksToReport(said: String): Boolean = asksToReport.matches(spokenWords(said).joinToString(" "))

    fun answer(said: String): ReportAnswer {
        val words = spokenWords(said)
        return when {
            words.isEmpty() || words.all(waits::contains) -> ReportAnswer.Hold
            questions.any { words.take(it.size) == it } -> ReportAnswer.Other
            words.all(fitsAYes::contains) && words.any(sends::contains) -> ReportAnswer.Send
            words.all(fitsAYes::contains) && words.any(agrees::contains) -> ReportAnswer.Yes
            words.all(fitsANo::contains) && words.any(refuses::contains) -> ReportAnswer.No
            words.first() in corrects && words.size >= LEAST_WORDS_THAT_CORRECT -> ReportAnswer.Correction
            else -> ReportAnswer.Other
        }
    }
}
