package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.otto.model.Miles
import app.otto.model.Units
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
internal fun LogRow(day: String, name: String, mileage: Miles?, units: Units, onOpen: (() -> Unit)? = null) {
    if (onOpen == null) {
        BlockRow(horizontalArrangement = Arrangement.SpaceBetween) { LogLines(day, name, mileage, units) }
    } else {
        ListRow(onOpen) {
            LogLines(day, name, mileage, units)
            Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
        }
    }
}

@Composable
private fun RowScope.LogLines(day: String, name: String, mileage: Miles?, units: Units) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
        Text(day, style = OttoTheme.type.label, color = OttoTheme.colors.muted)
        Text(name, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
    }
    mileage?.let { Text(distanceText(it, units), style = OttoTheme.type.code, color = OttoTheme.colors.ink) }
}
