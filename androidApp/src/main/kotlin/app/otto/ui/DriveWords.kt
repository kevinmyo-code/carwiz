package app.otto.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.RecordedDrive
import app.otto.garage.kilometres
import app.otto.model.Units
import app.otto.model.rounded
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate

data class DriveFigure(val value: String, val unit: String)

fun readingName(pid: LivePid): String = pid.labelIn(OxygenSensorLayout.Unknown).replaceFirstChar(Char::titlecase)

fun driveFigure(pid: LivePid, saeValue: Double, units: Units): DriveFigure {
    val shown = pid.unit.shownIn(units)
    return DriveFigure(shown.of(saeValue).rounded(shown.decimals, shown.signed), shown.symbol)
}

fun clockTime(at: Instant): String = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(at.toJavaInstant().atZone(ZoneId.systemDefault()))

fun weekday(date: LocalDate): String = DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()).format(date.toJavaLocalDate())

fun dayAndDate(date: LocalDate): String {
    val locale = Locale.getDefault()
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale).format(date.toJavaLocalDate())
}

@Composable
fun driveLength(drive: RecordedDrive, units: Units): String = stringResource(
    R.string.drive_length,
    (drive.ended - drive.started).inWholeMinutes.toInt(),
    units.distance.fromKilometres(drive.kilometres).roundToInt(),
    units.distance.symbol,
)
