package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val CONFIRM_ON_ANOTHER_AUTOMATIC = "If the vehicle has another automatic, have a shop confirm what the code means there."

private fun electricalFaultOnAw4(solenoid: String) =
    "On a Jeep with the Aisin AW4 automatic, this is an electrical fault in $solenoid, not a worn transmission. Clean the " +
        "transmission's connector and check its wires, then have a shop measure that solenoid. The solenoids come out through " +
        "the oil pan."

private val AW4_SOLENOID_CAUSES = listOf(
    Cause("on an AW4 automatic, damaged wiring or a loose connector between the transmission and its computer", RepairKind.Wiring),
    Cause("on an AW4 automatic, a failed solenoid inside the transmission", RepairKind.TransmissionSolenoid),
    Cause("on an AW4 automatic, a poor ground at the transmission case", RepairKind.Wiring),
    Cause("less often, the transmission computer", RepairKind.Computer),
)

private val AW4_SOLENOID_COST = CostRange(lowUsd = 50, highUsd = 1_000)

private fun aw4Solenoid(vararg code: String, solenoid: String) = CodePlaybook(
    codes = codes(*code),
    causes = AW4_SOLENOID_CAUSES,
    test = null,
    fix = "${electricalFaultOnAw4(solenoid)} $CONFIRM_ON_ANOTHER_AUTOMATIC",
    cost = AW4_SOLENOID_COST,
)

internal val CHRYSLER_TRANSMISSION_PLAYBOOKS = listOf(
    aw4Solenoid("P1746", "P1747", solenoid = "shift solenoid B"),
    aw4Solenoid("P1748", solenoid = "the lockup solenoid"),
    CodePlaybook(
        codes = codes("P1744"),
        causes = listOf(
            Cause(
                "on a Compass or Patriot with the CVT, the engine straining while the car hardly moves, such as a steep slow climb, or " +
                    "gas and brake together",
                RepairKind.Other,
            ),
        ) + AW4_SOLENOID_CAUSES,
        test = null,
        fix = "On a Jeep Compass or Patriot with the CVT, this code means the transmission was working too hard and getting hot, not " +
            "that a solenoid failed. Stop, let it cool, and don't strain it like that again, since more heat can ruin it. " +
            "${electricalFaultOnAw4("shift solenoid A")} $CONFIRM_ON_ANOTHER_AUTOMATIC",
        cost = AW4_SOLENOID_COST,
    ),
    CodePlaybook(
        codes = codes("P1745"),
        causes = listOf(
            Cause(
                "on a 2006 or newer vehicle, a line pressure fault that was left for about 2,000 miles, which has its own code",
                RepairKind.TransmissionSolenoid,
                RepairKind.ValveBody,
                RepairKind.Wiring,
            ),
        ) + AW4_SOLENOID_CAUSES,
        test = null,
        fix = "On a 2006 or newer vehicle, the transmission has run for about 2,000 miles without control of its line pressure, so its " +
            "computer puts it in limp mode to protect it. Don't keep driving on it. Have a shop read the transmission's other " +
            "codes and fix the line pressure one first, since this code only follows it. " +
            "${electricalFaultOnAw4("shift solenoid A")} $CONFIRM_ON_ANOTHER_AUTOMATIC",
        cost = AW4_SOLENOID_COST,
    ),
    CodePlaybook(
        codes = codes("P1749"),
        causes = listOf(
            Cause("on a Ram diesel, damaged wiring to the transmission's throttle valve actuator", RepairKind.Wiring),
            Cause("on a Ram diesel, a failed throttle valve actuator, which holds the sensor", RepairKind.Other),
        ) + AW4_SOLENOID_CAUSES,
        test = null,
        fix = "On a Ram diesel, the position sensor in the transmission's throttle valve actuator reads too low. Check the actuator's " +
            "plug and wires, then replace the actuator. Then leave the key on for 30 seconds, so the engine computer can learn " +
            "it. ${electricalFaultOnAw4("the lockup solenoid")} $CONFIRM_ON_ANOTHER_AUTOMATIC",
        cost = AW4_SOLENOID_COST,
    ),
    CodePlaybook(
        codes = codes("P1718", "P1742", "P1743"),
        causes = listOf(
            Cause("a poor power feed or ground at the computer that set the code", RepairKind.Wiring),
            Cause("a failed transmission computer, or on a 2011 or newer vehicle the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "On a Jeep with the Aisin AW4 automatic, the transmission computer found a fault inside itself, and the factory answer " +
            "is to replace it. First clean its connector, power feed and ground, clear the code, and see if it comes back. On a " +
            "2011 or newer vehicle, P1718 means a computer could not save to its own memory. Clear it and drive. If it comes " +
            "back, a shop first tries to program the mileage and checks the computer's power and grounds. " +
            CONFIRM_ON_ANOTHER_AUTOMATIC,
        cost = CostRange(lowUsd = 50, highUsd = 600),
    ),
)
