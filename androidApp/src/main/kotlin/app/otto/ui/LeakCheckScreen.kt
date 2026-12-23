package app.otto.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.cartools.LeakCheckFluid
import app.otto.model.LeakingFluid
import app.otto.theme.OttoTheme
import app.otto.voice.FluidLeakFacts

@Composable
fun LeakCheckScreen(fluids: List<LeakCheckFluid>, onPick: (LeakingFluid) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    CheckPageBody(stringResource(R.string.leak_check), stringResource(R.string.leak_check_help), onBack, modifier) {
        item {
            ListBlock(head = stringResource(R.string.leak_check_question)) {
                Ruled(fluids) { OpenRow(it.name, it.signs, onOpen = { onPick(it.fluid) }) }
            }
        }
    }
}

@Composable
fun LeakPlacesScreen(car: String, fluid: LeakCheckFluid, onOpenGuide: (String) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    CheckPageBody(fluid.name, car, onBack, modifier) {
        item { Block { Text(fluid.warning, style = OttoTheme.type.strong, color = OttoTheme.colors.ink) } }
        item {
            ListBlock(head = stringResource(R.string.leak_check_places)) {
                if (fluid.places.isEmpty()) BlockLine(stringResource(R.string.leak_check_no_places))
                Ruled(fluid.places.withIndex().toList()) { (at, place) -> PlaceRow(at + 1, place, onOpenGuide) }
            }
        }
    }
}

@Composable
private fun PlaceRow(number: Int, place: FluidLeakFacts, onOpenGuide: (String) -> Unit) {
    NumberedRow(number, place.part.replaceFirstChar { it.titlecase() }, place.look)
    place.guide?.let { guide -> QuietButton(stringResource(R.string.leak_check_open_guide), { onOpenGuide(guide) }, Modifier.padding(start = numberedTextInset).wordsAtStart()) }
}
