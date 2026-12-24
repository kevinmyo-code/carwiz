package app.otto.voice

internal class HardCaseOffer {
    private val cases = HardCases()

    fun due(conversation: List<ModelMessage>, car: CarSnapshot): HardCase? {
        val latest = conversation.lastOrNull { it is ModelMessage.FromUser } as? ModelMessage.UserSaid ?: return null
        if (car == CarSnapshot.NoCar || SafetyCondition.namedIn(latest.text) || alreadyOffered(conversation)) return null
        return cases.of(conversation.filterIsInstance<ModelMessage.UserSaid>().map { it.text }, car)
    }

    private fun alreadyOffered(conversation: List<ModelMessage>): Boolean {
        val offeredAt = conversation.indexOfLast(::isTheOffer)
        if (offeredAt < 0) return false
        val answers = conversation.drop(offeredAt).filterIsInstance<ModelMessage.FromUser>()
        return !ConsultPhrases.isPlainYes((answers.singleOrNull() as? ModelMessage.UserSaid)?.text)
    }

    private fun isTheOffer(message: ModelMessage): Boolean =
        message is ModelMessage.OttoSaid && message.text.isNotBlank() &&
            (OttoBrief.DEEPER_LOOK_OFFER.startsWith(message.text.trim()) || ConsultPhrases.offersADeeperLook(message.text))
}
