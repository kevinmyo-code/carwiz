package app.otto.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import app.otto.R
import app.otto.garage.SavedCar
import app.otto.garage.criticalGaps
import app.otto.garage.health
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import kotlin.time.Clock

@Composable
fun GarageCarRow(car: SavedCar, selected: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    val health = car.health()
    val tone = healthColor(health)
    val openLabel = stringResource(R.string.open_car, car.name)
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = OttoStroke.rule, color = OttoTheme.colors.quiet)
        Row(Modifier.fillMaxWidth().heightIn(min = OttoSize.listRow), verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClick = onOpen)
                    .semantics { contentDescription = openLabel }
                    .padding(vertical = OttoSpace.row),
                verticalArrangement = Arrangement.spacedBy(OttoSpace.lines),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
                    Text(
                        car.name,
                        Modifier.weight(1f, fill = false),
                        style = OttoTheme.type.heading,
                        color = OttoTheme.colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (selected) Tag(stringResource(R.string.selected_tag), TagTone.Neutral)
                }
                car.vin?.let { Text(it.value, style = OttoTheme.type.label, color = OttoTheme.colors.muted) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
                    Lamp(tone)
                    Text(healthWord(health).uppercase(), style = OttoTheme.type.code, color = tone)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(OttoIcons.Delete, contentDescription = stringResource(R.string.delete_car, car.name), tint = OttoTheme.colors.muted)
            }
        }
        MissingDetailsMarker(car.criticalGaps(Clock.System.now()))
    }
}
