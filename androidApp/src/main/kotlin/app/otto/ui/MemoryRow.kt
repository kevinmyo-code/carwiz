package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

@Composable
fun MemoryRow(text: String, label: String?, onForget: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = OttoSpace.gutter)) {
        HorizontalDivider(thickness = OttoStroke.rule, color = OttoTheme.colors.quiet)
        Row(
            Modifier.fillMaxWidth().heightIn(min = OttoSize.switchRow).padding(vertical = OttoSpace.near),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(OttoSpace.row),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
                label?.let { Text(it.uppercase(), style = OttoTheme.type.label, color = OttoTheme.colors.muted) }
                Text(text, style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
            }
            IconButton(onClick = onForget) {
                Icon(OttoIcons.Delete, contentDescription = stringResource(R.string.memory_forget_item, text), tint = OttoTheme.colors.muted)
            }
        }
    }
}
