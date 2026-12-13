package app.otto.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.GarageProblem
import app.otto.theme.OttoTheme

@Composable
fun GarageProblemsSheet(problems: List<GarageProblem>, onDismiss: () -> Unit) {
    Sheet(
        title = stringResource(R.string.garage_problem_title),
        onDismiss = onDismiss,
        buttons = { MainButton(stringResource(R.string.close), onDismiss, Modifier.weight(1f)) },
    ) {
        problems.forEach { Text(problemLine(it), style = OttoTheme.type.body, color = OttoTheme.colors.ink) }
    }
}

@Composable
private fun problemLine(problem: GarageProblem): String = when (problem) {
    GarageProblem.Unreadable -> stringResource(R.string.garage_problem_unreadable)
    is GarageProblem.VinNotRead -> stringResource(R.string.garage_problem_vin_not_read, problem.carName, problem.savedText)
    is GarageProblem.DetailsNotRead -> stringResource(R.string.garage_problem_details_not_read, problem.carName, problem.savedText)
}
