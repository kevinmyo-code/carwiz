package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun HangUpPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val red = OttoTheme.colors.hangUp
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = OttoSize.hangUpPill)
            .background(OttoTheme.colors.onCall, OttoTheme.shapes.button)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OttoSpace.row, Alignment.CenterHorizontally),
    ) {
        Icon(OttoIcons.HangUp, contentDescription = null, modifier = Modifier.size(OttoSize.hangUpIcon), tint = red)
        Text(text, style = OttoTheme.type.subtitle, color = red)
    }
}
