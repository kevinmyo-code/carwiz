package app.otto.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoSpace

@Composable
fun BackgroundRefusedNotice(modifier: Modifier = Modifier) {
    Banner(
        stringResource(R.string.background_refused),
        modifier.padding(horizontal = OttoSpace.gutter, vertical = OttoSpace.row),
        line = stringResource(R.string.background_refused_line),
    )
}
