package app.otto.voice

import kotlinx.datetime.TimeZone

internal object OpenProblemCard {
    fun of(question: String?, car: CarSnapshot, recall: Recall, zone: TimeZone): CallCard? {
        val asked = question ?: return null
        val repair = car.ownSetup?.repairToAsk?.takeIf { RepairQuestion.about(it) == asked }
        if (repair != null) return CallCard.Facts(FactTopic.OpenProblem, titled(repair.kind.said), listOfNotNull(repair.symptom?.let { CardLine.Fact("Problem", titled(it.said)) }))
        val issue = car.id?.let { (recall as? Recall.Known)?.cars?.get(it) }?.issues?.firstOrNull { it.nextCallAsk?.question == asked } ?: return null
        return CallCard.Facts(FactTopic.OpenProblem, titled(issue.text), listOf(CardLine.Fact("Last talked about", CardDates.day(CalendarDay.onPhone(issue.lastMentioned, zone)))))
    }
}
