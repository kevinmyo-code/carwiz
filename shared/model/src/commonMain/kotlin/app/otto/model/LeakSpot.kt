package app.otto.model

data class LeakSpot(val name: String, val zone: LeakZone, val check: String)

enum class LeakZone {
    AirIntakeBoot,
    ThrottleBody,
    IntakeManifoldGasket,
    CrankcaseVent,
    ValveCoverVent,
    BrakeBoosterHose,
    EvapPurgeLine,
    SmallVacuumHoses,
    IntakeRunnerValve,
    OilFillerCap,
    ChargePipe,
    Intercooler,
}
