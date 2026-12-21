package app.otto.voice

import app.otto.model.LeakZone

internal class LengthwiseInlineBay(shape: EngineShape, pen: SketchPen) :
    EngineBay(shape, pen, SketchFrame(crosswise = false, x = 0.30, y = 0.335, width = 0.60, height = 0.66)) {
    private val turbo = shape.plan.turbo
    private val throttle = at(frame.at(shape.plenumMiddle, 0.0).x, if (turbo) 0.315 else 0.31)
    override val runnerValveAt = frame.at(shape.plenumMiddle, 0.5)

    override val spots = mapOf(
        LeakZone.AirIntakeBoot to listOf(at(0.19, 0.31)),
        LeakZone.ThrottleBody to listOf(throttle),
        LeakZone.IntakeManifoldGasket to listOf(frame.at(0.22, parts.along(1))),
        LeakZone.IntakeManifold to listOf(at(throttle.x, 0.43)),
        LeakZone.CrankcaseVent to listOf(at(0.52, 1.04), at(0.62, 1.04)),
        LeakZone.ValveCoverVent to listOf(coverVentAt),
        LeakZone.BrakeBoosterHose to listOf(at(0.19, 0.81)),
        LeakZone.EvapPurgeLine to listOf(at(0.17, 0.52)),
        LeakZone.SmallVacuumHoses to listOf(at(0.18, 0.64)),
        LeakZone.IntakeRunnerValve to listOf(runnerValveAt),
        LeakZone.OilFillerCap to listOf(oilCapAt),
        LeakZone.ChargePipe to listOf(at(0.22, 0.19), at(0.95, 0.40), at(0.95, 0.28)),
        LeakZone.Intercooler to listOf(at(0.84, INTERCOOLER_MIDDLE), at(0.55, INTERCOOLER_MIDDLE)),
    )

    override fun draw(zones: Set<LeakZone>) {
        if (turbo) pen.intercooler()
        engine(zones)
        if (LeakZone.EvapPurgeLine in zones) {
            pen.hose(listOf(at(0.31, 0.52), at(0.05, 0.52)))
            pen.purgeValve(at(0.17, 0.52), upright = false)
        }
        if (LeakZone.SmallVacuumHoses in zones) {
            smallHose(from = at(0.31, 0.62), bend = at(0.14, 0.62), end = at(0.14, 0.71))
            smallHose(from = at(0.31, 0.66), bend = at(0.22, 0.66), end = at(0.22, 0.73))
        }
        if (LeakZone.BrakeBoosterHose in zones) {
            pen.booster(at(0.11, 0.95), radius = 0.092)
            pen.hose(rounded(listOf(at(0.32, 0.81), at(0.11, 0.81), at(0.11, 0.88)), 0.05), 0.020)
        }
        if (LeakZone.CrankcaseVent in zones) {
            pen.hose(rounded(listOf(at(0.62, 0.985), at(0.62, 1.04), at(0.425, 1.04), at(0.425, 0.93), at(0.37, 0.93)), 0.04), 0.018)
        }
        if (turbo) turboPlumbing() else airIntake()
        pen.throttleBody(throttle)
    }

    private fun smallHose(from: SketchPoint, bend: SketchPoint, end: SketchPoint) {
        pen.hose(rounded(listOf(from, bend, end), 0.04), 0.010)
        pen.dot(end, 0.012, SketchTone.Muted)
    }

    private fun turboPlumbing() {
        pen.chargePipe(listOf(at(0.93, 0.56), at(0.95, 0.56), at(0.95, INTERCOOLER_MIDDLE), at(0.88, INTERCOOLER_MIDDLE)))
        pen.turbocharger(at(0.925, 0.62))
        pen.chargePipe(listOf(at(0.22, 0.135), at(0.22, 0.24), at(throttle.x, 0.24), at(throttle.x, 0.29)))
    }

    private fun airIntake() {
        pen.airBox(at(0.02, 0.10), at(0.25, 0.24))
        pen.intakeBoot(listOf(at(0.135, 0.235), at(0.135, 0.31), at(throttle.x - 0.03, 0.31)))
    }
}

internal class CrosswiseInlineBay(shape: EngineShape, pen: SketchPen) :
    EngineBay(shape, pen, SketchFrame(crosswise = true, x = 0.27, y = 0.125, width = 0.60, height = 0.62)) {
    private val intake = frame.at(shape.plenumMiddle, 0.0).y
    override val runnerValveAt = frame.at(shape.plenumMiddle, 0.35)

    override val spots = mapOf(
        LeakZone.AirIntakeBoot to listOf(at(0.095, 0.225)),
        LeakZone.ThrottleBody to listOf(at(THROTTLE_X, intake)),
        LeakZone.IntakeManifoldGasket to listOf(frame.at(0.255, parts.along(shape.rows - 1))),
        LeakZone.IntakeManifold to listOf(frame.at(shape.plenumMiddle, 0.6)),
        LeakZone.CrankcaseVent to listOf(at(0.60, 0.255)),
        LeakZone.ValveCoverVent to listOf(coverVentAt),
        LeakZone.BrakeBoosterHose to listOf(at(0.235, 0.60)),
        LeakZone.EvapPurgeLine to listOf(at(0.955, 0.42)),
        LeakZone.SmallVacuumHoses to listOf(at(0.75, 0.235)),
        LeakZone.IntakeRunnerValve to listOf(runnerValveAt),
        LeakZone.OilFillerCap to listOf(oilCapAt),
        LeakZone.ChargePipe to listOf(at(0.095, 0.225)),
        LeakZone.Intercooler to listOf(at(0.095, 0.32)),
    )

    override fun draw(zones: Set<LeakZone>) {
        engine(zones)
        if (LeakZone.EvapPurgeLine in zones) {
            pen.hose(rounded(listOf(at(0.86, intake), at(0.955, intake), at(0.955, 0.72)), 0.04))
            pen.purgeValve(at(0.955, 0.58), upright = true)
        }
        if (LeakZone.BrakeBoosterHose in zones) {
            pen.hose(rounded(listOf(at(0.30, intake + 0.02), at(0.235, intake + 0.06), at(0.235, 0.74), at(0.17, 0.74)), 0.04), 0.020)
            pen.booster(at(0.115, 0.755), radius = 0.085)
        }
        if (LeakZone.CrankcaseVent in zones) pen.hose(listOf(at(0.60, 0.20), at(0.60, 0.31)), 0.018)
        pen.airBox(at(0.0, 0.30), at(0.19, 0.50))
        pen.intakeBoot(listOf(at(0.095, 0.31), at(0.095, intake), at(0.19, intake)))
        pen.throttleBody(at(THROTTLE_X, intake))
    }

    private companion object {
        const val THROTTLE_X = 0.232
    }
}
