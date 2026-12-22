package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch

internal const val CK_LANCER_MANUAL = "https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer"

internal val CK_LANCERS = listOf(
    CarMatch("Mitsubishi", setOf("Lancer", "Colt"), 1996..2001),
    CarMatch("Mitsubishi", setOf("Lancer CK", "Lancer CK2", "Lancer CK4", "Lancer CM", "Lancer GLXi"), 1996..2003),
)

internal val CLASSIC_LANCER_REPAIR_GUIDES = listOf(
    RepairGuide(
        id = "ck-lancer-flash-codes",
        title = "Read the engine codes without a scanner",
        cars = CK_LANCERS,
        signs = "The check engine light is on and an OBD-II adapter will not connect. Most of these cars speak Mitsubishi's own " +
            "protocol, not OBD-II, but the light itself can flash the codes.",
        difficulty = Difficulty.Easy,
        time = "10 minutes",
        tools = listOf("Short insulated jumper wire or paper clip", "Flashlight", "Pen and paper"),
        parts = emptyList(),
        steps = listOf(
            "Turn the ignition off. Find the 16-pin connector under the dash on the driver side.",
            "Pins 1 to 8 are the longer row, counted from the left. Join pin 1, the test pin, to pin 4 or pin 5, which are ground.",
            "Turn the ignition on, but do not start the engine. Watch the check engine light.",
            "Even half-second flashes that never stop mean no code is stored.",
            "For a code, count the long flashes first. Each is about one and a half seconds and counts as ten.",
            "Then count the short flashes. Each is half a second and counts as one. Two long and four short is code 24.",
            "Write each code down. There is a 3 second pause before the next, and the list repeats.",
            "Sensor codes: 11 oxygen sensor, 12 airflow, 13 intake air temperature, 14 throttle position, 21 coolant temperature, 25 barometric pressure, 32 manifold vacuum, 59 rear oxygen sensor.",
            "Running codes: 22 crank angle sensor, 23 cam position sensor, 24 vehicle speed, 31 knock sensor, 36 timing adjustment wire grounded, 41 injector, 44 ignition coil.",
            "Other codes: 54 immobilizer, 61 wire to the automatic transmission computer, 64 alternator signal.",
            "Turn the ignition off and remove the wire.",
            "To clear codes, disconnect the battery negative cable for 10 seconds or more. Then warm the engine and let it idle for about 15 minutes.",
        ),
        cautions = listOf(
            "Do not touch pin 16 with the wire. It has battery power all the time.",
            "Carburetor cars have no codes to read.",
            "Clearing the battery also clears the radio code and the learned idle.",
        ),
        source = "$CK_LANCER_MANUAL/00/9600p232.pdf",
    ),
    RepairGuide(
        id = "ck-lancer-throttle-body-cleaning",
        title = "Throttle body cleaning",
        cars = CK_LANCERS,
        signs = "A low, hunting, or rough idle, or stalling at a stop, on a fuel-injected car.",
        difficulty = Difficulty.Easy,
        time = "45 minutes",
        tools = listOf("Screwdriver or socket for the hose clamp", "Small plug or clean rag for the bypass hole", "10 millimeter wrench for the battery"),
        parts = listOf("Throttle body cleaner"),
        steps = listOf(
            "Warm the engine to at least 176 degrees Fahrenheit, then stop it.",
            "Take the intake hose off the throttle body.",
            "Find the small bypass hole in the mouth of the throttle body and plug it, so no cleaner gets in.",
            "Spray cleaner onto the throttle plate through the mouth and leave it for about 5 minutes.",
            "Start the engine, rev it a few times, and let it idle for about a minute. Hold the throttle open a little if it wants to stall.",
            "If dirt is still there, stop the engine and do the last two steps again.",
            "When it is clean, stop the engine and turn the ignition off. Unplug the bypass hole and refit the intake hose.",
            "Disconnect the battery negative cable for 10 seconds or more, then reconnect it.",
            "Start the engine and let it idle for about 10 minutes, so it learns its idle again.",
            "If the idle is still wrong, the basic idle speed needs adjusting.",
        ),
        cautions = listOf(
            "Work outdoors, with no flames near. The cleaner burns.",
            "Remove the plug from the bypass hole before you refit the hose. The engine will not idle with it in.",
        ),
        source = "$CK_LANCER_MANUAL/13/9613ap31.pdf",
    ),
)
