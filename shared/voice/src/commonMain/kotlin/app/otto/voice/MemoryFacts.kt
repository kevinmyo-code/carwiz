package app.otto.voice

import app.otto.model.CarId
import kotlinx.datetime.TimeZone

internal object MemoryFacts {
    const val GUIDE =
        "Notes from earlier calls, in the user's own words. They may be out of date. Never say you remember anything that is " +
            "not in these notes. When you talk about an open issue, first tell the user what the newest scan found and when, " +
            "such as no trouble codes today. A clean scan does not prove the issue is fixed. In your first answer of " +
            "the call, after you answer the user, you may ask about one open issue in one short question that names only that " +
            "issue, unless the user already asked about it or you opened the call by asking about one. Never name two open issues in one reply. Never bring up an open issue later in the call."

    const val UNREADABLE =
        "- Your notes from earlier calls could not be read. If the user asks what you remember, say you cannot see your notes " +
            "right now. Never guess what they said before."

    const val PROFILE_FIT = "Fit how much you explain and what you suggest to it."

    fun lines(recall: Recall, car: CarId?, zone: TimeZone): List<String> = when (recall) {
        Recall.Off -> emptyList()
        Recall.Unreadable -> listOf(UNREADABLE)
        is Recall.Known -> known(recall, car?.let(recall.cars::get), zone)
    }

    private fun known(recall: Recall.Known, car: CarRecall?, zone: TimeZone): List<String> {
        val lines = listOfNotNull(profile(recall.profile)) +
            recall.user.map { "- User: ${it.text}" } +
            car?.facts.orEmpty().map { "- Car: ${it.text}" } +
            car?.issues.orEmpty().map { "- Open issue (${CalendarDay.onPhone(it.lastMentioned, zone)}): ${it.text}" } +
            car?.lastCalls.orEmpty().map { "- Call ${CalendarDay.onPhone(it.call, zone)}: ${it.text}" } +
            listOfNotNull(unread(recall, zone))
        return if (lines.isEmpty()) emptyList() else listOf(GUIDE) + lines
    }

    private fun profile(answers: List<ProfileAnswer>): String? =
        answers.takeIf { it.isNotEmpty() }?.let { known -> "- Profile: ${known.joinToString("; ") { it.words }}. $PROFILE_FIT" }

    private fun unread(recall: Recall.Known, zone: TimeZone): String? {
        val newest = recall.unread.maxOrNull() ?: return null
        val calls = if (recall.unread.size == 1) "your call on" else "${recall.unread.size} calls, the newest on"
        return "- Notes not ready: you could not take notes from $calls ${CalendarDay.onPhone(newest, zone)}. If the user asks about it, say so."
    }
}
