package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

@Composable
fun BackgroundRefusedNotice(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.background_refused),
        modifier = modifier
            .fillMaxWidth()
            .background(OttoTheme.colors.card, OttoTheme.shapes.banner)
            .border(OttoStroke.control, OttoTheme.colors.line, OttoTheme.shapes.banner)
            .padding(OttoSpace.gutter),
        style = OttoTheme.type.small,
        color = OttoTheme.colors.ink,
    )
}
