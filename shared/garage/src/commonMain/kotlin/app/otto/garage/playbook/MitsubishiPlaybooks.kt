package app.otto.garage.playbook

import app.otto.model.RepairKind

private val AWC_WIRING = Cause("damaged wiring or connectors at the all-wheel control pump unit", RepairKind.Wiring)
private val AWC_COMPUTER = Cause("rarely, the all-wheel control computer", RepairKind.Computer)
private val WASTEGATE_ACTUATOR = Cause("the turbo's wastegate actuator", RepairKind.Other)
private val WASTEGATE_SOLENOID = Cause("a wastegate solenoid, or its wiring", RepairKind.Other)
private val BOOST_COMPUTER = Cause("rarely, the engine computer", RepairKind.Computer)
private val SST_COMPUTER = Cause("the transmission computer, which is part of the mechatronic", RepairKind.Computer, RepairKind.ValveBody)

internal val MITSUBISHI_PLAYBOOKS: List<CodePlaybook> = listOf(
    CodePlaybook(
        codes = codes("P1235", "P1238"),
        causes = listOf(
            Cause("an airflow sensor that is wet, dirty, or failing", RepairKind.MafSensor),
            Cause("a loose connector or bad wire at the airflow sensor", RepairKind.Wiring),
            Cause("the engine computer, or its old software", RepairKind.Computer),
        ),
        test = SensorReadingCheck(Sensor.MassAirFlow),
        fix = "The airflow sensor and the throttle do not agree about how much air goes in. Rev the engine and check that the airflow " +
            "reading climbs with it. Look for water or snow in the air cleaner box, and dry it. Then check the sensor's connector, " +
            "and ask a dealer about software updates before you buy a sensor.",
        cost = CostRange(lowUsd = 0, highUsd = 400),
    ),
    CodePlaybook(
        codes = codes("P1241"),
        causes = listOf(
            Cause("old engine computer software, on cars with a bulletin for it", RepairKind.Computer),
            Cause("an air leak into the intake after the airflow sensor", RepairKind.VacuumLeak),
            Cause("the electronic throttle body", RepairKind.ThrottleBody),
            Cause("a loose connector or damaged wiring at the throttle body", RepairKind.Wiring),
        ),
        test = null,
        fix = "The engine made more torque than the computer asked for, so the computer limits the throttle. Check the intake for leaks " +
            "and the throttle body connector first. If both are good, ask a dealer about the software update, then have the " +
            "throttle body tested.",
        cost = CostRange(lowUsd = 0, highUsd = 900),
    ),
    CodePlaybook(
        codes = codes("P0234"),
        causes = listOf(
            Cause("a small rubber hose that is off or cracked between the turbo's wastegate actuator and its solenoid", RepairKind.VacuumLeak),
            WASTEGATE_ACTUATOR,
            WASTEGATE_SOLENOID,
            BOOST_COMPUTER,
        ),
        test = null,
        fix = "The turbo made too much boost, so the engine computer cuts fuel to protect the engine. Stay out of boost until it is fixed. " +
            "Look first at the small rubber hoses at the wastegate actuator, then have the actuator and the solenoid tested. If a " +
            "boost controller or a tune was added, go back to the stock setup before you buy parts.",
        cost = CostRange(lowUsd = 5, highUsd = 1500),
    ),
    CodePlaybook(
        codes = codes("P2263"),
        causes = listOf(
            Cause("a boost leak in a hose, a clamp, or the intercooler", RepairKind.VacuumLeak),
            WASTEGATE_ACTUATOR,
            WASTEGATE_SOLENOID,
            BOOST_COMPUTER,
        ),
        test = null,
        fix = "On the turbo Lancer and the Evolution, this code means that the engine got too little air under boost. On another Mitsubishi, " +
            "confirm the meaning in its own manual. Check every hose and clamp from the turbo to the throttle for a split or a loose fit. " +
            "Then check the bypass valve, the wastegate actuator, and the wastegate solenoid, and suspect the turbo last.",
        cost = CostRange(lowUsd = 0, highUsd = 2500),
    ),
    CodePlaybook(
        codes = codes("P0243", "P0247"),
        causes = listOf(
            Cause("the wastegate solenoid that the code names", RepairKind.Other),
            Cause("a loose connector or damaged wire at that solenoid", RepairKind.Wiring),
            BOOST_COMPUTER,
        ),
        test = null,
        fix = "The circuit of a wastegate solenoid is open or shorted. P0243 is solenoid 1, and P0247 is solenoid 2, which the " +
            "Evolution X has. Unplug the solenoid and measure across its two pins. On an Evolution or a turbo Lancer, a good one reads " +
            "29 to 35 ohms at 68 degrees Fahrenheit. For another Mitsubishi, use the value in its own manual. If it is good, check its " +
            "connector and wires.",
        cost = CostRange(lowUsd = 10, highUsd = 300),
    ),
    CodePlaybook(
        codes = codes("P1247"),
        causes = listOf(
            Cause("a fault in the transmission", RepairKind.ValveBody, RepairKind.TransmissionInternal),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "This code is the engine computer passing on a problem in the transmission, whether that is the CVT, the automatic, or the " +
            "twin-clutch SST. Read the transmission's own codes and fix those first.",
        cost = CostRange(lowUsd = 100, highUsd = 4000),
    ),
    CodePlaybook(
        codes = codes("P1506"),
        causes = listOf(
            Cause("dirt around the throttle plate", RepairKind.ThrottleBody),
            Cause("a failed throttle body", RepairKind.ThrottleBody),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The idle runs too low in the cold. Clean the throttle plate area with the ignition off, and have the throttle's learned " +
            "value reset after it.",
        cost = CostRange(lowUsd = 10, highUsd = 700),
    ),
    CodePlaybook(
        codes = codes("P1507"),
        causes = listOf(
            Cause("an air leak into the intake", RepairKind.VacuumLeak),
            Cause("a failed throttle body", RepairKind.ThrottleBody),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The idle runs too high in the cold. Look for an intake leak first, then have the throttle body tested.",
        cost = CostRange(lowUsd = 10, highUsd = 700),
    ),
    CodePlaybook(
        codes = codes("P1590"),
        causes = listOf(
            Cause("a break in the data wiring between the transmission and engine computers", RepairKind.Wiring),
            Cause("the engine or transmission computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The transmission computer cannot tell the engine computer to ease off during a shift, so engine power is held back. Check " +
            "for other lost-contact codes, a weak battery, and loose computer connectors before you suspect a computer.",
        cost = CostRange(lowUsd = 0, highUsd = 1500),
    ),
    CodePlaybook(
        codes = codes("P1603"),
        causes = listOf(
            Cause("a blown fuse or broken wire in the engine computer's constant battery feed", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
            Cause("on a 2006 or 2007 Raider, the engine computer or the wires that power it", RepairKind.Computer, RepairKind.Wiring),
        ),
        test = null,
        fix = "The engine computer lost the battery feed that keeps its memory alive. Check the battery terminals and the fuse for that " +
            "feed, then measure for battery voltage at the computer with the key off. Until it is fixed, the computer stores other " +
            "codes sooner than it should. The 2006 and 2007 Raider, which Dodge built, is different. There, the engine computer reports " +
            "a fault inside itself. Check its ignition fuses, its connector, and its grounds before you replace it, and have the new one " +
            "programmed to the truck.",
        cost = CostRange(lowUsd = 0, highUsd = 300),
    ),
    CodePlaybook(
        codes = codes("C161E"),
        causes = listOf(
            Cause("low all-wheel control fluid, from a leak", RepairKind.Other),
            Cause("a corroded or seized all-wheel control pump unit", RepairKind.Other),
            Cause("the pump relay, or the wiring to the pump", RepairKind.Wiring),
            AWC_COMPUTER,
        ),
        test = null,
        fix = "The pump for the active differentials could not make pressure. If the car has been in deep cold, clear any ice off the " +
            "pump and let the car sit above freezing for 4 hours, then try again. Check the fluid in the reservoir behind the right " +
            "trunk trim. Look at the pump and pipes for rust and leaks. Fix any pressure sensor or pump relay code first. If the " +
            "pump stays silent in a scan tool test with a good relay and wiring, the pump unit is replaced and bled.",
        cost = CostRange(lowUsd = 20, highUsd = 3000),
    ),
    CodePlaybook(
        codes = codes("C161D"),
        causes = listOf(
            Cause("a failed relay for the all-wheel control pump", RepairKind.Wiring),
            AWC_WIRING,
            AWC_COMPUTER,
        ),
        test = null,
        fix = "The circuit for the pump relay is open or shorted. Test the relay first, then its socket and wires. The pump itself is " +
            "not what this code names.",
        cost = CostRange(lowUsd = 20, highUsd = 500),
    ),
    CodePlaybook(
        codes = codes("C1611", "C1612", "C1625"),
        causes = listOf(
            Cause("the all-wheel control pressure sensor, on the pump unit", RepairKind.Other),
            AWC_WIRING,
            AWC_COMPUTER,
        ),
        test = null,
        fix = "The pressure sensor for the active differentials reads out of range. Check its connector and wires for corrosion, since " +
            "the pump unit sits where road salt reaches it. If the wiring is good, the sensor is at fault.",
        cost = CostRange(lowUsd = 20, highUsd = 3000),
    ),
    CodePlaybook(
        codes = codes("C161F", "C1621"),
        causes = listOf(
            Cause("very hard driving that made the system pause to protect its pump", RepairKind.Other),
        ),
        test = null,
        fix = "This is not a broken part. The all-wheel control system paused itself to protect the pump in severe driving. Stop, turn " +
            "the key off and on again, and it comes back.",
        cost = CostRange(lowUsd = 0, highUsd = 0),
    ),
    CodePlaybook(
        codes = codes("C100A", "C1015", "C1020", "C102B", "C1011", "C101C", "C1027", "C1032", "C1014", "C101F", "C102A", "C1035"),
        causes = listOf(
            Cause("the wheel speed sensor at the wheel the code names", RepairKind.Other),
            Cause("a damaged wire or connector at that wheel", RepairKind.Wiring),
            Cause("a damaged or dirty magnetic ring that the sensor reads", RepairKind.Other),
        ),
        test = null,
        fix = "Go to the wheel that the code names. Look for a broken wire, a loose connector, and metal dirt on the sensor. With a scan " +
            "tool, compare the four wheel speeds while you drive slowly, and see which one drops out. The brakes still work, but " +
            "the anti-lock and stability systems may be off, so leave more room.",
        cost = CostRange(lowUsd = 20, highUsd = 400),
    ),
    CodePlaybook(
        codes = codes("C1078"),
        causes = listOf(
            Cause("one tire with a different size or much more wear", RepairKind.Other),
            Cause("low pressure in a tire", RepairKind.Other),
        ),
        test = null,
        fix = "The wheels do not turn at matching speeds. Set all four tires to the pressure on the door sticker, and check that all " +
            "four are the same size and close in tread depth. Mismatched tires also wear out the all-wheel-drive parts.",
        cost = CostRange(lowUsd = 0, highUsd = 1000),
    ),
    CodePlaybook(
        codes = codes("C1000"),
        causes = listOf(
            Cause("a brake light switch out of adjustment or worn out", RepairKind.BrakeLightSwitch),
            Cause("a brake light fault or damaged wiring", RepairKind.Wiring),
        ),
        test = null,
        fix = "Have someone press the brake pedal and watch the brake lights. If they stay on or never light, the switch at the pedal " +
            "needs to be adjusted or replaced. Recalls fix it for free on some 2007 to 2009 Outlanders and 2013 Outlander Sports, so ask a " +
            "dealer to check the VIN first. Do not drive with brake lights that do not work.",
        cost = CostRange(lowUsd = 0, highUsd = 150),
    ),
    CodePlaybook(
        codes = codes("P1804", "P1805", "P1806", "P1807", "P180C", "P181B", "P181C", "P1862", "P1863", "P1864", "P1866", "P1867", "P1868"),
        causes = listOf(SST_COMPUTER),
        test = null,
        fix = "The factory manual points this code at the computer inside the twin-clutch mechatronic. Check the fluid, the battery, and " +
            "the transmission connector first, clear the code, and drive again. If it returns, the mechatronic is repaired or " +
            "replaced and taught. With P1804, P1805, P1806, P1807, P1866, or P1868 the clutches can stay open, so the car may not " +
            "move: stop somewhere safe.",
        cost = CostRange(lowUsd = 100, highUsd = 4000),
    ),
    CodePlaybook(
        codes = codes("P1857", "P1858", "P1876", "P1877", "P1878", "P1879", "P187A", "P187B", "P187C"),
        causes = listOf(
            SST_COMPUTER,
            Cause("a gear, fork, or shaft inside the transmission", RepairKind.TransmissionInternal),
        ),
        test = null,
        fix = "The twin-clutch transmission could not pick a gear, or two gears fought each other. Note which gears still work and " +
            "whether it happens cold or only hot, since that tells a gearbox shop where to look. Check the fluid first. With P1857 " +
            "or P1858 the clutches open and the car will not drive.",
        cost = CostRange(lowUsd = 100, highUsd = 5000),
    ),
    CodePlaybook(
        codes = codes("P1873", "P1874", "P185D"),
        causes = listOf(
            Cause("worn or damaged clutches in the twin-clutch transmission", RepairKind.TransmissionInternal),
            SST_COMPUTER,
        ),
        test = null,
        fix = "The twin-clutch transmission sees the wrong pressure at a clutch, or a clutch that will not open. Check for wrong, low, or " +
            "overdue fluid, then have a scan tool compare the clutch pressure asked for with the pressure made. Stop driving if the " +
            "car creeps or will not come out of gear at a stop.",
        cost = CostRange(lowUsd = 100, highUsd = 5000),
    ),
)
