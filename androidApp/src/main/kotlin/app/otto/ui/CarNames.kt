package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.garage.SavedCar
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun CarNames(cars: List<SavedCar>, shown: HomeCar, notMine: HomeCar.Another?, onGo: (Route) -> Unit, onAddCar: (() -> Unit)?, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.your_cars)
    Row(
        modifier.horizontalScroll(rememberScrollState()).selectableGroup().semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OttoSpace.near),
    ) {
        cars.forEach { car ->
            CarName(car.name, picked = (shown as? HomeCar.Own)?.car?.id == car.id, onPick = { onGo(Route.Car(car.id)) })
        }
        notMine?.let { CarName(it.known?.shortName ?: stringResource(R.string.another_car), picked = shown is HomeCar.Another, onPick = { onGo(Route.Home) }) }
        IconButton(onClick = onAddCar ?: {}, enabled = onAddCar != null) {
            Icon(OttoIcons.Plus, contentDescription = stringResource(R.string.add_car_title), tint = if (onAddCar == null) OttoTheme.colors.muted else OttoTheme.colors.ink)
        }
    }
}

@Composable
private fun CarName(name: String, picked: Boolean, onPick: () -> Unit) {
    val place = remember { BringIntoViewRequester() }
    LaunchedEffect(picked) {
        if (picked) place.bringIntoView()
    }
    Box(
        Modifier
            .bringIntoViewRequester(place)
            .heightIn(min = OttoSize.carName)
            .clip(OttoTheme.shapes.button)
            .background(if (picked) OttoTheme.colors.ink else OttoTheme.colors.card)
            .selectable(selected = picked, role = Role.Tab, onClick = onPick)
            .padding(horizontal = OttoSize.carNameSides),
        contentAlignment = Alignment.Center,
    ) {
        Text(name, style = OttoTheme.type.heading, color = if (picked) OttoTheme.colors.onInk else OttoTheme.colors.ink, maxLines = 1)
    }
}
