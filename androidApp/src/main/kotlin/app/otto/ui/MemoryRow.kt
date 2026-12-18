package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun MemoryRow(text: String, label: String?, onForget: () -> Unit, modifier: Modifier = Modifier) {
    BlockRow(modifier) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
            label?.let { Text(it, style = OttoTheme.type.label, color = OttoTheme.colors.muted) }
            Text(text, style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
        }
        IconButton(onClick = onForget) {
            Icon(OttoIcons.Delete, contentDescription = stringResource(R.string.memory_forget_item, text), tint = OttoTheme.colors.muted)
        }
    }
}
