package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.garage.model3d.BuildFailure
import app.otto.garage.model3d.BuildRefusal
import app.otto.garage.model3d.BuildStop
import app.otto.garage.model3d.CarBuildProgress

@Composable
fun CarBuildStatus(progress: CarBuildProgress, modifier: Modifier = Modifier) = StatusBlock(
    StatusTone.Plain,
    stringResource(titleOf(progress)),
    modifier.semantics { liveRegion = LiveRegionMode.Polite },
    line = when (progress) {
        is CarBuildProgress.Sending -> stringResource(R.string.build_sending_line, progress.sent, progress.of)
        CarBuildProgress.Building -> stringResource(R.string.build_building_line)
        CarBuildProgress.Fetching, CarBuildProgress.Done -> null
        is CarBuildProgress.Stopped -> stringResource(reasonOf(progress.why))
    },
)

@StringRes
fun titleOf(progress: CarBuildProgress): Int = when (progress) {
    is CarBuildProgress.Sending -> R.string.build_sending
    CarBuildProgress.Building -> R.string.build_building
    CarBuildProgress.Fetching, CarBuildProgress.Done -> R.string.build_fetching
    is CarBuildProgress.Stopped -> R.string.build_stopped
}

val BuildStop.triesAgain: Boolean
    get() = when (this) {
        BuildStop.PhotosNotRead -> false
        BuildStop.NotSaved, is BuildStop.Refused -> true
        is BuildStop.Failed -> why == BuildFailure.BuilderBroke
    }

@StringRes
private fun reasonOf(stop: BuildStop): Int = when (stop) {
    BuildStop.PhotosNotRead -> R.string.build_photos_unreadable
    BuildStop.NotSaved -> R.string.build_not_saved
    is BuildStop.Refused -> when (stop.why) {
        BuildRefusal.AppCheck -> R.string.build_app_check
        BuildRefusal.OneAtATime -> R.string.build_one_at_a_time
        BuildRefusal.DailyLimit -> R.string.build_daily_limit
        BuildRefusal.EveryoneLimit -> R.string.build_everyone_limit
        BuildRefusal.NotSetUp -> R.string.build_not_set_up
        BuildRefusal.Over, BuildRefusal.Gone -> R.string.build_over
        BuildRefusal.NoAnswer -> R.string.build_no_answer
    }
    is BuildStop.Failed -> when (stop.why) {
        BuildFailure.PhotosUnreadable -> R.string.build_photos_unreadable
        BuildFailure.TooFewPhotosPlaced -> R.string.build_too_few_photos
        BuildFailure.NoCarFound -> R.string.build_no_car
        BuildFailure.CarNotSeparated -> R.string.build_not_separated
        BuildFailure.FrontNotKnown -> R.string.build_front
        BuildFailure.BuilderBroke -> R.string.build_broke
    }
}
