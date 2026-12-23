package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.otto.R

@Composable
fun listed(names: List<String>): String =
    if (names.size < 2) names.joinToString() else stringResource(R.string.list_and, names.dropLast(1).joinToString(), names.last())
