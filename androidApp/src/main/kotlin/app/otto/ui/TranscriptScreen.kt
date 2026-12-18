package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.PastCall
import app.otto.voice.PastLine
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.callTime
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Composable
fun TranscriptScreen(
    call: PastCall,
    callLive: Boolean,
    onCall: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val list = rememberLazyListState()
    var asking by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        TopBar(onBack) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
                Text(
                    call.car?.let { stringResource(R.string.transcript_title, it) } ?: stringResource(R.string.transcript_title_no_car),
                    style = OttoTheme.type.title,
                    color = OttoTheme.colors.ink,
                )
                Text(
                    listOf(callStart(call.started), callLength(call.length)).joinToString(PARTS_APART),
                    style = OttoTheme.type.small,
                    color = OttoTheme.colors.muted,
                )
            }
            IconButton(onClick = { asking = true }) {
                Icon(OttoIcons.Delete, contentDescription = stringResource(R.string.delete_call), tint = OttoTheme.colors.muted)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).fadeOlderLines(list),
            state = list,
            contentPadding = PaddingValues(horizontal = OttoSpace.row, vertical = OttoSpace.gutter),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            items(call.lines) { PastLineText(it) }
        }
        Foot {
            CallPill(stringResource(if (callLive) R.string.home_return else R.string.call_otto), about = null, onCall)
        }
    }
    if (asking) {
        DeleteSheet(
            title = stringResource(R.string.delete_call_title),
            body = stringResource(R.string.delete_call_body),
            onDelete = {
                asking = false
                onDelete()
            },
            onDismiss = { asking = false },
        )
    }
}

@Composable
private fun PastLineText(line: PastLine) {
    val fromUser = line.who == Who.User
    ChatLine(fromUser, listOf(stringResource(if (fromUser) R.string.call_you else R.string.call_title), callTime(line.at)).joinToString(PARTS_APART)) {
        ChatText(
            when (line) {
                is PastLine.Said -> line.text
                is PastLine.PhotoSent -> stringResource(R.string.call_photo_sent)
            },
            fromUser,
        )
    }
}

@PreviewLightDark
@Composable
private fun TranscriptPreview() {
    OttoTheme {
        TranscriptScreen(
            PastCall(
                Instant.parse("2026-12-12T09:00:00Z"),
                "Daily driver",
                84.seconds,
                listOf(
                    PastLine.Said(Who.Otto, "Otto here.", 0.seconds),
                    PastLine.Said(Who.User, "The engine light came on.", 3.seconds),
                    PastLine.Said(Who.Otto, "I see P0420. That is the catalyst.", 9.seconds),
                ),
            ),
            callLive = false,
            onCall = {},
            onDelete = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
