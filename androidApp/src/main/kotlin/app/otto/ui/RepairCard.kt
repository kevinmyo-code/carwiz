package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.garage.RepairTap
import app.otto.model.RepairKind
import app.otto.model.RepairWork
import app.otto.model.RepairWorked
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private enum class RepairKey(val worked: RepairWorked, @StringRes val word: Int) {
    Yes(RepairWorked.Yes, R.string.repair_tap_yes),
    No(RepairWorked.No, R.string.repair_tap_no),
    NotSure(RepairWorked.NotSure, R.string.repair_tap_not_sure),
}

@Composable
fun RepairCard(tap: RepairTap, onAnswer: (RepairWorked) -> Unit, modifier: Modifier = Modifier) {
    Block(modifier, spacing = OttoSpace.row) {
        Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
            Text(repairQuestion(tap.kind), Modifier.semantics { heading() }, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            Muted(tap.about)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OttoSpace.near), verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
            RepairKey.entries.forEach { SecondButton(stringResource(it.word), onClick = { onAnswer(it.worked) }) }
        }
    }
}

@Composable
private fun repairQuestion(kind: RepairKind): String = when (kind.work) {
    RepairWork.NewPart -> stringResource(R.string.repair_tap_part, kind.said)
    RepairWork.FaultFixed -> stringResource(R.string.repair_tap_fault, kind.said)
    RepairWork.Unnamed -> stringResource(R.string.repair_tap_unnamed)
}
