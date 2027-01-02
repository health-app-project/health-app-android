// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.health

import io.github.healthappproject.ui.measurement.restoreManualMeasurement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uniffi.core_ffi.ImportKind
import uniffi.core_ffi.Measurement
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class MeasurementTypeTest {
    private val now = Instant.parse("2026-12-09T01:15:00Z")

    @Test
    fun acceptsTheDecimalSeparatorsWithoutLosingGrams() {
        val weight = HealthMetric.WEIGHT
        for (text in listOf("32,3", "32.3", "٣٢٫٣")) {
            assertEquals(32_300.0, weight.parseMeasurement(text, '٫').value)
        }
        assertEquals(20_000.0, weight.parseMeasurement("20").value)
        assertEquals(400_000.0, weight.parseMeasurement("400,0").value)
        assertEquals(0.5, HealthMetric.HEIGHT.parseMeasurement("50").value)
        assertEquals(2.5, HealthMetric.HEIGHT.parseMeasurement("250").value)
    }

    @Test
    fun rejectsOutOfRangeValuesAndImproperPrecision() {
        val weight = HealthMetric.WEIGHT
        val height = HealthMetric.HEIGHT
        for (text in listOf("19,9", "400.1", "-20")) {
            assertEquals(MeasurementValueError.LIMITS, weight.parseMeasurement(text).error)
        }
        for (text in listOf("49", "251")) {
            assertEquals(MeasurementValueError.LIMITS, height.parseMeasurement(text).error)
        }
        assertEquals(MeasurementValueError.FORMAT, weight.parseMeasurement("72,42").error)
        assertEquals(MeasurementValueError.FORMAT, height.parseMeasurement("178.0").error)
        assertEquals(MeasurementValueError.FORMAT, height.parseMeasurement("tall").error)
        assertEquals(ParsedMeasurement(), weight.parseMeasurement("   "))
        assertNull(height.parseMeasurement("").value)
    }

    @Test
    fun usesTheCurrentInstantForTheLocalTodayAndNoonForAPastDayOnEitherSideOfUtc() {
        val west = ZoneId.of("America/Los_Angeles")
        val east = ZoneId.of("Asia/Tokyo")
        val westToday = LocalDate.of(2026, 12, 8)
        val eastToday = westToday.plusDays(1)

        assertEquals(MeasurementMoment(now, -28_800), measurementMoment(westToday, now, west))
        assertEquals(MeasurementMoment(now, 32_400), measurementMoment(eastToday, now, east))
        assertEquals(
            MeasurementMoment(Instant.parse("2026-12-07T20:00:00Z"), -28_800),
            measurementMoment(westToday.minusDays(1), now, west),
        )
        assertEquals(
            MeasurementMoment(Instant.parse("2026-12-08T03:00:00Z"), 32_400),
            measurementMoment(eastToday.minusDays(1), now, east),
        )
        assertEquals(westToday, calendarDate(calendarMillis(westToday)))
        assertEquals(eastToday, calendarDate(calendarMillis(eastToday)))
    }

    @Test
    fun preservesTheOriginalTimeAndOffsetWhenEditingAnUnchangedDate() {
        val instant = Instant.parse("2025-03-02T03:42:00Z")
        val date = LocalDate.of(2025, 3, 1)
        val original = MeasurementPoint(Measurement(1, instant.toEpochMilli(), 1.78, null, -18_000), date)
        for (offset in listOf(-18_000, null)) {
            val point = original.copy(record = original.record.copy(zoneOffsetSeconds = offset))
            assertEquals(MeasurementMoment(instant, offset), measurementMoment(date, now, ZoneOffset.UTC, point))
        }
        val newDate = LocalDate.of(2026, 12, 8)
        assertEquals(
            MeasurementMoment(newDate.atTime(12, 0).toInstant(ZoneOffset.UTC), 0),
            measurementMoment(newDate, now, ZoneOffset.UTC, original),
        )
    }

    @Test
    fun undoAddsTheOriginalValueInstantAndOffset() {
        val original = Measurement(42, now.toEpochMilli(), 72_504.0, null, -18_000)
        var calls = 0
        restoreManualMeasurement(ImportKind.WEIGHT, original) { kind, instant, offset, value ->
            calls++
            assertEquals(ImportKind.WEIGHT, kind)
            assertEquals(original.measuredAtUtcMs, instant)
            assertEquals(original.zoneOffsetSeconds, offset)
            assertEquals(original.value, value, 0.0)
        }
        assertEquals(1, calls)
    }
}
