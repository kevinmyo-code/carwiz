package app.otto.voice

import app.otto.model.Engine
import app.otto.model.Units
import kotlinx.datetime.TimeZone

internal object GuestCarFacts {
    const val INSPECTION = "- Whenever the user asks about buying it, say in that same answer to get a pre-purchase inspection from a mechanic " +
        "before they pay."

    const val NO_VERDICT =
        "- The user may buy this car. Never say whether to buy it. Give what you found, worst first, and say what an OBD read " +
            "cannot see, such as rust, accident damage, fluids, tyres, and brakes."

    fun lines(guest: GuestCar, units: Units, zone: TimeZone): List<String> =
        PrePurchaseFacts.lead(guest, units).let { lead ->
            listOf(carLine(guest)) + lead +
                listOfNotNull(INSPECTION.takeIf { lead.isEmpty() && guest.reason.checklist == GuestChecklist.PrePurchase })
        } +
            GuestVinWords.lines(guest) +
            scanLines(guest.scan, zone) +
            PrePurchaseFacts.findings(guest, units) +
            listOfNotNull(PrePurchaseFacts.odometerLine(guest, units)) +
            rule(guest.scan) +
            listOfNotNull(NO_VERDICT.takeIf { guest.reason.checklist == GuestChecklist.PrePurchase })

    fun carLine(guest: GuestCar): String =
        "- Guest car (${guest.reason.said}, not in the garage): ${described(guest)}; " +
            (if (guest.scan == null) "no scans." else "scanned just now, in this call only.")

    private fun described(guest: GuestCar): String {
        val spoken = guest.spoken ?: return "the user has not said its make, model, or year"
        if (guest.vin?.decoded == null) return "$spoken, as the user said"
        val vin = if (guest.scan?.vin == null) "the VIN the user gave" else "its VIN"
        return listOfNotNull(spoken, guest.details.engine?.let(::engineWords)).joinToString(" ") + ", decoded from $vin"
    }

    private fun engineWords(engine: Engine): String = when (engine) {
        is Engine.Combustion -> "${engine.liters} L"
        Engine.ElectricMotor -> "electric"
    }

    private fun scanLines(scan: GuestScan?, zone: TimeZone): List<String> {
        scan ?: return emptyList()
        val frame = (scan.frame as? StoredFrame.Frame)?.let { SavedFrameFacts.line(SavedFrame(it, scan.at), scan.at, zone) }
        return ScanFacts.lines(scan.codes, scan.notRead) + BmwCodeFacts.lines(scan.bmwCodes) + listOfNotNull(frame)
    }

    private fun rule(scan: GuestScan?): String =
        "- While a guest car is active, talk only about it, and do not bring up the user's own car unless the user does. " +
            (if (scan == null) NOT_READ_YET else READ_NOW) + " " +
            "If the user says they own it or bought it, offer to add it to their garage with ${OttoTool.ManageCar.toolName}. " +
            "When the user wants to talk about their own car again, call ${OttoTool.UseGarageCar.toolName}."

    private val READ_NOW =
        "The adapter reads this car now, and nothing from the read is saved. When the user asks what the read found, " +
            "answer from these facts and call no tool, not even ${OttoTool.CodePlaybook.toolName} or " +
            "${OttoTool.ReadMonitorTests.toolName}, until they ask why or how to fix it."

    private val NOT_READ_YET =
        "Nothing about a guest car is saved. The adapter has not read it in this call, so help from what the user describes, " +
            "and if the adapter is plugged into this car, call ${OttoTool.ConnectAdapter.toolName} to read it."
}
