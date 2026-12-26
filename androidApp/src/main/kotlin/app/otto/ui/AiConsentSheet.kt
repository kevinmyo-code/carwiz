package app.otto.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.model.PrivacyPolicy
import app.otto.theme.OttoTheme

private val sentTo = listOf(R.string.ai_consent_cartesia, R.string.ai_consent_claude, R.string.ai_consent_amazon, R.string.ai_consent_deeper_look)

@Composable
fun AiConsentSheet(onAgree: () -> Unit, onNotNow: () -> Unit) {
    val links = LocalUriHandler.current
    Sheet(
        title = stringResource(R.string.ai_consent_title),
        onDismiss = onNotNow,
        buttons = {
            SecondButton(stringResource(R.string.not_now), onNotNow, Modifier.weight(1f))
            MainButton(stringResource(R.string.ai_consent_agree), onAgree, Modifier.weight(1f))
        },
    ) {
        Text(stringResource(R.string.ai_consent_lead), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
        sentTo.forEach { Text(stringResource(it), style = OttoTheme.type.body, color = OttoTheme.colors.ink) }
        Text(stringResource(R.string.ai_consent_help_improve), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
        QuietButton(stringResource(R.string.privacy_policy), { links.openUri(PrivacyPolicy.LINK) }, Modifier.wordsAtStart())
        Text(stringResource(R.string.ai_consent_footer), style = OttoTheme.type.small, color = OttoTheme.colors.muted)
    }
}
