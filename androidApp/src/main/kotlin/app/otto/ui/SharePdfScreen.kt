package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
import app.otto.theme.OttoTheme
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
    makesSpreadsheet: (suspend () -> PdfOutcome)? = null,
    blocks: @Composable () -> Unit,
) {
    var failure by remember { mutableStateOf<Failure?>(null) }
    var unsealed by remember { mutableStateOf(false) }
    var making by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val make = { makes: suspend () -> PdfOutcome, failed: Int ->
        making = true
        unsealed = false
        scope.launch {
            try {
                when (makes()) {
                    PdfOutcome.Shared -> Unit
                    PdfOutcome.SharedWithoutSeal -> unsealed = true
                    PdfOutcome.Failed -> failure = Failure(failed)
                }
            } finally {
                making = false
            }
        }
        Unit
    }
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
                if (unsealed) Text(stringResource(R.string.share_unsealed_notice), Modifier.padding(bottom = OttoSpace.near), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
                CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
                    MainButton(
                        stringResource(if (making) R.string.share_making else R.string.share_make_pdf),
                        { makes?.let { make(it, R.string.share_pdf_failed) } },
                        Modifier.fillMaxWidth(),
                        enabled = makes != null && !making,
                    )
                    makesSpreadsheet?.let {
                        SecondButton(
                            stringResource(R.string.share_make_spreadsheet),
                            { make(it, R.string.share_spreadsheet_failed) },
                            Modifier.fillMaxWidth().padding(top = OttoSpace.near),
                            enabled = !making,
                        )
                    }
                }
            }
        }
        ToastHost(failure, Modifier.align(Alignment.BottomCenter)) { Toast(stringResource(it.text), key = it, shownFor = FAILURE_SHOWN_FOR, onGone = { failure = null }) }
    }
}

private class Failure(@param:StringRes val text: Int)
