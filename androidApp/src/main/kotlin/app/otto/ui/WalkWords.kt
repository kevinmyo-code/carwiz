package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.CarSide
import app.otto.garage.walk.CarWalk
import app.otto.garage.walk.WalkHint
import app.otto.garage.walk.WalkRing
import app.otto.garage.walk.WalkWay

internal val WalkRing.lap: Int get() = ordinal + 1

@StringRes
internal fun holdText(ring: WalkRing): Int = when (ring) {
    WalkRing.Low -> R.string.walk_hold_low
    WalkRing.Eye -> R.string.walk_hold_eye
    WalkRing.High -> R.string.walk_hold_high
}

@Composable
internal fun hintText(hint: WalkHint): String = when (hint) {
    WalkHint.SlowDown -> stringResource(R.string.walk_slow_down)
    WalkHint.TiltDown -> stringResource(R.string.walk_tilt_down)
    WalkHint.TiltUp -> stringResource(R.string.walk_tilt_up)
    WalkHint.KeepWalking -> stringResource(R.string.walk_keep_walking)
    is WalkHint.WalkToGap -> stringResource(
        when (hint.way) {
            WalkWay.Left -> R.string.walk_gap_left
            WalkWay.Right -> R.string.walk_gap_right
        },
        sideText(hint.side),
    )
}

@Composable
internal fun sideText(side: CarSide): String = stringResource(
    when (side) {
        CarSide.Front -> R.string.walk_side_front
        CarSide.Driver -> R.string.walk_side_driver
        CarSide.Back -> R.string.walk_side_back
        CarSide.Passenger -> R.string.walk_side_passenger
    },
)

@Composable
internal fun missingText(walk: CarWalk, ring: WalkRing): String {
    val sides = walk.missing(ring)
    return if (walk.slots(ring).isEmpty()) stringResource(R.string.walk_missing_whole_lap) else sides.map { sideText(it) }.joinToString()
}

@StringRes
internal fun lapName(ring: WalkRing): Int = when (ring) {
    WalkRing.Low -> R.string.walk_missing_low
    WalkRing.Eye -> R.string.walk_missing_eye
    WalkRing.High -> R.string.walk_missing_high
}
