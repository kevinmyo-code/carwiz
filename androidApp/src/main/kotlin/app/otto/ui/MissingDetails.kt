package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun MissingDetailsMarker(gaps: List<CriticalGap>, modifier: Modifier = Modifier) {
    if (gaps.isEmpty()) return
    Row(
        modifier.fillMaxWidth().heightIn(min = OttoSize.marker),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OttoSpace.row),
    ) {
        Tag(stringResource(R.string.missing_tag), TagTone.Neutral)
        Text(
            gaps.map { stringResource(gapWord(it)) }.joinToString().replaceFirstChar { it.titlecase() },
            modifier = Modifier.weight(1f),
            style = OttoTheme.type.small,
            color = OttoTheme.colors.muted,
        )
    }
}

@StringRes
fun gapWord(gap: CriticalGap): Int = when (gap) {
    is CriticalGap.StaleOdometer -> R.string.gap_stale_odometer
    is CriticalGap.Missing -> when (gap.detail) {
        CriticalDetail.Make -> R.string.gap_make
        CriticalDetail.Model -> R.string.gap_model
        CriticalDetail.Year -> R.string.gap_year
        CriticalDetail.Engine -> R.string.gap_engine
        CriticalDetail.Fuel -> R.string.gap_fuel
        CriticalDetail.Odometer -> R.string.gap_odometer
    }
}
