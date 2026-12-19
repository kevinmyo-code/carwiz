package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.obd.MakerCodeList
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun NoticesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = OttoSpace.section)) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.notices))
        ListBlock(Modifier.padding(horizontal = OttoSpace.row), head = stringResource(R.string.notices_maker_codes)) {
            Column(Modifier.padding(bottom = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
                Text(stringResource(R.string.notices_maker_codes_source), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
                MakerCodeList.licenseParagraphs.forEach { Muted(it) }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun NoticesPreview() {
    OttoTheme {
        NoticesScreen(onBack = {}, modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page))
    }
}
