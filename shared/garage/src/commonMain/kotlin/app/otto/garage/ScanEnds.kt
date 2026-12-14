package app.otto.garage

import app.otto.model.CarId

sealed interface SearchEnd {
    data class Picked(val adapter: NearbyAdapter) : SearchEnd

    data class Seen(val adapters: List<NearbyAdapter>) : SearchEnd

    data class Failed(val problem: ScanProblem) : SearchEnd

    data class CutShort(val by: SearchCut) : SearchEnd
}

enum class SearchCut { NewSearch, Read, Dismissed }

sealed interface ReadEnd {
    data class Filed(val car: CarId, val scan: Scan) : ReadEnd

    data class Unfiled(val scan: Scan) : ReadEnd

    data class Looked(val scan: Scan, val decode: VinDecode?) : ReadEnd

    data class Failed(val problem: ScanProblem) : ReadEnd
}
