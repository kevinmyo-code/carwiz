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
import app.otto.garage.ScanState
import app.otto.garage.hasMistyped
import app.otto.model.CarId
import app.otto.theme.OttoTheme

@Composable
fun NewCarSheet(offer: ScanState.NewCar, onClaim: (CarId) -> Unit, onAdd: (String) -> Unit, onJustCheck: (() -> Unit)?, onDismiss: () -> Unit) {
    var name by rememberSaveable(offer.visit) { mutableStateOf("") }
    Sheet(
        title = stringResource(if (offer.clashes == null) R.string.new_car_title else R.string.new_car_title_clash),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.not_now), onDismiss, Modifier.weight(1f))
            val add = { onAdd(name.trim()) }
            if (offer.addIsMain) {
                MainButton(stringResource(if (offer.mayBeSaved) R.string.new_car_add_new else R.string.add), add, Modifier.weight(1f))
            } else {
                SecondButton(stringResource(R.string.new_car_add_new), add, Modifier.weight(1f))
            }
        },
    ) {
        Text(body(offer), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
        offer.couldBe.forEach { car ->
            val text = stringResource(R.string.new_car_is_mine, car.name)
            val wide = Modifier.fillMaxWidth()
            if (car.id == offer.mainChoice?.id) MainButton(text, { onClaim(car.id) }, wide) else SecondButton(text, { onClaim(car.id) }, wide)
        }
        Field(name, { name = it }, label = stringResource(R.string.car_name_optional), help = stringResource(R.string.car_name_help))
        onJustCheck?.let {
            SecondButton(stringResource(R.string.new_car_just_check), it, Modifier.fillMaxWidth())
            Muted(stringResource(R.string.new_car_just_check_help))
        }
    }
}

@Composable
private fun body(offer: ScanState.NewCar): String {
    val vin = offer.vin ?: return stringResource(if (offer.couldBe.isEmpty()) R.string.new_car_body_no_vin else R.string.new_car_pick_no_vin)
    offer.couldBe.firstOrNull { it.hasMistyped(vin) }?.let { return stringResource(R.string.new_car_mistyped, vin.value, it.name) }
    val readAs = offer.readAs
    val clashes = offer.clashes
    return when {
        readAs != null && clashes != null -> stringResource(R.string.new_car_clash, readAs, clashes.name)
        readAs != null && !offer.mayBeSaved -> stringResource(R.string.new_car_read, readAs)
        readAs != null -> stringResource(R.string.new_car_read_pick, readAs)
        !offer.mayBeSaved -> stringResource(R.string.new_car_body, vin.value)
        else -> stringResource(R.string.new_car_pick, vin.value)
    }
}
