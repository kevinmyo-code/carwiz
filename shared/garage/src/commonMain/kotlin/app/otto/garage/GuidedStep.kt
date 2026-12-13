package app.otto.garage

import app.otto.model.CarId

sealed interface GuidedStep {
    data class FirstRead(val adapter: NearbyAdapter, val codes: List<ActiveCode>, val car: CarId) : GuidedStep

    data class NeedsName(val adapter: NearbyAdapter?, val codes: List<ActiveCode>?) : GuidedStep

    data class CodesNotRead(val adapter: NearbyAdapter) : GuidedStep

    data class NoneLikely(val seen: Int) : GuidedStep

    data class Stopped(val problem: ScanProblem) : GuidedStep

    data class CutShort(val by: SearchCut) : GuidedStep

    data class StillTrying(val stage: GuidedStage) : GuidedStep
}

enum class GuidedStage { Searching, Reading }
