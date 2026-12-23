package app.otto.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoMotion
import app.otto.theme.OttoSize
import app.otto.theme.OttoTheme

private const val MOST_OF_THE_SCREEN = 0.94f
private val rise = 24.dp

@Composable
fun Sheet(
    title: String,
    onDismiss: () -> Unit,
    buttons: @Composable RowScope.() -> Unit,
    label: String? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        DrawOwnScrim()
        BoxWithConstraints(Modifier.fillMaxSize().background(OttoTheme.colors.scrim)) {
            val tallest = maxHeight * MOST_OF_THE_SCREEN
            Column(Modifier.fillMaxSize()) {
                Scrim(onDismiss, Modifier.weight(1f).fillMaxWidth())
                Rising {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = tallest)
                            .background(OttoTheme.colors.card, OttoTheme.shapes.card.copy(bottomStart = CornerSize(0), bottomEnd = CornerSize(0)))
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
                    ) {
                        CompositionLocalProvider(LocalSurface provides Surface.Block) {
                            val scroll = rememberScrollState()
                            Column(
                                Modifier.weight(1f, fill = false).fadeMoreBelow(scroll).verticalScroll(scroll).padding(OttoSpace.block),
                                verticalArrangement = Arrangement.spacedBy(OttoSpace.gutter),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
                                    label?.let { Text(it, style = OttoTheme.type.label, color = OttoTheme.colors.muted) }
                                    Text(title, style = OttoTheme.type.title, color = OttoTheme.colors.ink)
                                }
                                content()
                            }
                            CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
                                FlowRow(
                                    Modifier.fillMaxWidth().padding(start = OttoSpace.block, end = OttoSpace.block, bottom = OttoSpace.block),
                                    horizontalArrangement = Arrangement.spacedBy(OttoSpace.apart),
                                    verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
                                    maxItemsInEachRow = if (pairsFit()) Int.MAX_VALUE else 1,
                                    content = buttons,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Scrim(onDismiss: () -> Unit, modifier: Modifier) {
    val close = stringResource(R.string.close_sheet)
    Box(
        modifier
            .semantics {
                contentDescription = close
                traversalIndex = 1f
            }
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onDismiss),
    )
}

@Composable
private fun DrawOwnScrim() {
    val window = (LocalView.current.parent as DialogWindowProvider).window
    SideEffect { window.setDimAmount(0f) }
}

@Composable
private fun Rising(content: @Composable () -> Unit) {
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    val risePx = with(LocalDensity.current) { rise.roundToPx() }
    val enter = if (LocalReducedMotion.current) {
        EnterTransition.None
    } else {
        fadeIn(OttoMotion.sheet.spec()) + slideInVertically(OttoMotion.sheet.spec()) { risePx }
    }
    AnimatedVisibility(visibleState = shown, enter = enter) { content() }
}
