package app.otto.garage.playbook

internal const val TYPICAL_IDLE_FROM_RPM = 500
internal const val TYPICAL_IDLE_TO_RPM = 1_100
private const val BOTTOM = "$TYPICAL_IDLE_FROM_RPM rpm"
private const val TOP = "$TYPICAL_IDLE_TO_RPM rpm"
private const val TYPICAL = "a typical warm idle of $TYPICAL_IDLE_FROM_RPM to $TOP"
private const val NO_TARGET =
    "The app cannot read the engine computer's own idle target, which differs by car, and the code can set when the idle " +
        "is only about 100 rpm off that target."

enum class IdleSpeedFinding(override val said: String) : Finding {
    HighAndLean(
        "the warm idle runs above $TOP, the top of $TYPICAL, and the engine runs lean at idle: a vacuum leak " +
            "most likely, since air that leaks in past the throttle raises the idle. Listen for a hiss, check the intake and PCV " +
            "hoses, or ask a shop for a smoke test.",
    ),
    High(
        "the warm idle runs above $TOP, the top of $TYPICAL, and the fuel trims do not point to a vacuum leak. " +
            "Make sure the A/C and headlights were off, since the engine computer raises the idle for them. Then carbon in the " +
            "throttle body, or a sticking idle air control valve on a car that has one, is likely. A weak alternator, or a coolant temperature sensor " +
            "that reads cold, can also hold the idle up.",
    ),
    Low(
        "the warm idle runs below $BOTTOM, the bottom of $TYPICAL. The common causes are carbon in the throttle body or " +
            "its idle air passages and a vacuum leak, then a sticking idle air control valve or a clogged air filter. " +
            "Some large engines idle near this by design, so check the owner's manual.",
    ),
    TypicalButLean(
        "the warm idle sits within $TYPICAL right now, but the engine runs lean at idle: a vacuum leak is likely, and " +
            "it can upset the idle control. Listen for a hiss, check the intake and PCV hoses, or ask a shop for a smoke test. $NO_TARGET",
    ),
    Typical(
        "the warm idle sits within $TYPICAL right now, and the fuel trims do not point to a vacuum leak. $NO_TARGET " +
            "So this does not clear the code. The fault may come and go: watch whether the idle dips, surges or stalls when the " +
            "A/C turns on.",
    ),
}

internal data class IdleRead(val rpm: Double, val lean: Boolean)

private class IdleSpeedRow(val finding: IdleSpeedFinding, val matches: (IdleRead) -> Boolean)

private val IDLE_SPEED_TABLE = listOf(
    IdleSpeedRow(IdleSpeedFinding.HighAndLean) { it.rpm > TYPICAL_IDLE_TO_RPM && it.lean },
    IdleSpeedRow(IdleSpeedFinding.High) { it.rpm > TYPICAL_IDLE_TO_RPM },
    IdleSpeedRow(IdleSpeedFinding.Low) { it.rpm < TYPICAL_IDLE_FROM_RPM },
    IdleSpeedRow(IdleSpeedFinding.TypicalButLean) { it.lean },
    IdleSpeedRow(IdleSpeedFinding.Typical) { true },
)

internal fun idleSpeedFinding(read: IdleRead): IdleSpeedFinding = IDLE_SPEED_TABLE.first { it.matches(read) }.finding
