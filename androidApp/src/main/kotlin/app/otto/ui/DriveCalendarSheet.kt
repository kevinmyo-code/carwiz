package app.otto.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.otto.R
import app.otto.garage.CalendarDay
import app.otto.garage.DriveCalendar
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import java.time.DayOfWeek as JavaDayOfWeek
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.yearMonth

private const val DAYS_IN_WEEK = 7
private const val HALF_TURN = 180f

@Composable
fun DriveCalendarSheet(days: Set<LocalDate>, picked: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    var month by remember(picked) { mutableStateOf(picked.yearMonth) }
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = remember(locale) { DayOfWeek(WeekFields.of(locale).firstDayOfWeek.value) }
    val calendar = DriveCalendar.of(month, days, today, firstDay)
    Sheet(
        title = stringResource(R.string.drive_history_pick_day),
        onDismiss = onDismiss,
        buttons = { SecondButton(stringResource(R.string.close), onDismiss, Modifier.weight(1f)) },
    ) {
        MonthBar(calendar, onMonth = { month = it })
        Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
            WeekdayRow(firstDay)
            calendar.weeks.forEach { week -> WeekRow(week, picked, onPick) }
        }
    }
}

@Composable
private fun MonthBar(calendar: DriveCalendar, onMonth: (YearMonth) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val name = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMMyyyy"), locale).format(calendar.month.firstDay.toJavaLocalDate())
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { calendar.earlier?.let(onMonth) }, enabled = calendar.earlier != null) {
            Icon(OttoIcons.ChevronRight, stringResource(R.string.drive_history_earlier_month), Modifier.rotate(HALF_TURN), tint = monthArrow(calendar.earlier != null))
        }
        Text(name, Modifier.weight(1f), style = OttoTheme.type.heading, color = OttoTheme.colors.ink, textAlign = TextAlign.Center)
        IconButton(onClick = { calendar.later?.let(onMonth) }, enabled = calendar.later != null) {
            Icon(OttoIcons.ChevronRight, stringResource(R.string.drive_history_later_month), tint = monthArrow(calendar.later != null))
        }
    }
}

@Composable
private fun monthArrow(enabled: Boolean): Color = if (enabled) OttoTheme.colors.ink else OttoTheme.colors.line

@Composable
private fun WeekdayRow(firstDay: DayOfWeek) {
    Row(Modifier.fillMaxWidth()) {
        repeat(DAYS_IN_WEEK) { offset ->
            val day = JavaDayOfWeek.of(firstDay.isoDayNumber).plus(offset.toLong())
            Text(
                day.getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0]),
                Modifier.weight(1f),
                style = OttoTheme.type.small,
                color = OttoTheme.colors.muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun WeekRow(week: List<CalendarDay?>, picked: LocalDate, onPick: (LocalDate) -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        week.forEach { day ->
            Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                day?.let { DayCell(it, it.date == picked, onPick) }
            }
        }
    }
}

@Composable
private fun DayCell(day: CalendarDay, picked: Boolean, onPick: (LocalDate) -> Unit) {
    val colors = OttoTheme.colors
    val label = dayAndDate(day.date)
    val cell = Modifier
        .fillMaxWidth()
        .aspectRatio(1f)
        .padding(OttoSpace.lines)
        .clip(OttoTheme.shapes.key)
        .background(if (picked) colors.ink else Color.Transparent)
    val reachable = if (day.hasDrives) {
        cell.clickable(role = Role.Button) { onPick(day.date) }.semantics {
            contentDescription = label
            selected = picked
        }
    } else {
        cell.semantics {
            contentDescription = label
            disabled()
        }
    }
    Box(reachable, contentAlignment = Alignment.Center) {
        Text(
            day.date.day.toString(),
            style = if (day.hasDrives) OttoTheme.type.heading else OttoTheme.type.body,
            color = when {
                picked -> colors.onInk
                day.hasDrives -> colors.ink
                else -> colors.line
            },
        )
    }
}
