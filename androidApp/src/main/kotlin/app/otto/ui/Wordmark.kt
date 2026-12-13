package app.otto.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoTheme

@Composable
fun Wordmark(modifier: Modifier = Modifier) {
    Image(
        painterResource(R.drawable.otto_wordmark),
        contentDescription = stringResource(R.string.call_title),
        modifier = modifier.height(OttoSize.wordmark),
        colorFilter = ColorFilter.tint(OttoTheme.colors.ink),
    )
}
