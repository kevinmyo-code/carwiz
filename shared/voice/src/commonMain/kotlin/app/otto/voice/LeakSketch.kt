package app.otto.voice

import app.otto.model.EngineLayout
import app.otto.model.LeakZone

object LeakSketch {
    const val HEIGHT = 0.92
    const val PIN_RADIUS = 0.036

    fun of(map: LeakMap): Sketch {
        val drawing = when (map.layout.bank) {
            Bank.Inline -> inline(map.layout.cylinders) + if (map.turbo) inlineTurbo() else emptyList()
            Bank.Vee -> vee(map.layout.cylinders / 2) + if (map.turbo) veeTurbo() else emptyList()
        }
        return Sketch(HEIGHT, drawing + pins(map))
    }

    fun spotAt(zone: LeakZone, layout: EngineLayout, nth: Int): SketchPoint {
        val anchor = when (layout.bank) {
            Bank.Inline -> INLINE_SPOTS
            Bank.Vee -> VEE_SPOTS
        }.getValue(zone)
        return anchor.at + anchor.step * nth
    }

    private fun pins(map: LeakMap): List<SketchMark> = map.spots.mapIndexed { index, spot ->
        val nth = map.spots.take(index).count { it.zone == spot.zone }
        SketchMark.Pin(spotAt(spot.zone, map.layout, nth), PIN_RADIUS, index + 1)
    }

    private fun inline(cylinders: Int): List<SketchMark> = buildList {
        addAll(part(at(0.08, 0.10), at(0.28, 0.20), EDGE))
        addAll(part(at(0.72, 0.10), at(0.88, 0.18), EDGE))
        add(line(at(0.17, 0.20), at(0.17, 0.33), width = HOSE_WIDE, tone = SketchTone.Muted))
        add(ring(at(0.17, 0.37), 0.04, EDGE * 2, SketchTone.Muted))
        add(line(at(0.21, 0.37), at(0.26, 0.37), width = HOSE, tone = SketchTone.Muted))
        addAll(part(at(0.26, 0.32), at(0.76, 0.42), EDGE))
        add(SketchMark.Slab(at(0.47, 0.34), at(0.55, 0.40), 0.0, SketchTone.Muted))
        val across = spread(cylinders, 0.29, 0.73)
        across.forEach { x -> add(line(at(x, 0.42), at(x, 0.52), width = RUNNER, tone = SketchTone.Muted)) }
        addAll(part(at(0.22, 0.52), at(0.80, 0.78), EDGE))
        across.forEach { x -> add(ring(at(x, 0.63), 0.035, EDGE, SketchTone.Muted)) }
        add(ring(at(0.51, 0.735), 0.022, EDGE * 2, SketchTone.Muted))
        add(line(at(0.40, 0.32), at(0.40, 0.14), at(0.72, 0.14), width = HOSE, tone = SketchTone.Muted))
        add(line(at(0.62, 0.32), at(0.62, 0.26), at(0.68, 0.26), width = HOSE, tone = SketchTone.Muted))
        add(line(at(0.80, 0.58), at(0.84, 0.58), at(0.84, 0.39), at(0.76, 0.39), width = HOSE, tone = SketchTone.Muted))
        add(line(at(0.76, 0.34), at(0.89, 0.34), at(0.89, 0.645), width = HOSE, tone = SketchTone.Muted))
        add(ring(at(0.89, 0.70), 0.055, EDGE * 2, SketchTone.Muted))
    }

    private fun inlineTurbo(): List<SketchMark> = buildList {
        addAll(part(at(0.12, 0.01), at(0.88, 0.06), EDGE))
        add(ring(at(0.60, 0.86), 0.045, EDGE * 2, SketchTone.Muted))
        add(line(at(0.645, 0.86), at(0.96, 0.86), at(0.96, 0.035), at(0.88, 0.035), width = HOSE_WIDE, tone = SketchTone.Muted))
        add(line(at(0.12, 0.035), at(0.035, 0.035), at(0.035, 0.37), at(0.13, 0.37), width = HOSE_WIDE, tone = SketchTone.Muted))
    }

    private fun vee(perBank: Int): List<SketchMark> = buildList {
        addAll(part(at(0.08, 0.10), at(0.28, 0.20), EDGE))
        addAll(part(at(0.72, 0.10), at(0.88, 0.18), EDGE))
        add(line(at(0.28, 0.15), at(0.50, 0.15), at(0.50, 0.26), width = HOSE_WIDE, tone = SketchTone.Muted))
        add(ring(at(0.50, 0.30), 0.04, EDGE * 2, SketchTone.Muted))
        add(line(at(0.50, 0.34), at(0.50, 0.37), width = HOSE, tone = SketchTone.Muted))
        addAll(part(at(0.39, 0.37), at(0.61, 0.80), EDGE))
        add(SketchMark.Slab(at(0.46, 0.70), at(0.54, 0.77), 0.0, SketchTone.Muted))
        addAll(part(at(0.15, 0.36), at(0.35, 0.82), EDGE))
        addAll(part(at(0.65, 0.36), at(0.85, 0.82), EDGE))
        spread(perBank, 0.44, 0.68).forEach { y ->
            add(ring(at(0.25, y), 0.033, EDGE, SketchTone.Muted))
            add(ring(at(0.75, y), 0.033, EDGE, SketchTone.Muted))
            add(line(at(0.35, y), at(0.39, y), width = RUNNER, tone = SketchTone.Muted))
            add(line(at(0.61, y), at(0.65, y), width = RUNNER, tone = SketchTone.Muted))
        }
        add(ring(at(0.75, 0.775), 0.022, EDGE * 2, SketchTone.Muted))
        add(line(at(0.72, 0.14), at(0.58, 0.14), at(0.58, 0.37), width = HOSE, tone = SketchTone.Muted))
        add(line(at(0.42, 0.37), at(0.42, 0.33), at(0.36, 0.33), width = HOSE, tone = SketchTone.Muted))
        add(line(at(0.75, 0.82), at(0.75, 0.88), at(0.56, 0.88), at(0.56, 0.80), width = HOSE, tone = SketchTone.Muted))
        add(line(at(0.44, 0.80), at(0.44, 0.88), at(0.29, 0.88), width = HOSE, tone = SketchTone.Muted))
        add(ring(at(0.25, 0.88), 0.04, EDGE * 2, SketchTone.Muted))
    }

