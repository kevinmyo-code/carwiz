package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import app.otto.R
import app.otto.garage.SavedCar
import app.otto.model.CarId
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

class CarPicks(
    val onPick: (CarId) -> Unit,
    val onAnotherCar: () -> Unit,
    val onAddCar: () -> Unit,
)

@Composable
fun CarPicker(cars: List<SavedCar>, home: HomeCar, locked: Boolean, picks: CarPicks, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val name = (home as? HomeCar.Another)?.known?.shortName ?: home.name() ?: stringResource(R.string.add_car_title)
    val label = stringResource(R.string.choose_car, name)
    Box(modifier) {
        Row(
            Modifier
                .heightIn(min = OttoSize.picker)
                .background(OttoTheme.colors.card, OttoTheme.shapes.button)
                .clickable(role = Role.Button) { open = true }
                .semantics { contentDescription = label }
                .padding(start = OttoSize.pickerStart, end = OttoSize.pickerEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(OttoSpace.near),
        ) {
            Text(name, Modifier.weight(1f, fill = false), style = OttoTheme.type.heading, color = OttoTheme.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(OttoIcons.ChevronDown, contentDescription = null, modifier = Modifier.size(OttoSize.pickerChevron), tint = OttoTheme.colors.ink)
        }
        Menu(expanded = open, onDismiss = { open = false }) {
            val pick = { action: () -> Unit ->
                open = false
                action()
            }
            cars.forEach { car ->
                PickRow(car.name, picked = (home as? HomeCar.Own)?.car?.id == car.id, enabled = !locked) { pick { picks.onPick(car.id) } }
            }
            PickRow(stringResource(R.string.another_car), picked = home is HomeCar.Another, enabled = !locked) { pick(picks.onAnotherCar) }
            MenuRule()
            MenuRow(stringResource(R.string.add_car_title), onClick = { pick(picks.onAddCar) }, enabled = !locked, mark = OttoIcons.Plus)
        }
    }
}

@Composable
private fun PickRow(text: String, picked: Boolean, enabled: Boolean, onClick: () -> Unit) {
    MenuRow(
        text,
        onClick = onClick,
        enabled = enabled,
        mark = if (picked) OttoIcons.Check else null,
        modifier = Modifier.semantics {
            role = Role.RadioButton
            selected = picked
        },
    )
}
