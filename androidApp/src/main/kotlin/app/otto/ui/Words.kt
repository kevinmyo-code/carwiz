package app.otto.ui

import android.content.res.Resources
import android.icu.text.DisplayContext
import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.util.ULocale
import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.Health
import app.otto.garage.ScanProblem
import app.otto.obd.CodeKind
import app.otto.obd.CodeMeaning
import app.otto.obd.CodeMeanings
import app.otto.obd.DtcCode
import app.otto.obd.Monitor
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlinx.datetime.toJavaLocalDate

@Composable
fun healthWord(health: Health): String = when (health) {
    Health.NotScanned -> stringResource(R.string.health_not_scanned)
    is Health.Clear -> stringResource(R.string.health_word_clear)
    is Health.NoMonitors, is Health.StillChecking -> stringResource(R.string.health_word_still_checking)
    is Health.Incomplete -> stringResource(R.string.health_word_incomplete)
    is Health.Trouble -> if (health.engineLightOn) {
        stringResource(R.string.health_engine_light)
    } else {
        pluralStringResource(R.plurals.health_codes, health.activeCodes, health.activeCodes)
    }
}

@Composable
fun scanLine(health: Health): String? = when (health) {
    Health.NotScanned -> null
    is Health.Clear -> stringResource(R.string.home_clear_scanned, whenText(health.at))
    is Health.NoMonitors -> stringResource(R.string.home_clear_scanned, whenText(health.at))
    is Health.StillChecking -> stringResource(R.string.health_still_checking, whenText(health.at), health.monitors.complete, health.monitors.supported)
    is Health.Incomplete -> stringResource(R.string.health_incomplete)
    is Health.Trouble -> pluralStringResource(R.plurals.home_codes_scanned, health.activeCodes, health.activeCodes, whenText(health.at))
}

@Composable
fun whenText(at: Instant, now: Instant = Clock.System.now()): String = LocalResources.current.whenText(at, now)

fun Resources.whenText(at: Instant, now: Instant): String {
    if (now - at < 1.minutes) return getString(R.string.just_now)
    val text = DateUtils.getRelativeTimeSpanString(at.toEpochMilliseconds(), now.toEpochMilliseconds(), DateUtils.MINUTE_IN_MILLIS).toString()
    return dayWordsInASentence().firstOrNull { it.equals(text, ignoreCase = true) } ?: text
}

fun dayText(at: Instant): String = dayText(phoneDate(at))

fun dayText(day: kotlinx.datetime.LocalDate): String = dayText(day.toJavaLocalDate())

private fun dayText(day: LocalDate): String = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(day)

@Composable
fun dayAndTimeText(at: Instant): String = phoneTimeFormat(dateSkeleton = "yMMMd").format(at.toJavaInstant().atZone(ZoneId.systemDefault()))

fun phoneDate(at: Instant): LocalDate = at.toJavaInstant().atZone(ZoneId.systemDefault()).toLocalDate()

private fun dayWordsInASentence(): List<String> {
    val words = RelativeDateTimeFormatter.getInstance(ULocale.getDefault(), null, RelativeDateTimeFormatter.Style.LONG, DisplayContext.CAPITALIZATION_FOR_MIDDLE_OF_SENTENCE)
    return listOf(Direction.LAST, Direction.THIS, Direction.NEXT).map { words.format(it, AbsoluteUnit.DAY) }
}

data class ProblemText(@StringRes val what: Int, @StringRes val tip: Int)

