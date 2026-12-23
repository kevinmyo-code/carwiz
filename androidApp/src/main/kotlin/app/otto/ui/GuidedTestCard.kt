package app.otto.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.theme.OttoTheme
import app.otto.voice.CallCard
import app.otto.voice.GuidedTestLook
import app.otto.voice.StepLook

private val pictogram = 48.dp

@Composable
fun GuidedTestCard(card: CallCard.GuidedTest, modifier: Modifier = Modifier) {
    val look = remember(card.test) { GuidedTestLook.of(card.test) }
    Block(modifier, head = stringResource(R.string.card_test_label), note = stringResource(R.string.card_from_live_data)) {
        Text(card.code, style = OttoTheme.type.code, color = OttoTheme.colors.ink)
        Text(look.name, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        TestSteps(look.steps)
        look.result.forEach { Text(it, style = OttoTheme.type.body, color = OttoTheme.colors.ink) }
    }
}

@Composable
fun TestSteps(steps: List<StepLook>) {
    Column {
        Ruled(steps) { step -> StepRow(step) }
    }
}

@Composable
private fun StepRow(step: StepLook) {
    BlockRow {
        SketchCanvas(step.sketch, Modifier.size(pictogram))
        Column(Modifier.weight(1f)) {
            Text(step.title, style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
            Text(step.detail, style = OttoTheme.type.small, color = OttoTheme.colors.muted)
        }
        val (word, tone) = if (step.done) R.string.card_step_done to OttoTheme.colors.muted else R.string.card_step_to_do to OttoTheme.colors.ink
        Text(stringResource(word), style = OttoTheme.type.label, color = tone)
    }
}