    private fun veeTurbo(): List<SketchMark> = buildList {
        addAll(part(at(0.12, 0.01), at(0.88, 0.06), EDGE))
        add(ring(at(0.06, 0.62), 0.04, EDGE * 2, SketchTone.Muted))
        add(ring(at(0.94, 0.62), 0.04, EDGE * 2, SketchTone.Muted))
        add(line(at(0.06, 0.58), at(0.06, 0.22), at(0.035, 0.22), at(0.035, 0.035), at(0.12, 0.035), width = HOSE_WIDE, tone = SketchTone.Muted))
        add(line(at(0.94, 0.58), at(0.94, 0.035), at(0.88, 0.035), width = HOSE_WIDE, tone = SketchTone.Muted))
    }

    private fun spread(count: Int, from: Double, to: Double): List<Double> = (0 until count).map { from + (to - from) * it / (count - 1) }

    private enum class Bank { Inline, Vee }

    private val EngineLayout.bank: Bank
        get() = when (this) {
            EngineLayout.Inline4, EngineLayout.Inline6 -> Bank.Inline
            EngineLayout.V6, EngineLayout.V8 -> Bank.Vee
        }

    private val EngineLayout.cylinders: Int
        get() = when (this) {
            EngineLayout.Inline4 -> 4
            EngineLayout.Inline6, EngineLayout.V6 -> 6
            EngineLayout.V8 -> 8
        }

    private class Anchor(val at: SketchPoint, val step: SketchPoint)

    private const val EDGE = 0.008
    private const val HOSE = 0.012
    private const val HOSE_WIDE = 0.03
    private const val RUNNER = 0.022
    private const val NEXT = 0.085

    private val INLINE_SPOTS = mapOf(
        LeakZone.AirIntakeBoot to Anchor(at(0.17, 0.265), at(0.0, NEXT)),
        LeakZone.ThrottleBody to Anchor(at(0.17, 0.37), at(0.0, NEXT)),
        LeakZone.IntakeManifoldGasket to Anchor(at(0.35, 0.47), at(NEXT * 1.4, 0.0)),
        LeakZone.CrankcaseVent to Anchor(at(0.84, 0.48), at(0.0, NEXT)),
        LeakZone.BrakeBoosterHose to Anchor(at(0.89, 0.42), at(0.0, NEXT)),
        LeakZone.EvapPurgeLine to Anchor(at(0.56, 0.14), at(NEXT, 0.0)),
        LeakZone.SmallVacuumHoses to Anchor(at(0.68, 0.26), at(NEXT, 0.0)),
        LeakZone.IntakeRunnerValve to Anchor(at(0.51, 0.37), at(NEXT, 0.0)),
        LeakZone.OilFillerCap to Anchor(at(0.51, 0.735), at(NEXT, 0.0)),
        LeakZone.ChargePipe to Anchor(at(0.96, 0.22), at(0.0, NEXT * 2)),
    )

    private val VEE_SPOTS = mapOf(
        LeakZone.AirIntakeBoot to Anchor(at(0.39, 0.15), at(NEXT, 0.0)),
        LeakZone.ThrottleBody to Anchor(at(0.50, 0.30), at(NEXT, 0.0)),
        LeakZone.IntakeManifoldGasket to Anchor(at(0.50, 0.47), at(0.0, NEXT)),
        LeakZone.CrankcaseVent to Anchor(at(0.66, 0.88), at(0.0, -NEXT)),
        LeakZone.BrakeBoosterHose to Anchor(at(0.36, 0.88), at(-NEXT, 0.0)),
        LeakZone.EvapPurgeLine to Anchor(at(0.65, 0.14), at(0.0, NEXT)),
        LeakZone.SmallVacuumHoses to Anchor(at(0.36, 0.33), at(-NEXT, 0.0)),
        LeakZone.IntakeRunnerValve to Anchor(at(0.50, 0.735), at(0.0, -NEXT)),
        LeakZone.OilFillerCap to Anchor(at(0.75, 0.775), at(0.0, -NEXT)),
        LeakZone.ChargePipe to Anchor(at(0.94, 0.20), at(0.0, NEXT * 1.6)),
    )
}
