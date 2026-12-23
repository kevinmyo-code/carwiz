package app.otto.garage.model3d

sealed interface CarBuildProgress {
    data class Sending(val sent: Int, val of: Int) : CarBuildProgress

    data object Building : CarBuildProgress

    data object Fetching : CarBuildProgress

    data object Done : CarBuildProgress

    data class Stopped(val why: BuildStop) : CarBuildProgress
}

sealed interface BuildStop {
    data class Failed(val why: BuildFailure) : BuildStop

    data class Refused(val why: BuildRefusal) : BuildStop

    data object PhotosNotRead : BuildStop

    data object NotSaved : BuildStop
}

val BuildStop.triesAgain: Boolean
    get() = when (this) {
        BuildStop.PhotosNotRead -> false
        BuildStop.NotSaved, is BuildStop.Refused -> true
        is BuildStop.Failed -> why == BuildFailure.BuilderBroke
    }

val CarBuildProgress.needsNewPhotos: Boolean get() = this is CarBuildProgress.Stopped && !why.triesAgain
