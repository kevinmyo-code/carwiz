package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import app.otto.garage.Health
import app.otto.theme.OttoTheme

@Composable
@ReadOnlyComposable
fun healthColor(health: Health): Color = if (health is Health.Trouble) OttoTheme.colors.fault else OttoTheme.colors.ink
