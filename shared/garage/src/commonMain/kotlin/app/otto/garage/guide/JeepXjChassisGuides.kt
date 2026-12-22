package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch

private val XJ_AW4_FLUID = listOf(CarMatch("Jeep", setOf("Cherokee"), 1997..2001, liters = 4.0))
private val XJ_LATER_HEATER = listOf(CarMatch("Jeep", setOf("Cherokee"), 1997..2001))

internal val JEEP_XJ_CHASSIS_GUIDES = listOf(
    RepairGuide(
        id = "xj-aw4-fluid",
        title = "Check the automatic transmission fluid, AW4",
        cars = XJ_AW4_FLUID,
        signs = "Slow, slipping or rough shifts, a red leak under the middle of the Jeep, or any transmission code. Check the fluid before " +
            "you pay for anything else.",
        difficulty = Difficulty.Easy,
        time = "15 minutes after a drive",
        tools = listOf("Clean lint-free rag", "Long thin funnel"),
        parts = listOf("Automatic transmission fluid, the same type that is in it now"),
        steps = listOf(
            "Drive about 15 miles, so the fluid is fully warm.",
            "Park on level ground and set the parking brake.",
            "Leave the engine idling. With your foot on the brake, move the shifter slowly through every gear and back to Park.",
            "Wipe the dipstick handle and the top of its tube, so no dirt falls in.",
            "Pull the dipstick, wipe it, push it all the way in, and pull it again. Warm fluid should reach the full mark.",
            "Look at the fluid. Pink to dark red and clear is healthy. Dark brown or black with a burnt smell means that it overheated and must be changed.",
            "Rub it between two fingers. Metal flakes or a lot of grit mean wear inside, so have a shop check the transmission.",
            "If it is low, add a little through the dipstick tube and check again. Stop at the full mark.",
            "If it was low, look for the leak. It does not use up fluid.",
        ),
        cautions = listOf(
            "Keep the parking brake on and the shifter in Park while you are under the hood, and stay clear of the belt and the fan.",
            "Do not overfill it. Too much fluid foams, and the transmission can fail. Suck the extra out through the tube.",
            "The factory manual names Dexron and Mercon fluid for the AW4. In 2007 Chrysler changed its advice to ATF plus 4, in bulletin 21-014-07. Find out which one is in it before you top it up.",
            "Milky pink fluid means coolant got in from the radiator. Stop driving it.",
        ),
        source = "https://charm.li/Jeep/2000/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Maintenance/Fluids/Fluid%20-%20A%2FT/Service%20and%20Repair/Fluid%20Level%20and%20Condition%20Check/",
    ),
    RepairGuide(
        id = "xj-steering-wobble",
        title = "Track down a violent steering wobble",
        cars = XJ_ALL,
        signs = "The steering wheel shakes hard after a bump at speed and does not stop until you slow down. Owners call it death wobble. A " +
            "loose track bar is a common cause, and worn joints, wheel bearings and bad tires can do it too.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf("Floor jack and jack stands", "Wheel chocks", "Tire pressure gauge", "Flashlight", "Pry bar", "A helper"),
        parts = emptyList(),
        steps = listOf(
            "Check the tires first. Set the pressures, and look for bulges, uneven wear and lost balance weights.",
            "Park on level ground with the wheels on the ground, the engine off, the parking brake set and the rear wheels chocked.",
            "Turn the key to on but leave the engine off, so the steering wheel is not locked. Have a helper turn it a quarter turn each way, again and again, while you watch from the side. Keep your hands clear.",
            "Watch both ends of the track bar, the bar that runs from the driver side frame rail across to the axle. Any movement or clunk at an end means a worn joint, bushing or loose bolt.",
            "Watch each tie rod end and the drag link the same way. Up and down slop there means a worn joint.",
            "Look at the frame rail where the steering box bolts on, for cracks and loose bolts.",
            "Raise the front, and set it on jack stands.",
            "Hold a front wheel at the top and the bottom and rock it in and out while the helper looks behind it. If the wheel moves but the steering knuckle stays still, the wheel bearing is loose. If the knuckle moves on the end of the axle, a ball joint is worn.",
            "Do not condemn the upper ball joint for moving up and down. It slides a little by design, so have a shop measure it.",
            "Hold it at the sides and rock it. Play there points to a tie rod end or the wheel bearing. Then do the other wheel.",
            "Look at the control arm bushings for torn rubber, and at the steering damper for leaks.",
            "Tighten each loose bolt to the factory torque for your year, and replace worn joints and bushings. Then have the wheels balanced and the front end aligned.",
        ),
        cautions = listOf(
            "Never get under the Jeep on a jack alone. Use jack stands.",
            "If it wobbles while you drive, hold the wheel firmly, ease off the gas, brake gently, and stop off the road. Do not stamp on the brake or speed up.",
            "Do not drive it at all if a tie rod end, a ball joint, a track bar bolt or the steering box mount is loose or cracked. It can come apart and leave you without steering, so have it towed.",
            "Even if nothing looks loose, do not drive it at highway speed until the cause is fixed.",
            "A new steering damper only hides the wobble for a while. It does not fix it.",
            "Some 1993 to 1996 Cherokees left the factory without a weld where the steering box mounts. Recall 97V-069 checks and fixes it free, so ask a dealer if yours was done.",
        ),
        source = "https://slickrock4x4.com/death-wobble-causes-and-fixes/",
        runsTheEngine = false,
    ),
    RepairGuide(
        id = "xj-blower-resistor",
        title = "Heater fan works only on high, blower resistor",
        cars = XJ_LATER_HEATER,
        signs = "The heater fan blows only on its highest speed, or some speeds are dead, because the blower resistor or its plug burned out. A " +
            "burnt smell from under the passenger side of the dash is a clue.",
        difficulty = Difficulty.Easy,
        time = "30 minutes to 1 hour",
        tools = listOf("Screwdrivers and a small socket set", "Flashlight", "Multimeter"),
        parts = listOf("Blower motor resistor", "Replacement plug with wires, if the old one is melted", "Blower motor, if the plug melted"),
        steps = listOf(
            "Switch the key off, disconnect the negative battery cable, and wait two minutes so the airbags cannot fire.",
            "In the passenger footwell, take off the kick cover under the heater box.",
            "Find the resistor on the bottom of the heater box. It has a plug with several wires.",
            "Pull the plug's lock out, press its latch, and unplug it.",
            "Look at the plug and the pins. Brown or melted plastic means that it overheated.",
            "Measure between the resistor's output pin and each speed pin. An open circuit on any of them means a bad resistor.",
            "Remove the two screws and pull the resistor out.",
            "Screw the new one in, to only 20 inch pounds. If the plug is melted, splice in a new one, wire by wire.",
            "Push the plug on until it clicks, push its lock in, and refit the kick cover.",
            "Connect the battery, turn the key on, and try every fan speed.",
        ),
        cautions = listOf(
            "A melted plug usually means that an old blower motor pulls too much current. Replace the motor too, or the new plug melts as well.",
            "The fan switch in the dash can melt the same way. Check it if some speeds stay weak.",
            "If you smell burning, switch the fan off until it is fixed.",
        ),
        source = "https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Heating%20and%20Air%20Conditioning/Blower%20Motor%20Resistor/Service%20and%20Repair/",
        runsTheEngine = false,
    ),
)
