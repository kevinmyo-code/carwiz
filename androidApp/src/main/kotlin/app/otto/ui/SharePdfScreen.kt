package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.voice.FAILURE_SHOWN_FOR
import kotlinx.coroutines.launch

@Composable
fun SharePdfScreen(
    title: String,
    carName: String,
    intro: String,
    makes: (suspend () -> PdfOutcome)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    blocks: @Composable () -> Unit,
) {
    var failure by remember { mutableStateOf<Any?>(null) }
    val scope = rememberCoroutineScope()
    Box(modifier) {
        Column(Modifier.fillMaxSize()) {
            TopBar(onBack)
            ScreenTitle(title, line = carName)
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section),
                verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
            ) {
                Muted(intro, Modifier.padding(horizontal = OttoSpace.row))
                blocks()
            }
            Foot {
                CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
                    MainButton(
                        stringResource(R.string.share_make_pdf),
                        {
                            scope.launch {
                                if (makes?.invoke() == PdfOutcome.Failed) failure = Any()
                            }
                        },
                        Modifier.fillMaxWidth(),
                        enabled = makes != null,
                    )
                }
            }
        }
        ToastHost(failure, Modifier.align(Alignment.BottomCenter)) { Toast(stringResource(R.string.share_pdf_failed), key = it, shownFor = FAILURE_SHOWN_FOR, onGone = { failure = null }) }
    }
}
