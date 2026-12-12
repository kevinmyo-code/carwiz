package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.PastCall
import app.otto.voice.PastCalls
import app.otto.voice.PastLine
import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Composable
fun PastCallsScreen(calls: PastCalls, onOpen: (PastCall) -> Unit, onDeleteAll: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    var asking by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        TopBar(onBack) {
            Text(stringResource(R.string.past_calls), style = OttoTheme.type.title, color = OttoTheme.colors.ink)
        }
        when (calls) {
            PastCalls.Loading -> Unit
            PastCalls.Unreadable -> {
                Note(stringResource(R.string.past_calls_unreadable))
                DeleteAllButton { asking = true }
            }
            is PastCalls.Kept -> if (calls.calls.isEmpty()) {
                Note(stringResource(R.string.past_calls_none), stringResource(R.string.past_calls_none_line))
            } else {
                LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                    items(calls.calls) { call -> PastCallRow(call, onOpen = { onOpen(call) }) }
                    item { DeleteAllButton { asking = true } }
                }
            }
        }
    }
    if (asking) {
        DeleteSheet(
            title = stringResource(R.string.delete_all_calls_title),
            body = stringResource(R.string.delete_all_calls_body),
            onDelete = {
                asking = false
                onDeleteAll()
            },
            onDismiss = { asking = false },
        )
    }
}

@Composable
private fun PastCallRow(call: PastCall, onOpen: () -> Unit) {
    val line = pastCallLine(call)
    val openLabel = stringResource(R.string.open_past_call, line)
    ListRow(onClick = onOpen, modifier = Modifier.semantics { contentDescription = openLabel }) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
            Text(line.uppercase(), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
            call.gist?.let { Text(it, style = OttoTheme.type.lead, color = OttoTheme.colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        }
        Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
    }
}

@Composable
private fun DeleteAllButton(onClick: () -> Unit) {
    QuietButton(stringResource(R.string.delete_all_calls), onClick, Modifier.padding(horizontal = OttoSpace.gutter))
}

@Composable
private fun Note(text: String, line: String? = null) {
    Column(Modifier.padding(horizontal = OttoSpace.gutter, vertical = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
        Text(text, style = OttoTheme.type.body, color = OttoTheme.colors.ink)
        line?.let { Muted(it) }
    }
}

@PreviewLightDark
@Composable
private fun PastCallsPreview() {
    OttoTheme {
        PastCallsScreen(
            PastCalls.Kept(
                listOf(
                    PastCall(
                        Instant.parse("2026-12-12T09:00:00Z"),
                        "Daily driver",
                        84.seconds,
                        listOf(PastLine.Said(Who.Otto, "Otto here.", 0.seconds), PastLine.Said(Who.User, "The engine light came on.", 3.seconds)),
                    ),
                ),
            ),
            onOpen = {},
            onDeleteAll = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
