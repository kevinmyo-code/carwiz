package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.theme.OttoTheme

@Composable
fun CallBar(onReturn: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.call_bar),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(OttoTheme.colors.ink)
            .clickable(role = Role.Button, onClick = onReturn)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        style = OttoTheme.type.strong,
        color = OttoTheme.colors.onInk,
    )
}
