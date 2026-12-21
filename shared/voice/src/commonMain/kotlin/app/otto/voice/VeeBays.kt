package app.otto.voice

import app.otto.model.LeakZone

internal class LengthwiseVeeBay(shape: EngineShape, pen: SketchPen) :
    EngineBay(shape, pen, SketchFrame(crosswise = false, x = 0.10, y = 0.335, width = 0.80, height = 0.58)) {
    private val rear = frame.at(0.0, 1.0).y
    private val throttle = at(0.5, 0.275)
    override val runnerValveAt = at(0.5, rear - 0.10)

    override val spots = mapOf(
        LeakZone.AirIntakeBoot to listOf(at(0.40, 0.15)),
        LeakZone.ThrottleBody to listOf(throttle),
        LeakZone.IntakeManifoldGasket to listOf(frame.at(0.5875, parts.along(0))),
        LeakZone.IntakeManifold to listOf(frame.at(shape.plenumMiddle, 0.42)),
        LeakZone.CrankcaseVent to listOf(at(0.38, 0.955)),
        LeakZone.ValveCoverVent to listOf(coverVentAt),
        LeakZone.BrakeBoosterHose to listOf(at(0.36, 1.03)),
        LeakZone.EvapPurgeLine to listOf(at(0.80, 0.19)),
        LeakZone.SmallVacuumHoses to listOf(at(0.66, 0.955)),
        LeakZone.IntakeRunnerValve to listOf(runnerValveAt),
        LeakZone.OilFillerCap to listOf(oilCapAt),
        LeakZone.ChargePipe to listOf(at(0.95, 0.36), at(0.05, 0.36), at(0.5, 0.18)),
        LeakZone.Intercooler to listOf(at(0.84, INTERCOOLER_MIDDLE), at(0.30, INTERCOOLER_MIDDLE)),
    )

    override fun draw(zones: Set<LeakZone>) {
        if (shape.plan.turbo) pen.intercooler()
        engine(zones)
        if (LeakZone.CrankcaseVent in zones) {
            pen.hose(rounded(listOf(at(0.455, rear - 0.02), at(0.455, 0.955), at(0.29, 0.955), at(0.29, rear - 0.02)), 0.04), 0.018)
        }
        if (LeakZone.BrakeBoosterHose in zones) {
            pen.hose(rounded(listOf(at(0.50, rear - 0.02), at(0.50, 1.03), at(0.16, 1.03)), 0.04), 0.020)
            pen.booster(at(0.10, 0.995), radius = 0.085)
        }
        if (LeakZone.EvapPurgeLine in zones) {
            pen.hose(rounded(listOf(at(0.545, 0.36), at(0.545, 0.27), at(0.70, 0.27), at(0.70, 0.19), at(0.97, 0.19)), 0.04))
            pen.purgeValve(at(0.90, 0.19), upright = false)
        }
        if (LeakZone.SmallVacuumHoses in zones) {
            pen.hose(rounded(listOf(at(0.545, rear - 0.02), at(0.545, 0.955), at(0.72, 0.955)), 0.04), 0.010)
            pen.dot(at(0.725, 0.955), 0.012, SketchTone.Muted)
        }
        if (shape.plan.turbo) turboPlumbing() else airIntake()
        pen.throttleBody(throttle)
    }

    private fun turboPlumbing() {
        listOf(0.05 to 0.12, 0.95 to 0.88).forEach { (side, cooler) ->
            pen.chargePipe(listOf(at(side, 0.58), at(side, INTERCOOLER_MIDDLE), at(cooler, INTERCOOLER_MIDDLE)))
            pen.turbocharger(at(if (side < 0.5) 0.055 else 0.945, 0.62))
        }
        pen.chargePipe(listOf(at(0.5, 0.14), at(0.5, 0.22)), 0.05)
    }

    private fun airIntake() {
        pen.airBox(at(0.02, 0.085), at(0.27, 0.215))
        pen.intakeBoot(listOf(at(0.27, 0.15), at(0.5, 0.15), at(0.5, 0.22)))
    }
}

