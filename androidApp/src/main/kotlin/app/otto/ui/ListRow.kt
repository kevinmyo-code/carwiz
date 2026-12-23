package app.otto.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun ListRow(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    BlockRow(modifier.clickable(role = Role.Button, onClick = onClick), content = content)
}

@Composable
fun ShareScanRow(onOpen: () -> Unit) = OpenRow(stringResource(R.string.share_scan), stringResource(R.string.share_scan_line), onOpen)

@Composable
fun OpenRow(name: String, line: String, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    ListRow(onOpen, modifier) {
        NameAndLine(name, line, Modifier.weight(1f))
        Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
    }
}

@Composable
fun NamedRow(name: String, line: String, modifier: Modifier = Modifier) {
    BlockRow(modifier) { NameAndLine(name, line, Modifier.weight(1f)) }
}

@Composable
private fun NameAndLine(name: String, line: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
        Text(name, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        Muted(line)
    }
}