fun problemText(problem: ScanProblem): ProblemText = when (problem) {
    ScanProblem.NotAllowed -> ProblemText(R.string.problem_not_allowed, R.string.problem_not_allowed_tip)
    ScanProblem.BluetoothOff -> ProblemText(R.string.problem_bluetooth_off, R.string.problem_bluetooth_off_tip)
    ScanProblem.LocationOff -> ProblemText(R.string.problem_location_off, R.string.problem_location_off_tip)
    ScanProblem.NoAdapterFound -> ProblemText(R.string.problem_no_adapter, R.string.problem_no_adapter_tip)
    ScanProblem.CouldNotConnect -> ProblemText(R.string.problem_could_not_connect, R.string.problem_could_not_connect_tip)
    ScanProblem.NotAnAdapter -> ProblemText(R.string.problem_not_an_adapter, R.string.problem_not_an_adapter_tip)
    ScanProblem.AdapterSilent -> ProblemText(R.string.problem_adapter_silent, R.string.problem_adapter_silent_tip)
    ScanProblem.NoCar -> ProblemText(R.string.problem_no_car, R.string.problem_no_car_tip)
    ScanProblem.NewStandard -> ProblemText(R.string.problem_new_standard, R.string.problem_new_standard_tip)
    ScanProblem.LinkLost -> ProblemText(R.string.problem_link_lost, R.string.problem_link_lost_tip)
    ScanProblem.Paused -> ProblemText(R.string.problem_link_paused, R.string.problem_link_paused_tip)
}

@StringRes
fun kindTag(kind: CodeKind): Int = when (kind) {
    CodeKind.Stored -> R.string.code_kind_stored
    CodeKind.Pending -> R.string.code_kind_pending
    CodeKind.Permanent -> R.string.code_kind_permanent
}

@StringRes
fun kindWord(kind: CodeKind): Int = when (kind) {
    CodeKind.Stored -> R.string.code_kind_stored_lower
    CodeKind.Pending -> R.string.code_kind_pending_lower
    CodeKind.Permanent -> R.string.code_kind_permanent_lower
}

@StringRes
fun monitorName(monitor: Monitor): Int = when (monitor) {
    Monitor.Misfire -> R.string.monitor_misfire
    Monitor.FuelSystem -> R.string.monitor_fuel_system
    Monitor.Components -> R.string.monitor_components
    Monitor.Catalyst -> R.string.monitor_catalyst
    Monitor.HeatedCatalyst -> R.string.monitor_heated_catalyst
    Monitor.EvaporativeSystem -> R.string.monitor_evaporative_system
    Monitor.SecondaryAirSystem -> R.string.monitor_secondary_air
    Monitor.OxygenSensor -> R.string.monitor_oxygen_sensor
    Monitor.OxygenSensorHeater -> R.string.monitor_oxygen_sensor_heater
    Monitor.EgrSystem -> R.string.monitor_egr
    Monitor.NmhcCatalyst -> R.string.monitor_nmhc_catalyst
    Monitor.NoxAftertreatment -> R.string.monitor_nox
    Monitor.BoostPressure -> R.string.monitor_boost_pressure
    Monitor.ExhaustGasSensor -> R.string.monitor_exhaust_gas_sensor
    Monitor.ParticulateFilter -> R.string.monitor_particulate_filter
    Monitor.EgrVvtSystem -> R.string.monitor_egr_vvt
}

@Composable
fun codeMeaning(code: DtcCode, make: String?): String = LocalResources.current.codeMeaning(code, make)

fun Resources.codeMeaning(code: DtcCode, make: String?): String = CodeMeanings.of(code, make).let { meaning ->
    listed(meaning) ?: getString(if (meaning is CodeMeaning.MakerSpecific) R.string.code_meaning_maker_specific else R.string.code_meaning_unknown)
}

@Composable
fun printedMeaning(code: DtcCode, make: String?): String = LocalResources.current.listed(CodeMeanings.of(code, make)) ?: stringResource(R.string.share_scan_maker_code)

private fun Resources.listed(meaning: CodeMeaning): String? = when (meaning) {
    is CodeMeaning.Known -> meaning.text
    is CodeMeaning.MakerKnown -> getString(R.string.code_meaning_maker_listed, meaning.text, meaning.family.said)
    is CodeMeaning.MakerSpecific, CodeMeaning.Unknown -> null
}
