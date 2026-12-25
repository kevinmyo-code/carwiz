package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.Units
import kotlinx.datetime.TimeZone

object OttoBrief {
    fun compose(state: BriefState): Brief {
        val chosen = BriefSections.all.filter { it.applies(state) }
        return Brief(chosen.joinToString(" ") { it.text(state) }, chosen.map { it.topic })
    }

    fun alreadyTold(line: String): String =
        "The app already told the user: $line Do not repeat it. Add only safety advice or an answer to anything else the user " +
            "asked. If there is nothing to add, reply with no words."

    private val FIRST_CAR_LINES = listOf(
        "- The user has no car in the app yet. This call sets up their first car.",
        "- The app has already opened the setup, so never say \"Before we start\". If you have not yet asked what car they drive, ask \"What do you drive?\"",
        "- Speech recognition can mishear a car's name. If an answer to a setup question does not sound like a real make or model, " +
            "it was misheard: do not treat it as a warning light or any other problem, and do not save it. Say you did not catch it and ask again.",
    )

    private val firstCar = CarSetup(CarDetails.None, odometer = null, gaps = CriticalDetail.entries.map { CriticalGap.Missing(it) })

    const val PHOTO_SHOWN_EARLIER = "(the user showed a photo here)"

    const val TOOL_GAVE_NO_ANSWER = "(no result: the tool did not finish)"

    val CHECKING_THE_CAR = listOf("Hang on, let me look.", "One sec, let me check.", "Let me take a look.")

    const val ON_IT = "Hang on, I'm on it."

    private val DEEPER_LOOK_OPEN = "- A deeper look may be offered for these codes: call ${OttoTool.Consult.toolName} to offer one."

    fun hardCaseOpen(case: HardCase): String =
        "This is a hard case: ${case.said}. A deeper look may be offered for it: call ${OttoTool.Consult.toolName} now to offer one, and say nothing first. " +
            "If the user just asked for something else, do that instead."

    const val DEEPER_LOOK_FAILED = "Sorry, I couldn't get to the bottom of that. I can still go by what the car's telling me."

    const val DEEPER_LOOK_OFFER = "I could dig into this one properly. It can take up to half a minute. Want me to?"

    const val FEEDBACK_SENT = "Sent. Thanks, the team reads these."

    const val FEEDBACK_SAVED = "I can't reach the team right now. It's saved, and I'll send it once you're back online."

    const val REPORT_ASK = "Okay, what went wrong?"

    const val REPORT_DROPPED = "Okay, I won't send anything."

    const val FEEDBACK_NOT_SENT = "Ah, that didn't go through. Ask me again in a bit."

    private val NOT_SCANNED = "It has not been scanned yet, so you do not know its trouble codes. Never say it has no codes or scanned " +
        "clean. To read them, call ${OttoTool.ConnectAdapter.toolName}, even if the adapter is connected now."

    private val READS_AN_UNKNOWN_CAR = "But it is plugged into another car: what it read matches no car in the garage, so its " +
        "readings are not this car's. Tell the user, and ask whose car it is: ${OttoTool.ManageCar.toolName} saves it with ${CarAction.NameFound.wire}, or keeps it out with ${CarAction.NotMine.wire}."

    private const val READS_NO_VIN = "But it could not read the car's VIN, so you cannot confirm it is plugged into this car. If the " +
        "readings do not fit this car, say so."

    private const val READS_NO_CAR_YET = "The app has not read yet which car it is plugged into, so give no readings from it for now."

    const val LOOKING_INTO_IT = "Okay, give me up to half a minute to think this through."

    fun facts(car: CarSnapshot, adapter: AdapterSeen, knownIssues: String, recall: Recall, units: Units, zone: TimeZone): String = buildList {
        add("Car facts for this call:")
        addAll(carLines(car, adapter, units, zone))
        add(adapterLine(adapter, car))
        (car as? CarSnapshot.Scanned)?.let { SavedFrameFacts.line(it.savedFrame, it.asOf, zone) }?.let(::add)
        car.ownSetup?.lastClear?.let { ClearWords.fact(it, zone) }?.let(::add)
        add(knownIssues)
        car.ownSetup?.let { MaintenanceFacts.quickCheckLine(it, adapter) }?.let(::add)
        if (ConsultGate.offerOpen(car, adapter)) add(DEEPER_LOOK_OPEN)
        addAll(MemoryFacts.lines(recall, car.id, zone))
    }.joinToString("\n")

    private fun carLines(car: CarSnapshot, adapter: AdapterSeen, units: Units, zone: TimeZone): List<String> = when (car) {
        CarSnapshot.NoCar -> FIRST_CAR_LINES + CarSetupFacts.lines(firstCar, units, zone)
        is CarSnapshot.Guest -> GuestCarFacts.lines(car.guest, units, zone)
        is CarSnapshot.NotScanned -> listOf("- Car: ${car.car}. $NOT_SCANNED") + CarSetupFacts.lines(car.setup, units, zone)
        is CarSnapshot.Scanned -> scannedLines(car, adapter, units, zone)
    }

    private fun adapterLine(adapter: AdapterSeen, car: CarSnapshot): String = when (adapter) {
        AdapterSeen.Unknown -> "- OBD adapter: you cannot tell yet whether an adapter has connected on this phone. Do not offer the adapter guide until it is known."
        AdapterSeen.Never -> "- OBD adapter: none has ever connected to this phone."
        AdapterSeen.Before -> "- OBD adapter: one has connected before, but none is connected now."
        is AdapterSeen.ConnectedNow -> listOfNotNull("- OBD adapter: ${adapter.name ?: "the adapter"} is connected now.", readsLine(adapter.reads, car)).joinToString(" ")
    }

    private fun readsLine(reads: AdapterReads, car: CarSnapshot): String? = when (reads) {
        AdapterReads.ThisCar -> null
        AdapterReads.NoVin -> READS_NO_VIN
        AdapterReads.NotReadYet -> READS_NO_CAR_YET
        AdapterReads.NewCar -> READS_AN_UNKNOWN_CAR
        is AdapterReads.UnknownCar -> MovedCarWords.fact(reads) ?: READS_AN_UNKNOWN_CAR
        is AdapterReads.GuestCar -> readsAnotherCar(reads)
        is AdapterReads.GarageCar -> if (car is CarSnapshot.Guest) readsAnotherCar(reads) else "${readsAnotherCar(reads)} ${moveTheCallTo(reads.name)}"
    }

    private fun readsAnotherCar(reads: AdapterReads.AnotherCar): String =
        "But it is ${reads.where}, so what it reads is not this car's. Tell the user, and say it must be plugged into this car to read it."

    private fun moveTheCallTo(car: String): String =
        "If they want to talk about the $car instead, call ${OttoTool.ConnectAdapter.toolName}, which reads the $car and moves this call to it."

    private fun scannedLines(car: CarSnapshot.Scanned, adapter: AdapterSeen, units: Units, zone: TimeZone): List<String> = buildList {
        add("- Car: ${car.car}.")
        addAll(CarSetupFacts.lines(car.setup, units, zone))
        add("- Last scan: ${DayAge.dated(car.at, car.asOf, zone)}.")
        addAll(ScanFacts.lastScanLines(car.codes, car.notRead, live = adapter.readsThisCar))
        addAll(BmwCodeFacts.lines(car.bmwCodes))
        add(SmogFacts.line(car.monitors))
        addAll(ScanHistoryFacts.lines(car.history, units, zone))
    }
}
