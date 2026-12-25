package app.otto.voice

object PortReport {
    const val USUAL_SPOT =
        "under the dashboard on the driver's side, within reach of the steering column. It is a flat trapezoid plug about " +
            "two fingers wide with two rows of pins, sometimes behind a small cover marked OBD or DLC, and a flashlight helps."

    internal fun of(car: CarSnapshot, locations: PortLocations): ToolAnswer {
        val vehicle = VehicleKey.of(car.details)
            ?: return ToolAnswer.Told(
                "Not looked up: ${VehicleKey.notKnownYet(car.details)}. Ask for it and save it with " +
                    "${OttoTool.SaveCarDetails.toolName}, or describe the usual spot: $USUAL_SPOT",
            )
        val location = locations.find(vehicle.make, vehicle.model, vehicle.year)
        return ToolAnswer.Told(told(vehicle, location), LookUpCards.port(vehicle, location))
    }

    private fun told(vehicle: VehicleKey, location: PortLocation): String =
        when (location) {
            is PortLocation.Found -> "The OBD port on the ${vehicle.spoken} is ${location.where}. This location is checked."
            is PortLocation.NoObd2Port ->
                "The ${vehicle.spoken} has no standard OBD-II port. Instead it has ${location.instead}. An OBD-II adapter " +
                    "cannot read this car. Say so plainly, and help from what the user describes."
            PortLocation.NotInTable ->
                "The ${vehicle.spoken} is not in the app's table of checked port locations. If you know where the port is on this car, " +
                    "say it with a hedge, such as \"on most of these it's\". If you are not sure, say so and describe the usual spot: $USUAL_SPOT"
        }
}
