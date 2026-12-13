package app.otto.voice

import app.otto.model.CarDetails

internal object PortReport {
    const val USUAL_SPOT =
        "under the dashboard on the driver's side, within reach of the steering column. It is a flat trapezoid plug about " +
            "two fingers wide with two rows of pins, sometimes behind a small cover marked OBD or DLC, and a flashlight helps."

    fun of(car: CarSnapshot, locations: PortLocations): String {
        val details = car.setupDetails()
        val make = details.make
        val model = details.model
        val year = details.year
        if (make == null || model == null || year == null) return notLookedUp(details)
        val name = "$year $make $model"
        return when (val location = locations.find(make, model, year)) {
            is PortLocation.Found -> "The OBD port on the $name is ${location.where}. This location is checked."
            PortLocation.NotInTable ->
                "The $name is not in the app's table of checked port locations. If you know where the port is on this car, " +
                    "say it with a hedge, such as \"on most of these it's\". If you are not sure, say so and describe the usual spot: $USUAL_SPOT"
        }
    }

    private fun notLookedUp(details: CarDetails): String {
        val missing = listOfNotNull("make".takeIf { details.make == null }, "model".takeIf { details.model == null }, "year".takeIf { details.year == null })
        val verb = if (missing.size == 1) "is" else "are"
        return "Not looked up: the car's ${spokenList(missing)} $verb not known yet. Ask for it and save it with " +
            "${OttoTool.SaveCarDetails.toolName}, or describe the usual spot: $USUAL_SPOT"
    }

    private fun spokenList(words: List<String>): String = when (words.size) {
        1 -> words.single()
        2 -> words.joinToString(" and ")
        else -> words.dropLast(1).joinToString(", ") + ", and " + words.last()
    }

    private fun CarSnapshot.setupDetails(): CarDetails = when (this) {
        CarSnapshot.NoCar -> CarDetails.None
        is CarSnapshot.NotScanned -> setup.details
        is CarSnapshot.Scanned -> setup.details
    }
}
