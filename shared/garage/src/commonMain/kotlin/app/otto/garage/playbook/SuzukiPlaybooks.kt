package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val FROM_THE_SWIFT_SPORT = "These steps come from Suzuki's manual for the first 1.6 Swift Sport, the ZC31S."

internal val SUZUKI_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P1510"),
        causes = listOf(
            Cause("a blown fuse in the engine computer's backup power feed", RepairKind.Wiring),
            Cause("a broken or shorted wire, or a loose connector, in that feed", RepairKind.Wiring),
        ),
        test = null,
        fix = "The engine computer lost the battery feed that keeps its memory alive with the key off. Check the fuse first. On the Swift " +
            "Sport it is the 15 amp RADIO fuse in the fuse block inside the car. The same fuse feeds the radio, the interior light, and " +
            "the diagnostic plug, so if those work, look for a loose or broken wire to the engine computer instead. That wire should carry " +
            "10 to 14 volts. A new fuse that blows again means a short, so find the short and do not fit a bigger fuse. " +
            FROM_THE_SWIFT_SPORT,
        cost = CostRange(lowUsd = 100, highUsd = 250),
    ),
    CodePlaybook(
        codes = codes("P1674", "P1676", "P1685"),
        causes = listOf(
            Cause("a loose or dirty connector at one of the car's computers", RepairKind.Wiring),
            Cause("a broken or shorted wire in the data lines between the computers", RepairKind.Wiring),
            Cause("a failed ABS, transmission, or other control computer", RepairKind.Other),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The car's computers lost contact with each other. P1674 means the whole data line failed, P1676 means the automatic " +
            "transmission's computer went silent, and P1685 means the ABS computer did. If P1674 is there, solve it first. With the key " +
            "off, check that each connector is clean and pushed home, then clear the code and run the engine for a minute. If the code " +
            "returns, a shop should test the data wires. For P1674 it can then unplug one computer at a time until the code stays away, " +
            "and must check that computer's power and ground before replacing it. $FROM_THE_SWIFT_SPORT",
        cost = CostRange(lowUsd = 100, highUsd = 1_500),
    ),
)
