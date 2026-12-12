package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.theme.OttoTheme

@Composable
fun BackgroundRefusedNotice(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.background_refused),
        modifier = modifier
            .fillMaxWidth()
            .background(OttoTheme.colors.warning)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        style = OttoTheme.type.small,
        color = OttoTheme.colors.onWarning,
    )
}
