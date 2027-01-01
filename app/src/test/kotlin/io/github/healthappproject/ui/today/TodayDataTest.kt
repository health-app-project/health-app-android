// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.today

import io.github.healthappproject.ui.health.HistoryPeriod
import io.github.healthappproject.ui.health.MetricUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uniffi.core_ffi.DailyMetric
import uniffi.core_ffi.DailyValue
import uniffi.core_ffi.WeightMeasurement
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class TodayDataTest {
    private val today = LocalDate.of(2026, 12, 9)

    @Test
    fun leavesAbsentValuesAbsentAndKeepsRecordedZero() {
        val day = today.toEpochDay()
        val data = snapshot(
            listOf(
                DailyValue(day, DailyMetric.NON_CYCLING_DISTANCE, 1250.0),
                DailyValue(day, DailyMetric.CYCLING_DISTANCE, 0.0),
                DailyValue(day - 1, DailyMetric.ACTIVE_CALORIES, 200.0),
            ),
        )

        val distance = requireNotNull(data.amount(DailyMetric.NON_CYCLING_DISTANCE))
        assertEquals(1.25, MetricUnit.KILOMETERS.displayValue(distance), 0.0)
        assertEquals(0.0, data.amount(DailyMetric.CYCLING_DISTANCE))
        assertNull(data.amount(DailyMetric.ACTIVE_CALORIES))
        assertNull(data.amount(DailyMetric.HEART_RATE_AVERAGE))
        assertNull(data.weight)
    }

    @Test
    fun keepsMissingDaysInTheRightPositionInTheSevenDayWindow() {
        val day = today.toEpochDay()
        val data = snapshot(
            listOf(
                DailyValue(day - 7, DailyMetric.STEPS, 25.0),
                DailyValue(day - 6, DailyMetric.STEPS, 50.0),
                DailyValue(day - 4, DailyMetric.STEPS, 100.0),
                DailyValue(day, DailyMetric.STEPS, 200.0),
            ),
        )

        val days = data.days(DailyMetric.STEPS, HistoryPeriod.WEEK)
        assertEquals((6L downTo 0).map(today::minusDays), days.map(MetricDay::date))
        assertEquals(listOf(50.0, null, 100.0, null, null, null, 200.0), days.map(MetricDay::value))
    }

    @Test
    fun keepsAllThirtyDaysAndOnlyValuesForTheSelectedMetric() {
        val day = today.toEpochDay()
        val data = snapshot(
            listOf(
                DailyValue(day - 30, DailyMetric.ACTIVE_CALORIES, 250.0),
                DailyValue(day - 29, DailyMetric.ACTIVE_CALORIES, 50.0),
                DailyValue(day - 3, DailyMetric.STEPS, 70.0),
                DailyValue(day - 2, DailyMetric.ACTIVE_CALORIES, 0.0),
            ),
        )

        val days = data.days(DailyMetric.ACTIVE_CALORIES, HistoryPeriod.MONTH)
        assertEquals((29L downTo 0).map(today::minusDays), days.map(MetricDay::date))
        assertEquals(listOf(days.first(), days[27]), days.filter { it.value != null })
        assertEquals(50.0, days.first().value)
        assertEquals(0.0, days[27].value)
    }

    @Test
    fun displaysAnOldWeightOnTheRecordedLocalDate() {
        val time = Instant.parse("2025-01-03T23:15:00Z")
        val sample = WeightMeasurement(1, time.toEpochMilli(), 72_400u, null, 3600)
        val data = snapshot(emptyList(), sample)

        assertEquals(WeightPoint(72.4, LocalDate.of(2025, 1, 4), time), data.weight)
    }

    @Test
    fun retainsWeightInstantsAndFiltersTheWeekFromTheLoadedMonth() {
        val month = today.minusDays(29).atStartOfDay().toInstant(ZoneOffset.UTC)
        val week = today.minusDays(6).atStartOfDay().toInstant(ZoneOffset.UTC)
        val samples = listOf(month, week.minusMillis(1), week, week.plusSeconds(600))
            .mapIndexed { index, instant ->
                WeightMeasurement(
                    index.toLong(),
                    instant.toEpochMilli(),
                    72_000u,
                    null,
                    null,
                )
            }
        val data = snapshot(emptyList(), weightRecords = samples)

        assertEquals(
            samples.map { Instant.ofEpochMilli(it.measuredAtUtcMs) },
            data.weights(HistoryPeriod.MONTH).map(WeightPoint::instant),
        )
        assertEquals(listOf(week, week.plusSeconds(600)), data.weights(HistoryPeriod.WEEK).map(WeightPoint::instant))
    }

    private fun snapshot(
        values: List<DailyValue>,
        weight: WeightMeasurement? = null,
        weightRecords: List<WeightMeasurement> = emptyList(),
    ): TodayData = TodayData(
        today,
        values,
        StoredWeights(weight, weightRecords),
        ZoneOffset.UTC,
        hasStoredData = values.isNotEmpty() || weight != null,
        lastImportMs = null,
    )
}
