package app.otto.voice

import app.otto.model.Units
import app.otto.model.newestFirst

internal object MaintenanceFacts {
    private val LOGGING =
        "When the user tells you about a service, such as an oil change, save it with ${OttoTool.LogService.toolName} as soon as " +
            "you hear it, with the mileage if they know it. If the tool holds an entry, read it back and ask the user, then send it " +
            "again confirmed only if they say it is right."

    private const val QUICK_CHECK =
        "When the car facts list a maintenance quick check, offer it right after you say \"That's all I need\", unless the user " +
            "called about a problem that could make the car unsafe: then help with that first and offer it after. Offer it in a few " +
            "words, such as \"I can start your maintenance log with a few quick questions. It takes a minute. Want to?\" If the user " +
            "agrees, ask about one item at a time, such as \"When was your last oil change?\", and save each answer that way. If the " +
            "user does not know an item, wants to skip it, or turns the check down, save each item left as not known and move on."

    val GUIDE = "$LOGGING $QUICK_CHECK"

    fun lines(setup: CarSetup, units: Units): List<String> = listOfNotNull(
        setup.log.takeIf { it.isNotEmpty() }?.newestFirst()
            ?.joinToString("; ", "- Maintenance log, newest first: ", ".") { ServiceWords.logged(it, units) },
        setup.quickCheck.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", "- Maintenance quick check still to ask: ", ".") { ServiceWords.spoken(it) },
    )
}
