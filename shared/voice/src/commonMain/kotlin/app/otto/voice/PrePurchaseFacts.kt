package app.otto.voice

import app.otto.model.Units
import kotlin.math.roundToInt

internal object PrePurchaseFacts {
    fun lead(guest: GuestCar, units: Units): List<String> {
        if (!checking(guest)) return emptyList()
        val leads = listOfNotNull(VIN_DIFFERS.takeIf { guest.vinCheck == VinCheck.Differs }) + checked(guest)?.let { readLeads(it, units) }.orEmpty()
        return leads.dropLast(1) + leads.takeLast(1).map { "$it $INSPECTION_IN_LEAD" }
    }

    private fun readLeads(read: PrePurchaseRead, units: Units): List<String> =
        listOfNotNull(
            permanentOnly(read).takeIf { it.isNotEmpty() }?.let { "- Lead with this: ${ScanFacts.codesSaid(it)} is a permanent code with no stored code. $WHY_PERMANENT" },
            "- Lead with this: the codes look cleared recently: ${clearWords(read, units)}. $HIDDEN_FAULT".takeIf { RecentClear.check(read) is ClearCheck.Signs },
        )

    fun findings(guest: GuestCar, units: Units): List<String> {
        if (guest.scan == null || !checking(guest)) return emptyList()
        val read = checked(guest) ?: return listOf(NOT_CHECKED)
        return listOfNotNull(
            permanentLine(read.permanent).takeIf { permanentOnly(read).isEmpty() },
            checkLine(read, units),
        )
    }

    fun odometerLine(guest: GuestCar, units: Units): String? {
        val scan = guest.scan ?: return null
        return when (val odometer = scan.odometer) {
            is GuestOdometer.Kilometres -> "- Odometer, read from the car just now: ${distance(odometer.value, units)}." + (if (checking(guest)) " $COMPARE_DASHBOARD" else "")
            GuestOdometer.NotReported -> noOdometer("the car does not report its odometer").takeIf { checking(guest) }
            is GuestOdometer.NotRead -> noOdometer(odometer.reason).takeIf { checking(guest) }
        }
    }

    private fun noOdometer(reason: String): String = "- Odometer: not read ($reason). Ask the user what the dashboard shows."

    private fun checking(guest: GuestCar): Boolean = guest.reason.checklist == GuestChecklist.PrePurchase

    private fun checked(guest: GuestCar): PrePurchaseRead? = guest.scan?.prePurchase?.takeIf { checking(guest) }

    private fun checkLine(read: PrePurchaseRead, units: Units): String? = when (val check = RecentClear.check(read)) {
        is ClearCheck.Signs -> null
        is ClearCheck.NoSigns -> "- Recent clear check: ${clearWords(read, units)}. " +
            if (check.partial) "The check was partial: no sign of a recent clear in what was read." else "No sign of a recent clear."
        ClearCheck.NotChecked -> "- Recent clear check: ${clearWords(read, units)}. Could not check for a recent clear."
    }

    private fun permanentLine(permanent: List<CarCode>?): String? = when {
        permanent == null -> null
        permanent.isEmpty() -> "- Permanent codes: none."
        else -> "- Permanent codes: ${ScanFacts.codesSaid(permanent)}. $WHY_PERMANENT"
    }

    private fun clearWords(read: PrePurchaseRead, units: Units): String = listOf(
        read.kilometresSinceCleared.words("distance") { "${distance(it, units)} driven" },
        read.warmUpsSinceCleared.words("warm-ups") { warmUps(it.roundToInt()) },
    ).joinToString(" and ") + " since the codes were cleared, and " + monitorWords(read.monitors)

    fun monitorWords(tally: MonitorTally?): String = when {
        tally == null -> "the readiness monitors not read"
        tally.supported == 0 -> "no readiness monitors reported by the car"
        else -> "${tally.incomplete} of ${tally.supported} readiness monitors not complete"
    }

    private fun warmUps(count: Int): String = if (count == 1) "1 warm-up" else "$count warm-ups"

    private fun distance(kilometres: Double, units: Units): String = "${units.distance.fromKilometres(kilometres).roundToInt()} ${units.distance.spoken}"

    private fun Measured.words(name: String, read: (Double) -> String): String = when (this) {
        is Measured.Value -> (if (atLeast) "at least " else "") + read(value)
        is Measured.Failed -> "$name not read ($reason)"
    }

    const val VIN_DIFFERS =
        "- Lead with this: the VIN the adapter read from this car is not the VIN the user gave. First ask the user to check what they typed or " +
            "said. If they gave it right, tell them to compare the VIN on the dashboard plate, the door sticker, and the title, and not to pay " +
            "until all of them agree. Do not accuse the seller: a typing mistake or a replaced engine computer can explain it."

    private const val HIDDEN_FAULT =
        "A recent clear can hide a fault that has not set its code again yet, so no codes now does not mean no faults."

    const val WHY_PERMANENT =
        "A permanent code stays after the codes are cleared, until the car's own checks pass, so it points to a fault that is still there."

    private const val COMPARE_DASHBOARD = "Ask the user to compare it with the dashboard."

    const val INSPECTION_IN_LEAD = "Say this, and in the same reply suggest a pre-purchase inspection by a mechanic before they buy."

    private val NOT_CHECKED =
        "- This read did not check whether the codes were cleared recently. Call ${OttoTool.ConnectAdapter.toolName} to read the car again with that check."
}
