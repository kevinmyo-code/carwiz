package app.otto.voice

import app.otto.model.Vin

internal object ManageCarWords {
    const val NO_NEW_NAME = "Nothing was changed: ask the user for the new name."

    const val NO_VIN = "Nothing was saved: ask the user to read out the VIN, 17 characters, and send it as vin."

    const val WHICH_CAR = "say which car"

    const val NO_SUCH_CAR = "no car in the garage is called that"

    const val SEVERAL_CARS = "more than one car in the garage fits that"

    private val again = "Call ${OttoTool.ManageCar.toolName} again with the same values only if the user says yes on their next turn."

    private val nothingWaiting =
        "no new car from the adapter is waiting for a name. To read the car it is plugged into, call ${OttoTool.ConnectAdapter.toolName}, then try again."

    fun notFound(why: String, cars: List<OwnCar>): String =
        if (cars.isEmpty()) "Nothing was changed: the garage has no cars yet."
        else "Nothing was changed: $why. The garage holds: ${cars.joinToString(", ", transform = ::listed)}. Ask the user which car they mean if it is not clear."

    fun nameTaken(name: String): String =
        "Nothing was changed: another car in the garage is already called $name. If this is a different car, ask the user for a name that tells the two apart."

    fun switched(name: String, plugIn: String?): String = listOfNotNull("This call is now about the $name, and the car facts describe it.", plugIn).joinToString(" ")

    fun added(name: String?): String =
        "Added ${called(name)} to the garage, and this call is now about it. Save what the user told you about it with ${OttoTool.SaveCarDetails.toolName}."

    fun renamed(before: String, name: String): String = "Renamed: the $before is now called $name."

    fun deleteAsk(name: String): String =
        "Not deleted yet. Tell the user this deletes the $name and all the app keeps about it, its scans, maintenance log, call notes, drives, and photo, " +
            "for good, then ask \"Delete it?\" in a turn of its own. $again"

    fun deleted(name: String, leftBehind: Set<CarLeftBehind>, moved: String?): String {
        val left = leftBehind.sorted().joinToString(" and ") { "its ${said(it)}" }
        val done = if (left.isEmpty()) "Deleted the $name, with everything the app kept about it." else "Deleted the $name, but $left could not be removed. Tell the user."
        return listOfNotNull(done, moved).joinToString(" ")
    }

    fun nowAbout(name: String?): String = name?.let { "This call is now about the $it." } ?: "The garage is empty now."

    fun vinAsk(name: String, vin: Vin): String =
        "Not saved yet. Read the VIN for the $name back one character at a time, ${vin.value.toList().joinToString(" ")}, and ask \"Save it?\" in a turn of its own. $again"

    fun vinSaved(name: String): String = "Saved: the $name now has that VIN. The app looks up its details from it."

    fun vinRefused(why: OwnVinCheck.Refused, name: String, said: String): String = when (why) {
        OwnVinCheck.Refused.NotAVin ->
            "Nothing was saved: that is not a VIN, which has 17 letters and digits and never I, O, or Q. It had ${said.length}. Ask the user to read it again slowly."
        OwnVinCheck.Refused.OnAnotherCar -> "Nothing was saved: another car in the garage already has that VIN."
        OwnVinCheck.Refused.ReadFromCar -> "Nothing was saved: the $name gave its own VIN to the adapter, and that one stays."
        OwnVinCheck.Refused.AlreadySet -> "Nothing to change: the $name already has that VIN."
        OwnVinCheck.Refused.NoCar -> "Nothing was saved: the $name is not in the garage any more."
    }

    fun foundSaved(name: String?): String = "Saved what the adapter read on ${called(name)}, and this call is now about it. The car facts hold the read."

    fun foundNothing(): String = "Nothing was saved: $nothingWaiting"

    fun foundDoesNotFit(name: String): String =
        "Nothing was saved: the car the adapter read is not the $name, because their VINs differ. Ask the user whether it is a new car or not theirs."

    fun notMineNothing(): String = "Nothing was changed: $nothingWaiting"

    fun gone(name: String): String = "Nothing was changed: the $name is not in the garage any more."

    private fun called(name: String?): String = name?.let { "the $it" } ?: "a new car with no name yet"

    private fun listed(car: OwnCar): String {
        val built = with(car.details) { listOfNotNull(year?.toString(), make, model).joinToString(" ") }
        return if (built.isEmpty() || SpokenCarName.same(built, car.name)) car.name else "${car.name} ($built)"
    }

    private fun said(part: CarLeftBehind): String = when (part) {
        CarLeftBehind.Notes -> "call notes"
        CarLeftBehind.Drives -> "drives"
        CarLeftBehind.Photo -> "photo"
        CarLeftBehind.Model3d -> "3D model"
        CarLeftBehind.Walk -> "photos taken around it"
        CarLeftBehind.Reports -> "reports made to share"
    }
}
