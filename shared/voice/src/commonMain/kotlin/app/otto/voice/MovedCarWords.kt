package app.otto.voice

internal object MovedCarWords {
    const val NOTICE = "(The user said nothing. The app just read which car the adapter is plugged into, and it is not known to be the car this call is about. " +
        "The OBD adapter line in the car facts says what it found. Tell the user in one short sentence, and ask what that line says to ask.)"

    private val tool = OttoTool.ManageCar.toolName
    private val saves = CarAction.NameFound.wire
    private val notTheirs = "If it is not theirs, call it with ${CarAction.NotMine.wire}."

    fun fact(reads: AdapterReads.UnknownCar): String? = found(reads)?.let {
        if (reads.mayBeThisCar) "But $it Do not give what it reads as this car's until they say so. ${ask(reads)}" else "But it is plugged into another car: $it So what it reads is not this car's. ${ask(reads)}"
    }

    fun found(reads: AdapterReads.UnknownCar): String? = when {
        reads.mayBeThisCar -> "the VIN it read is new: no car in the garage has it${reads.built?.let { ", and it says $it" }.orEmpty()}."
        reads.built == null -> reads.likely?.let { "it gives no VIN, and neither does the $it from the garage, so it is probably the $it." }
        reads.likely == null -> "its VIN says ${reads.built}, which is not in the garage yet."
        else -> "its VIN says ${reads.built}, so it is probably the ${reads.likely} from the garage."
    }

    fun ask(reads: AdapterReads.UnknownCar): String = if (reads.mayBeThisCar) {
        "Tell the user, and offer to add it as a new car, or to save it on this car if it is the same one. For a new car, call $tool with $saves and a name for it. " +
            "If it is the car this call is about, call it with $saves and that car. $notTheirs"
    } else {
        "Tell the user which car it is, and ask if they want to switch to it. ${answers(reads.likely)}"
    }

    private fun answers(likely: String?): String {
        val yes = if (likely == null) "call $tool with $saves and a name for it" else "call $tool with $saves and car $likely"
        return "If they do, $yes. If they say it is the car this call is about after all, call it with $saves and that car. $notTheirs"
    }
}
