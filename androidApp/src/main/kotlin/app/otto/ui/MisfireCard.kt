package app.otto.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.theme.OttoTheme
import app.otto.voice.CallCard
import app.otto.voice.MisfireLook

@Composable
fun MisfireCard(card: CallCard.Misfire, modifier: Modifier = Modifier) {
    val look = remember(card.map) { MisfireLook.of(card.map) }
    Block(modifier, head = stringResource(R.string.card_misfire_label), note = stringResource(R.string.card_from_the_car)) {
        Text(look.code, style = OttoTheme.type.code, color = OttoTheme.colors.ink)
        Text(look.heading, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        SketchCanvas(look.sketch, Modifier.semantics { contentDescription = look.sketchSaid })
        Text(look.caption, style = OttoTheme.type.small, color = OttoTheme.colors.muted)
        Column {
            Ruled(look.steps) { step -> NumberedRow(step.number, step.title, step.detail) }
        }
    }
}
