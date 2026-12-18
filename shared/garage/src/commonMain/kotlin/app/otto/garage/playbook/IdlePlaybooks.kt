package app.otto.garage.playbook

private const val ELECTRONIC_THROTTLE =
    "Most newer cars have an electronic throttle and no separate idle air control valve: the throttle body sets the idle " +
        "itself, so the part to clean or replace is the throttle body."

private const val RELEARN =
    "After cleaning or replacing the throttle body or the valve, or after the battery was disconnected, many cars need an " +
        "idle relearn, which the owner's manual or a shop can do."

private const val CLEAN_AND_LOOK =
    "Look for a vacuum leak first: listen for a hiss at idle, and check the intake and PCV hoses, or ask a shop for a smoke " +
        "test. Then clean the carbon out of the throttle body and its idle air passages with throttle body cleaner."

private val IDLE_CONTROL_COST = CostRange(lowUsd = 80, highUsd = 710)

internal val IDLE_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0505"),
        causes = listOf(
            "a vacuum leak, such as a cracked intake or PCV hose",
            "carbon in the throttle body or its idle air passages",
            "a sticking or failed idle air control valve, or on most newer cars, the electronic throttle body",
            "a damaged wire, or a loose or corroded connector, at the valve or the throttle body",
            "an idle relearn still needed after the battery was disconnected",
            "rarely, the engine computer",
        ),
        test = IdleSpeed,
        fix = "$CLEAN_AND_LOOK $ELECTRONIC_THROTTLE $RELEARN",
        cost = IDLE_CONTROL_COST,
    ),
    CodePlaybook(
        codes = codes("P0506"),
        causes = listOf(
            "carbon in the throttle body or its idle air passages",
            "a vacuum leak, or a stuck PCV valve",
            "a sticking idle air control valve, or on most newer cars, the electronic throttle body",
            "a clogged air filter or a collapsed intake duct",
            "a faulty power steering pressure switch",
            "rarely, the engine computer",
        ),
        test = IdleSpeed,
        fix = "$CLEAN_AND_LOOK Check the air filter. $ELECTRONIC_THROTTLE $RELEARN",
        cost = IDLE_CONTROL_COST,
    ),
    CodePlaybook(
        codes = codes("P0507"),
        causes = listOf(
            "a vacuum leak, such as a cracked intake, PCV or EVAP hose",
            "a sticking idle air control valve, or carbon in the throttle body",
            "on most newer cars, the electronic throttle body or its motor",
            "a coolant temperature sensor that reads cold, so the engine computer holds a fast idle",
            "a weak alternator or charging fault, which makes the engine computer raise the idle",
            "a faulty power steering pressure switch",
        ),
        test = IdleSpeed,
        fix = "$CLEAN_AND_LOOK If the idle stays high, a shop tests the charging system and the coolant temperature sensor. " +
            "$ELECTRONIC_THROTTLE $RELEARN",
        cost = IDLE_CONTROL_COST,
    ),
    CodePlaybook(
        codes = codes("P0508", "P0509"),
        causes = listOf(
            "carbon in the throttle bore that makes the idle air control valve work too hard",
            "a damaged wire, or a loose or corroded connector, at the idle air control valve",
            "a failed idle air control valve",
            "a vacuum leak",
            "rarely, the engine computer",
        ),
        test = null,
        fix = "Clean the throttle bore with throttle body cleaner first, since shops often replace the valve when carbon was the " +
            "cause. Then check the valve's connector and wiring, and replace the valve only once they check out. These codes " +
            "come from a separate idle air control valve, which mostly older cars have. Generic OBD gives no live value for " +
            "the valve's circuit, so the app has no live test for these codes. $RELEARN",
        cost = CostRange(lowUsd = 100, highUsd = 630),
    ),
)
