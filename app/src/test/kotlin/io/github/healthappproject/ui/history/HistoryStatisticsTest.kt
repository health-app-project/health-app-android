// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.history

import io.github.healthappproject.ui.health.MetricDay
import io.github.healthappproject.ui.health.WeightPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class HistoryStatisticsTest {
    private val firstDay = LocalDate.of(2027, 1, 1)

    @Test
    fun averagesOnlyRecordedCompletedDaysAndCountsARecordedZero() {
        val days = listOf(null, 10.0, 0.0, 20.0, null, 400.0).mapIndexed { index, value ->
            MetricDay(firstDay.plusDays(index.toLong()), value)
        }
        assertEquals(DailyMean(10.0, 3), completedDayMean(days))
    }

    @Test
    fun hasNoAverageIfOnlyTodayOrNoDayHasData() {
        val yesterday = MetricDay(firstDay, null)
        assertNull(completedDayMean(emptyList()))
        assertNull(completedDayMean(listOf(yesterday, MetricDay(firstDay.plusDays(1), null))))
        assertNull(completedDayMean(listOf(yesterday, MetricDay(firstDay.plusDays(1), 500.0))))
    }

    @Test
    fun showsTodayWhenOnlyTodayHasAValue() {
        val today = MetricDay(firstDay.plusDays(1), 500.0)
        assertEquals(CounterHeadline(500.0), counterHeadline(listOf(MetricDay(firstDay, null), today)))
        assertNull(counterHeadline(listOf(today.copy(value = null))))
    }

    @Test
    fun keepsOnlyValuesInTheListAndIgnoresTodaysDisplayedZeroInTheMean() {
        val cycling = MetricDay(firstDay, 2000.0)
        val missing = MetricDay(firstDay.plusDays(1), null)
        val recordedZero = MetricDay(firstDay.plusDays(2), 0.0)
        val today = MetricDay(firstDay.plusDays(3), 0.0)
        val days = listOf(cycling, missing, recordedZero, today)

        assertEquals(
            listOf(cycling.date to 2000.0, recordedZero.date to 0.0, today.date to 0.0),
            counterRows(days),
        )
        assertEquals(DailyMean(1000.0, 2), completedDayMean(days))
        assertEquals(completedDayMean(days), completedDayMean(days.dropLast(1) + today.copy(value = null)))
        assertEquals(emptyList<Pair<LocalDate, Double>>(), counterRows(listOf(missing)))
    }

    @Test
    fun centersTheMinimumWeightSpanOnASinglePointOrEqualReadings() {
        val sample = WeightPoint(72.5, firstDay, Instant.EPOCH)
        val range = WeightRange(71.5, 73.5)
        assertEquals(range, weightRange(listOf(sample)))
        assertEquals(range, weightRange(listOf(sample, sample.copy(instant = Instant.EPOCH.plusSeconds(900)))))
    }

    @Test
    fun usesActualExtremesWhenTheyCoverTheMinimumSpan() {
        val sample = WeightPoint(72.5, firstDay, Instant.EPOCH)
        assertEquals(
            WeightRange(70.0, 73.0),
            weightRange(listOf(sample, sample.copy(kilograms = 70.0), sample.copy(kilograms = 73.0))),
        )
        assertNull(weightRange(emptyList()))
    }
}
