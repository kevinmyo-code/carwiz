package app.otto.voice

import app.otto.model.VinText

internal object GuestVinWords {
    private const val CHECK_IT = "Ask the user to check the VIN they gave, one character at a time, because it may have been typed or heard wrong."

    private val problems = mapOf(
        VinLookupProblem.Unreachable to "NHTSA could not be reached",
        VinLookupProblem.BadAnswer to "NHTSA gave no usable answer",
        VinLookupProblem.TooSlow to "NHTSA took too long to answer",
    )

    fun notAVin(text: VinText.NotAVin): String {
        val wrong = if (text.characters == VinText.VIN_LENGTH) "this one holds a character that no VIN has" else "${text.characters} came through"
        return "The VIN was not used: a VIN has ${VinText.VIN_LENGTH} letters and digits and never I, O, or Q, and $wrong. Ask the user to check it and give it again."
    }

    fun ownCar(car: GuestVin.OwnCar, onCall: Boolean, onGarageCar: Boolean): String = "Not switched: that VIN is the user's own ${car.name}, from their garage. " + when {
        onCall && onGarageCar -> "Say so. This call is about it already."
        onCall -> "Say so, and offer to switch with ${OttoTool.UseGarageCar.toolName}."
        else -> "Say so, and offer to switch: the user picks the ${car.name} on the home screen of the app, and this call moves to it."
    }

    fun answer(guest: GuestCar): String =
        (listOfNotNull(FROM_THE_VIN.takeIf { guest.given?.decoded != null && guest.vin == guest.given }) + sentences(guest)).joinToString(" ")

    fun lines(guest: GuestCar): List<String> =
        listOfNotNull(guest.vin?.decoded?.let { ExactCarFacts.buildLine(it.build) }) + sentences(guest).map { "- $it" }

    fun check(guest: GuestCar): String? = when (guest.vinCheck) {
        VinCheck.NoneGiven, VinCheck.NotReadYet -> null
        VinCheck.CarVinNotRead -> "The adapter could not read this car's VIN, so say you cannot confirm that it is the car with the VIN the user gave."
        VinCheck.Matches -> "The VIN the adapter read from this car is the VIN the user gave."
        VinCheck.Differs ->
            "The VIN the adapter read from this car is not the VIN the user gave" + guest.given?.decoded?.spoken?.let { ", which belongs to a $it" }.orEmpty() +
                ". Everything the adapter read belongs to the VIN the car gave. Ask the user to check what they typed or said."
    }

    private fun sentences(guest: GuestCar): List<String> = lookup(guest) + listOfNotNull(check(guest))

    private fun lookup(guest: GuestCar): List<String> {
        val vin = guest.vin ?: return emptyList()
        val unconfirmed = guest.scan?.vin == null
        val whose = if (unconfirmed) "the user" else "the car"
        val problem = when (val lookup = vin.lookup) {
            is VinLookup.Decoded -> ExactCarFacts.decodeLine(lookup.warnings)?.removePrefix("- ") ?: return emptyList()
            VinLookup.UnknownVin -> "NHTSA, the US safety agency, knows no car with the VIN $whose gave. It may be wrong, or the car may not have been sold in the US."
            is VinLookup.Failed -> return listOf(
                "The VIN $whose gave could not be looked up just now, because ${problems.getValue(lookup.why)}, so nothing is known from it. Say so." +
                    if (unconfirmed) " To try again, call ${OttoTool.UseAnotherCar.toolName} with the VIN again." else "",
            )
        }
        return listOfNotNull(problem, CHECK_IT.takeIf { unconfirmed })
    }

    private const val FROM_THE_VIN = "Its make, model, and year come from the VIN the user gave."
}
