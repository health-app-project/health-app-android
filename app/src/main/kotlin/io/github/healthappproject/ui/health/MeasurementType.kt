// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.health

import androidx.annotation.StringRes
import io.github.healthappproject.R
import uniffi.core_ffi.ImportKind
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

private val weightLimits = 20..400
private val heightLimits = 50..250

internal enum class MeasurementType(
    val kind: ImportKind,
    val limits: IntRange,
    @param:StringRes val addTitle: Int,
    @param:StringRes val editTitle: Int,
    @param:StringRes val measuredLabel: Int,
    val hasChart: Boolean,
) {
    WEIGHT(
        ImportKind.WEIGHT,
        weightLimits,
        R.string.measurement_add_weight,
        R.string.measurement_edit_weight,
        R.string.today_weight_detail,
        hasChart = true,
    ),
    HEIGHT(
        ImportKind.HEIGHT,
        heightLimits,
        R.string.measurement_add_height,
        R.string.measurement_edit_height,
        R.string.measurement_height_detail,
        hasChart = false,
    ),
}

internal val editableMetrics get() = HealthMetric.entries.filter { it.measurement != null }

internal enum class MeasurementValueError { FORMAT, LIMITS }

internal data class ParsedMeasurement(val value: Double? = null, val error: MeasurementValueError? = null)

internal fun HealthMetric.parseMeasurement(text: String, decimalSeparator: Char = '.'): ParsedMeasurement {
    val type = requireNotNull(measurement)
    val input = text.trim()
    if (input.isEmpty()) return ParsedMeasurement()
    val normalized = input.map { character ->
        when (character) {
            ',', decimalSeparator -> '.'
            else -> character.digitToIntOrNull()?.digitToChar() ?: character
        }
    }.joinToString("")
    val parts = normalized.removePrefix("-").split('.')
    val value = normalized.toDoubleOrNull()
    val validFormat = parts.size <= 2 && parts.all { part -> part.all(Char::isDigit) }
    val validPrecision = parts.size != 2 || parts[1].length in 1..unit.decimalPlaces
    return when {
        value == null || !validFormat -> ParsedMeasurement(error = MeasurementValueError.FORMAT)

        value !in type.limits.first.toDouble()..type.limits.last.toDouble() ->
            ParsedMeasurement(error = MeasurementValueError.LIMITS)

        !validPrecision -> ParsedMeasurement(error = MeasurementValueError.FORMAT)

        else -> ParsedMeasurement(unit.storedValue(value))
    }
}

internal data class MeasurementMoment(val instant: Instant, val offsetSeconds: Int?)

internal fun measurementMoment(
    date: LocalDate,
    now: Instant,
    zone: ZoneId,
    original: MeasurementPoint? = null,
): MeasurementMoment {
    if (date == original?.date) return original.moment
    val current = now.atZone(zone)
    val measured = if (date == current.toLocalDate()) current else date.atTime(LocalTime.NOON).atZone(zone)
    return MeasurementMoment(measured.toInstant(), measured.offset.totalSeconds)
}

internal fun calendarMillis(date: LocalDate): Long = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun calendarDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atOffset(ZoneOffset.UTC).toLocalDate()
