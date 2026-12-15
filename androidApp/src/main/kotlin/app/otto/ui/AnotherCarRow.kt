package app.otto.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

@Composable
fun AnotherCarRow(selected: Boolean, enabled: Boolean, onPick: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = OttoStroke.rule, color = OttoTheme.colors.quiet)
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = OttoSize.listRow)
                .clickable(enabled = enabled, role = Role.Button, onClick = onPick)
                .padding(vertical = OttoSpace.row),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.lines),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
                Text(stringResource(R.string.another_car), style = OttoTheme.type.heading, color = if (enabled) OttoTheme.colors.ink else OttoTheme.colors.muted)
                if (selected) Tag(stringResource(R.string.selected_tag), TagTone.Neutral)
            }
            Muted(stringResource(R.string.another_car_line))
        }
    }
}
