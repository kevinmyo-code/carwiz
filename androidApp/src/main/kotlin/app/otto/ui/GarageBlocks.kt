package app.otto.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import app.otto.R
import app.otto.garage.SavedCar
import app.otto.garage.health
import app.otto.storage.CarPhoto
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

@Composable
fun GarageCarBlock(car: SavedCar, photo: CarPhoto?, selected: Boolean, onOpen: () -> Unit, onDelete: (() -> Unit)?, modifier: Modifier = Modifier) {
    val health = car.health()
    val tone = healthColor(health)
    val openLabel = stringResource(R.string.open_car, car.name)
    PickBlock(
        selected = selected,
        enabled = true,
        onPick = onOpen,
        modifier = modifier.semantics { contentDescription = openLabel },
        padding = PaddingValues(start = OttoSpace.block, top = OttoSpace.block, end = OttoSpace.near, bottom = OttoSpace.near),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.row)) {
            photo?.let { CarThumbnail(it) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
                CarNameLine(car.name, selected, enabled = true, Modifier.padding(end = OttoSpace.row))
                car.vin?.let { Text(it.value, style = OttoTheme.type.small, color = OttoTheme.colors.muted) }
                Row(Modifier.fillMaxWidth().heightIn(min = OttoSize.touch), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
                    healthIcon(health)?.let { Icon(it, contentDescription = null, modifier = Modifier.size(OttoSize.carHealthIcon), tint = tone) }
                    Text(healthWord(health), style = OttoTheme.type.label, color = tone)
                    Spacer(Modifier.weight(1f))
                    onDelete?.let { delete ->
                        IconButton(onClick = delete) {
                            Icon(OttoIcons.Delete, contentDescription = stringResource(R.string.delete_car, car.name), tint = OttoTheme.colors.muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnotherCarBlock(selected: Boolean, enabled: Boolean, onPick: () -> Unit, modifier: Modifier = Modifier) {
    PickBlock(selected, enabled, onPick, modifier, PaddingValues(OttoSpace.block)) {
        CarNameLine(stringResource(R.string.another_car), selected, enabled)
        Muted(stringResource(R.string.another_car_line))
    }
}

@Composable
private fun PickBlock(
    selected: Boolean,
    enabled: Boolean,
    onPick: () -> Unit,
    modifier: Modifier,
    padding: PaddingValues,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = OttoTheme.shapes.card
    val ring = if (selected) Modifier.border(OttoStroke.selectedRing, OttoTheme.colors.ink, shape) else Modifier
    Block(
        modifier.then(ring).clip(shape).clickable(enabled = enabled, role = Role.Button, onClick = onPick),
        padding = padding,
        spacing = OttoSpace.tight,
        content = content,
    )
}

@Composable
private fun CarNameLine(name: String, selected: Boolean, enabled: Boolean, modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near), itemVerticalAlignment = Alignment.CenterVertically, maxItemsInEachRow = tilesInARow()) {
        Text(
            name,
            Modifier.weight(1f, fill = false),
            style = OttoTheme.type.subtitle,
            color = if (enabled) OttoTheme.colors.ink else OttoTheme.colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) Chip(stringResource(R.string.selected_tag), ChipTone.Selected)
    }
}
