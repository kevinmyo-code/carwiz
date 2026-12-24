package app.otto.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.SavedCar
import app.otto.garage.hasMistyped
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.theme.OttoTheme

@Composable
fun NewCarSheet(vin: Vin?, couldBe: List<SavedCar>, onClaim: (CarId) -> Unit, onAdd: (String) -> Unit, onJustCheck: (() -> Unit)?, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val addIsMain = couldBe.isEmpty()
    Sheet(
        title = stringResource(R.string.new_car_title),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.not_now), onDismiss, Modifier.weight(1f))
            val add = { onAdd(name.trim()) }
            if (addIsMain) {
                MainButton(stringResource(R.string.add), add, Modifier.weight(1f))
            } else {
                SecondButton(stringResource(R.string.new_car_add_new), add, Modifier.weight(1f))
            }
        },
    ) {
        Text(body(vin, couldBe), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
        couldBe.forEach { car ->
            val text = stringResource(R.string.new_car_is_mine, car.name)
            val wide = Modifier.fillMaxWidth()
            if (couldBe.size == 1) MainButton(text, { onClaim(car.id) }, wide) else SecondButton(text, { onClaim(car.id) }, wide)
        }
        Field(name, { name = it }, label = stringResource(R.string.car_name_optional), help = stringResource(R.string.car_name_help))
        onJustCheck?.let {
            SecondButton(stringResource(R.string.new_car_just_check), it, Modifier.fillMaxWidth())
            Muted(stringResource(R.string.new_car_just_check_help))
        }
    }
}

@Composable
private fun body(vin: Vin?, couldBe: List<SavedCar>): String = when {
    vin != null && couldBe.any { it.hasMistyped(vin) } -> stringResource(R.string.new_car_mistyped, vin.value, couldBe.first { it.hasMistyped(vin) }.name)
    couldBe.isEmpty() && vin != null -> stringResource(R.string.new_car_body, vin.value)
    couldBe.isEmpty() -> stringResource(R.string.new_car_body_no_vin)
    vin != null -> stringResource(R.string.new_car_pick, vin.value)
    else -> stringResource(R.string.new_car_pick_no_vin)
}
