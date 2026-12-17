package app.otto.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.garage.SavedCar
import app.otto.model.CarId
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

class CarPicks(
    val onPick: (CarId) -> Unit,
    val onAnotherCar: () -> Unit,
    val onGarage: () -> Unit,
)

@Composable
fun CarPicker(cars: List<SavedCar>, home: HomeCar, locked: Boolean, picks: CarPicks, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val name = home.name() ?: stringResource(R.string.garage_title)
    val label = stringResource(R.string.choose_car, name)
    Box(modifier) {
        OutlinedButton(
            onClick = { open = true },
            modifier = Modifier.heightIn(min = OttoSize.switcher).semantics { contentDescription = label },
            shape = OttoTheme.shapes.button,
            border = BorderStroke(OttoStroke.control, OttoTheme.colors.line),
            contentPadding = PaddingValues(start = OttoSpace.gutter, end = OttoSpace.row),
        ) {
            Text(name, Modifier.weight(1f, fill = false), style = OttoTheme.type.strong, color = OttoTheme.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(OttoIcons.ChevronDown, contentDescription = null, modifier = Modifier.padding(start = OttoSpace.near).size(OttoSize.chevron), tint = OttoTheme.colors.ink)
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.widthIn(min = OttoSize.menuWidth),
            shape = OttoTheme.shapes.field,
            containerColor = OttoTheme.colors.card,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(OttoStroke.control, OttoTheme.colors.line),
        ) {
            val pick = { action: () -> Unit ->
                open = false
                action()
            }
            cars.forEach { car ->
                PickRow(car.name, picked = (home as? HomeCar.Own)?.car?.id == car.id, enabled = !locked) { pick { picks.onPick(car.id) } }
            }
            PickRow(stringResource(R.string.another_car), picked = home == HomeCar.Another, enabled = !locked) { pick(picks.onAnotherCar) }
            HorizontalDivider(thickness = OttoStroke.rule, color = OttoTheme.colors.quiet)
            DropdownMenuItem(
                text = { Text(stringResource(R.string.garage_title), style = OttoTheme.type.strong, color = OttoTheme.colors.ink) },
                onClick = { pick(picks.onGarage) },
                trailingIcon = { Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted) },
                modifier = Modifier.heightIn(min = OttoSize.menuRow),
            )
        }
    }
}

@Composable
private fun PickRow(text: String, picked: Boolean, enabled: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, style = OttoTheme.type.strong, color = if (enabled) OttoTheme.colors.ink else OttoTheme.colors.muted) },
        onClick = onClick,
        enabled = enabled,
        trailingIcon = if (picked) {
            { Icon(OttoIcons.Check, contentDescription = null, tint = OttoTheme.colors.ink) }
        } else {
            null
        },
        modifier = Modifier.heightIn(min = OttoSize.menuRow).semantics {
            role = Role.RadioButton
            selected = picked
        },
    )
}
