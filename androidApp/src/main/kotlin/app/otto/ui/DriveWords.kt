package app.otto.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.RecordedDrive
import app.otto.garage.kilometres
import app.otto.model.Units
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate

@Composable
fun clockTime(at: Instant): String = phoneTimeFormat().format(at.toJavaInstant().atZone(ZoneId.systemDefault()))

@Composable
fun phoneTimeFormat(dateSkeleton: String = ""): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    val hours = if (DateFormat.is24HourFormat(LocalContext.current)) "Hm" else "hm"
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, dateSkeleton + hours), locale)
}

fun weekday(date: LocalDate): String = DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()).format(date.toJavaLocalDate())

fun dayAndDate(date: LocalDate): String {
    val locale = Locale.getDefault()
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale).format(date.toJavaLocalDate())
}

fun monthAndDay(date: LocalDate): String {
    val locale = Locale.getDefault()
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale).format(date.toJavaLocalDate())
}

@Composable
fun driveLength(drive: RecordedDrive, units: Units): String = stringResource(
    R.string.drive_length,
    (drive.ended - drive.started).inWholeMinutes.toInt(),
    units.distance.fromKilometres(drive.kilometres).roundToInt(),
    units.distance.symbol,
)
