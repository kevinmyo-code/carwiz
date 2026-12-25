package app.otto.voice

internal object MovedCarWords {
    const val NOTICE = "(The user said nothing. The app just read which car the adapter is plugged into, and it is not the car this call is about. " +
        "The OBD adapter line in the car facts says which car it is. Tell the user in one short sentence, and ask if they want to switch to it.)"

    private val tool = OttoTool.ManageCar.toolName
    private val saves = CarAction.NameFound.wire

    fun fact(reads: AdapterReads.UnknownCar): String? = found(reads)?.let {
        "But it is plugged into another car: $it So what it reads is not this car's. Tell the user, and ask if they want to switch. ${answers(reads.likely)}"
    }

    fun found(reads: AdapterReads.UnknownCar): String? = when {
        reads.built == null -> null
        reads.likely == null -> "its VIN says ${reads.built}, which is not in the garage yet."
        else -> "its VIN says ${reads.built}, so it is probably the ${reads.likely} from the garage."
    }

    fun answers(likely: String?): String {
        val yes = if (likely == null) "call $tool with $saves and a name for it" else "call $tool with $saves and car $likely"
        return "If they do, $yes. If they say it is the car this call is about after all, call it with $saves and that car. If it is not theirs, call it with ${CarAction.NotMine.wire}."
    }
}
