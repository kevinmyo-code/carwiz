package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.garage.OttosTake
import app.otto.garage.TakeStep
import app.otto.model.ServiceDue
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.theme.OttoSize
import app.otto.theme.OttoTheme

@Composable
fun OttosTakeSection(take: OttosTake, units: Units, onAsk: ((TakeStep) -> Unit)?, modifier: Modifier = Modifier) {
    val note = stringResource(R.string.take_tap_to_call).takeIf { take is OttosTake.Steps && onAsk != null }
    ListBlock(modifier, head = stringResource(R.string.ottos_take), note = note, tone = BlockTone.Otto) {
        when (take) {
            OttosTake.NeedsScan -> BlockLine(stringResource(R.string.take_needs_scan), OttoTheme.colors.onCall)
            OttosTake.AllClear -> BlockLine(stringResource(R.string.take_all_clear), OttoTheme.colors.onCall)
            OttosTake.StillChecking -> BlockLine(stringResource(R.string.take_still_checking), OttoTheme.colors.onCall)
            is OttosTake.Steps -> Ruled(take.steps, rule = OttoTheme.colors.callKey) { step ->
                BlockRow {
                    Text(stepLine(step, units), Modifier.weight(1f), style = OttoTheme.type.body, color = OttoTheme.colors.onCall)
                    onAsk?.let { ask -> AskKey { ask(step) } }
                }
            }
        }
    }
}

@Composable
private fun AskKey(onClick: () -> Unit) {
    val label = stringResource(R.string.take_call_about)
    Box(
        Modifier
            .size(OttoSize.touch)
            .clip(OttoTheme.shapes.key)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(OttoSize.cardDot).background(OttoTheme.colors.callKey, OttoTheme.shapes.key), contentAlignment = Alignment.Center) {
            Icon(OttoIcons.Dial, contentDescription = null, modifier = Modifier.size(OttoSize.cardDotIcon), tint = OttoTheme.colors.onCall)
        }
    }
}

@Composable
private fun stepLine(step: TakeStep, units: Units): String = when (step) {
    is TakeStep.CodeCameBack -> step.fix?.let { stringResource(R.string.take_came_back, shown(step.codes), it.said) }
        ?: stringResource(R.string.take_came_back_unnamed, shown(step.codes))
    is TakeStep.FixFirst -> step.then?.let { stringResource(R.string.take_fix_first, shown(step.codes), step.first.said, it.said) }
        ?: stringResource(R.string.take_fix_only, shown(step.codes), step.first.said)
    is TakeStep.ServiceOverdue -> serviceLine(step.due, units)
    is TakeStep.UnexplainedCode -> pluralStringResource(R.plurals.take_unexplained, step.codes.size, shown(step.codes))
    is TakeStep.ConfirmFix -> step.fix?.let { stringResource(R.string.take_confirm, shown(step.codes), it.said) }
        ?: stringResource(R.string.take_confirm_unnamed, shown(step.codes))
    is TakeStep.OpenIssue -> stringResource(R.string.take_open_issue, step.text)
    is TakeStep.ServiceSoon -> serviceLine(step.due, units)
}

@Composable
private fun serviceLine(due: ServiceDue, units: Units): String = stringResource(R.string.take_service, stringResource(dueName(due.item)), dueLine(due, units))

private fun shown(codes: List<DtcCode>): String = codes.joinToString { it.value }
