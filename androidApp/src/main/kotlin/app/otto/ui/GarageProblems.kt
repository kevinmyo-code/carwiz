package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.garage.GarageProblem

@Composable
fun GarageProblemsDialog(problems: List<GarageProblem>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.garage_problem_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                problems.forEach { Text(problemLine(it)) }
            }
        },
        confirmButton = { QuietButton(stringResource(R.string.close), onDismiss) },
    )
}

@Composable
private fun problemLine(problem: GarageProblem): String = when (problem) {
    GarageProblem.Unreadable -> stringResource(R.string.garage_problem_unreadable)
    is GarageProblem.VinNotRead -> stringResource(R.string.garage_problem_vin_not_read, problem.carName, problem.savedText)
}
