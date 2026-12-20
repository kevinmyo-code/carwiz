package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.guide.Difficulty
import app.otto.garage.guide.RepairGuide
import app.otto.garage.playbook.CarMatch
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun RepairGuideScreen(carName: String, guide: RepairGuide, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val links = LocalUriHandler.current
    Column(modifier) {
        TopBar(onBack)
        ScreenTitle(guide.title, line = carName)
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.near, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            Block(head = stringResource(R.string.repair_guide_signs)) {
                Text(guide.signs, style = OttoTheme.type.body, color = OttoTheme.colors.ink)
                Text(guideEffort(guide), style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
            }
            if (guide.cautions.isNotEmpty()) ListedBlock(stringResource(R.string.repair_guide_cautions), guide.cautions, numbered = false)
            ListedBlock(stringResource(R.string.repair_guide_tools), guide.tools.ifEmpty { listOf(stringResource(R.string.repair_guide_no_tools)) }, numbered = false)
            ListedBlock(stringResource(R.string.repair_guide_parts), guide.parts.ifEmpty { listOf(stringResource(R.string.repair_guide_no_parts)) }, numbered = false)
            ListedBlock(stringResource(R.string.repair_guide_steps), guide.steps, numbered = true)
            val aside = Modifier.padding(horizontal = OttoSpace.section - OttoSpace.row)
            Text(stringResource(R.string.repair_guides_ask_otto), aside, style = OttoTheme.type.body, color = OttoTheme.colors.muted)
            Text(
                stringResource(R.string.repair_guide_source),
                aside.clickable(role = Role.Button) { links.openUri(guide.source) },
                style = OttoTheme.type.small.copy(textDecoration = TextDecoration.Underline),
                color = OttoTheme.colors.muted,
            )
        }
    }
}

@Composable
private fun ListedBlock(head: String, lines: List<String>, numbered: Boolean) {
    Block(head = head) {
        lines.forEachIndexed { at, line ->
            Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
                Text(if (numbered) "${at + 1}." else "•", style = OttoTheme.type.strong, color = OttoTheme.colors.muted)
                Text(line, Modifier.weight(1f), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
            }
        }
    }
}

@Composable
fun guideEffort(guide: RepairGuide): String = stringResource(
    R.string.repair_guide_effort,
    stringResource(
        when (guide.difficulty) {
            Difficulty.Easy -> R.string.repair_guide_easy
            Difficulty.Moderate -> R.string.repair_guide_moderate
            Difficulty.Hard -> R.string.repair_guide_hard
        },
    ),
    guide.time,
)

internal val previewGuide = RepairGuide(
    id = "n52-drive-belt",
    title = "Drive belt, tensioner, and idler pulley",
    cars = listOf(CarMatch("BMW", setOf("328i"), 2007..2013)),
    signs = "The belt squeals or chirps, looks cracked, or a pulley feels rough when you spin it.",
    difficulty = Difficulty.Easy,
    time = "1 to 2 hours",
    tools = listOf("T60 Torx bit and a breaker bar", "Torque wrench"),
    parts = listOf("Drive belt", "Belt tensioner and a new bolt", "Idler pulley"),
    steps = listOf("With the engine off and cool, take a photo of how the belt runs.", "Turn the tensioner to take the tension off, and slip the belt off."),
    cautions = listOf("The tensioner bolt is single use. Fit a new one and torque it to the factory value."),
    source = "https://www.e90post.com/forums/showthread.php?p=11091236",
)

@PreviewLightDark
@Composable
private fun RepairGuidePreview() {
    OttoTheme {
        RepairGuideScreen("Daily driver", previewGuide, onBack = {}, modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page))
    }
}