internal class CrosswiseVeeBay(shape: EngineShape, pen: SketchPen) :
    EngineBay(shape, pen, SketchFrame(crosswise = true, x = 0.26, y = if (shape.plan.turbo) 0.15 else 0.075, width = 0.62, height = 0.74)) {
    private val intake = frame.at(shape.plenumMiddle, 0.0).y
    private val vent = at(frame.at(0.0, betweenRows(1)).x, frame.at(0.41, 0.0).y)
    override val runnerValveAt = frame.at(shape.plenumMiddle, 0.7)

    override val spots = mapOf(
        LeakZone.AirIntakeBoot to listOf(at(0.095, 0.37)),
        LeakZone.ThrottleBody to listOf(at(THROTTLE_X, intake)),
        LeakZone.IntakeManifoldGasket to listOf(frame.at(0.5875, parts.along(shape.rows - 1))),
        LeakZone.IntakeManifold to listOf(frame.at(shape.plenumMiddle, 0.62)),
        LeakZone.CrankcaseVent to listOf(vent),
        LeakZone.ValveCoverVent to listOf(coverVentAt),
        LeakZone.BrakeBoosterHose to listOf(at(0.235, 0.72)),
        LeakZone.EvapPurgeLine to listOf(at(0.955, 0.74)),
        LeakZone.SmallVacuumHoses to listOf(at(SMALL_HOSE_X, frame.at(0.36, 0.0).y)),
        LeakZone.IntakeRunnerValve to listOf(runnerValveAt),
        LeakZone.OilFillerCap to listOf(oilCapAt),
        LeakZone.ChargePipe to listOf(at(CHARGE_PIPE_X, 0.35), at(CHARGE_PIPE_X, 0.26), at(CHARGE_PIPE_X, 0.44)),
        LeakZone.Intercooler to listOf(at(0.24, INTERCOOLER_MIDDLE), at(0.60, INTERCOOLER_MIDDLE)),
    )

    override fun draw(zones: Set<LeakZone>) {
        if (shape.plan.turbo) pen.intercooler()
        engine(zones)
        if (LeakZone.EvapPurgeLine in zones) {
            pen.hose(rounded(listOf(at(0.86, intake), at(0.955, intake), at(0.955, 0.86)), 0.04))
            pen.purgeValve(at(0.955, 0.62), upright = true)
        }
        if (LeakZone.BrakeBoosterHose in zones) {
            pen.hose(rounded(listOf(at(0.30, intake + 0.02), at(0.235, intake + 0.06), at(0.235, 0.87), at(0.18, 0.87)), 0.04), 0.020)
            pen.booster(at(0.115, 0.875), radius = 0.085)
        }
        if (LeakZone.SmallVacuumHoses in zones) pen.hose(listOf(at(SMALL_HOSE_X, frame.at(0.32, 0.0).y), at(SMALL_HOSE_X, frame.at(0.46, 0.0).y)), 0.010)
        if (LeakZone.CrankcaseVent in zones) pen.hose(listOf(at(vent.x, frame.at(0.36, 0.0).y), at(vent.x, frame.at(0.46, 0.0).y)), 0.018)
        if (shape.plan.turbo) {
            pen.chargePipe(listOf(at(CHARGE_PIPE_X, 0.12), at(CHARGE_PIPE_X, intake), at(0.19, intake)))
        } else {
            pen.airBox(at(0.0, 0.11), at(0.19, 0.31))
            pen.intakeBoot(listOf(at(0.095, 0.30), at(0.095, intake), at(0.19, intake)))
        }
        pen.throttleBody(at(THROTTLE_X, intake))
    }

    private companion object {
        const val THROTTLE_X = 0.232
        const val CHARGE_PIPE_X = 0.13
        const val SMALL_HOSE_X = 0.75
    }
}
