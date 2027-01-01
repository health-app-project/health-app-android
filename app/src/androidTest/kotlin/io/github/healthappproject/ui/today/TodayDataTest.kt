// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.today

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

        assertEquals(1.25, data.kilometers(DailyMetric.NON_CYCLING_DISTANCE))
        assertEquals(0.0, data.kilometers(DailyMetric.CYCLING_DISTANCE))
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

        assertEquals((6L downTo 0).map(today::minusDays), data.stepDays.map(StepDay::date))
        assertEquals(listOf(50L, null, 100L, null, null, null, 200L), data.stepDays.map(StepDay::count))
    }

    @Test
    fun displaysAnOldWeightOnTheRecordedLocalDate() {
        val sample = WeightMeasurement(1, Instant.parse("2025-01-03T23:15:00Z").toEpochMilli(), 72_400u, null, 3600)
        val data = snapshot(emptyList(), sample)

        assertEquals(TodayWeight(72.4, LocalDate.of(2025, 1, 4)), data.weight)
    }

    private fun snapshot(values: List<DailyValue>, weight: WeightMeasurement? = null): TodayData = TodayData(
        today,
        values,
        weight,
        ZoneOffset.UTC,
        hasStoredData = values.isNotEmpty() || weight != null,
        lastImportMs = null,
    )
}
