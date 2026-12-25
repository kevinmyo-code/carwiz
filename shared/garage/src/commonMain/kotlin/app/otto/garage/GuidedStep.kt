package app.otto.garage

import app.otto.model.CarId

sealed interface GuidedStep {
    data class FirstRead(val adapter: NearbyAdapter, val codes: List<ActiveCode>, val car: CarId, val switchedCar: Boolean = false) : GuidedStep

    data class NeedsName(val adapter: NearbyAdapter?, val codes: List<ActiveCode>?, val found: AdapterPlace.UnknownCar? = null) : GuidedStep

    data class OwnCar(val adapter: NearbyAdapter, val car: CarId, val codes: List<ActiveCode>?) : GuidedStep

    data class LastInOwnCar(val car: CarId) : GuidedStep

    data class Looked(val adapter: NearbyAdapter, val scan: Scan, val decode: VinDecode?) : GuidedStep

    data class CodesNotRead(val adapter: NearbyAdapter) : GuidedStep

    data class NoneLikely(val seen: Int) : GuidedStep

    data class Stopped(val problem: ScanProblem) : GuidedStep

    data class CutShort(val by: SearchCut) : GuidedStep

    data class StillTrying(val stage: GuidedStage) : GuidedStep
}

enum class GuidedStage { Searching, Reading }
