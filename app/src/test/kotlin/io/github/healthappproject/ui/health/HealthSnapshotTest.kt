// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.health

import io.github.healthappproject.healthimport.HealthConnectStatus
import io.github.healthappproject.healthimport.HealthReadPermissions
import io.github.healthappproject.healthimport.ImportSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uniffi.core_ffi.DailyMetric
import uniffi.core_ffi.DailyValue
import uniffi.core_ffi.ImportKind
import uniffi.core_ffi.Measurement
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class HealthSnapshotTest {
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
        assertNull(data.latestMeasurement(MeasurementType.WEIGHT))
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

        val days = data.days(HealthMetric.STEPS, HistoryPeriod.WEEK, null)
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

        val unavailable = ImportSummary(HealthConnectStatus.UNAVAILABLE)
        val days = data.days(HealthMetric.CALORIES, HistoryPeriod.MONTH, unavailable)
        assertEquals((29L downTo 0).map(today::minusDays), days.map(MetricDay::date))
        assertEquals(listOf(days.first(), days[27]), days.filter { it.value != null })
        assertEquals(50.0, days.first().value)
        assertEquals(0.0, days[27].value)
    }

    @Test
    fun displaysAnOldWeightOnTheRecordedLocalDate() {
        val time = Instant.parse("2025-01-03T23:15:00Z")
        val sample = Measurement(1, time.toEpochMilli(), 72_400.0, null, 3600)
        val data = snapshot(emptyList(), sample)

        assertEquals(MeasurementPoint(sample, LocalDate.of(2025, 1, 4)), data.latestMeasurement(MeasurementType.WEIGHT))
    }

    @Test
    fun retainsWeightInstantsAndFiltersTheWeekFromTheLoadedMonth() {
        val month = today.minusDays(29).atStartOfDay().toInstant(ZoneOffset.UTC)
        val week = today.minusDays(6).atStartOfDay().toInstant(ZoneOffset.UTC)
        val samples = listOf(month, week.minusMillis(1), week, week.plusSeconds(600))
            .mapIndexed { index, instant ->
                Measurement(
                    index.toLong(),
                    instant.toEpochMilli(),
                    72_000.0,
                    null,
                    null,
                )
            }
        val data = snapshot(emptyList(), weightRecords = samples)

        assertEquals(
            samples.map { Instant.ofEpochMilli(it.measuredAtUtcMs) },
            data.measurements(MeasurementType.WEIGHT, HistoryPeriod.MONTH).map(MeasurementPoint::instant),
        )
        assertEquals(
            listOf(week, week.plusSeconds(600)),
            data.measurements(MeasurementType.WEIGHT, HistoryPeriod.WEEK).map(MeasurementPoint::instant),
        )
    }

    @Test
    fun showsZeroForAuthorizedCountersThatHaveReceivedDataDuringTheMonth() {
        val day = today.toEpochDay()
        val counters = listOf(HealthMetric.STEPS, HealthMetric.CALORIES, HealthMetric.WALK_RUN, HealthMetric.CYCLING)
        val data = snapshot(counters.map { DailyValue(day - 8, requireNotNull(it.dailyMetric), 25.0) })
        val granted = ImportSummary(HealthConnectStatus.AVAILABLE)

        for (metric in counters) {
            assertEquals(0.0, data.displayedToday(metric, granted))
            assertEquals(0.0, data.displayedToday(metric, null))
            val week = data.days(metric, HistoryPeriod.WEEK, granted)
            assertEquals(List(6) { null } + 0.0, week.map(MetricDay::value))
            assertEquals(1, week.count { it.value != null })
            assertNull(data.days(metric, HistoryPeriod.MONTH, granted).first().value)
        }
    }

    @Test
    fun keepsMissingValuesWhenAccessOrARecentObservationIsAbsent() {
        val day = today.toEpochDay()
        val previous = snapshot(listOf(DailyValue(day - 1, DailyMetric.STEPS, 25.0)))
        val old = snapshot(listOf(DailyValue(day - 30, DailyMetric.STEPS, 25.0)))
        val granted = ImportSummary(HealthConnectStatus.AVAILABLE)
        val denied = granted.copy(missingPermissions = setOf(HealthReadPermissions.byKind.getValue(ImportKind.STEPS)))
        val unavailable = ImportSummary(HealthConnectStatus.UNAVAILABLE)

        assertNull(old.displayedToday(HealthMetric.STEPS, granted))
        assertNull(previous.displayedToday(HealthMetric.CYCLING, granted))
        assertNull(previous.displayedToday(HealthMetric.STEPS, denied))
        assertNull(previous.displayedToday(HealthMetric.STEPS, unavailable))
        assertNull(previous.days(HealthMetric.STEPS, HistoryPeriod.WEEK, denied).last().value)
        assertNull(previous.days(HealthMetric.CYCLING, HistoryPeriod.WEEK, granted).last().value)
    }

    @Test
    fun requiresBothDistancePermissionsForTheDisplayedZero() {
        val day = today.toEpochDay()
        val data = snapshot(
            listOf(
                DailyValue(day - 1, DailyMetric.CYCLING_DISTANCE, 1000.0),
                DailyValue(day - 1, DailyMetric.NON_CYCLING_DISTANCE, 2000.0),
            ),
        )
        val exerciseMissing = ImportSummary(
            HealthConnectStatus.AVAILABLE,
            missingPermissions = setOf(HealthReadPermissions.exercisePermission),
        )
        val distanceMissing = exerciseMissing.copy(
            missingPermissions = setOf(HealthReadPermissions.byKind.getValue(ImportKind.DISTANCE)),
        )

        for (metric in listOf(HealthMetric.WALK_RUN, HealthMetric.CYCLING)) {
            assertNull(data.displayedToday(metric, exerciseMissing))
            assertNull(data.displayedToday(metric, distanceMissing))
        }
    }

    @Test
    fun keepsRecordedZerosAndReadingsAndNeverSynthesizesHeartOrWeight() {
        val day = today.toEpochDay()
        val data = snapshot(
            listOf(
                DailyValue(day, DailyMetric.STEPS, 0.0),
                DailyValue(day - 1, DailyMetric.STEPS, 0.0),
                DailyValue(day, DailyMetric.CYCLING_DISTANCE, 4500.0),
                DailyValue(day - 1, DailyMetric.HEART_RATE_AVERAGE, 80.0),
            ),
        )
        val unavailable = ImportSummary(HealthConnectStatus.UNAVAILABLE)

        assertEquals(0.0, data.displayedToday(HealthMetric.STEPS, unavailable))
        val stepValues = data.days(
            HealthMetric.STEPS,
            HistoryPeriod.WEEK,
            unavailable,
        ).takeLast(2).map(MetricDay::value)
        assertEquals(listOf(0.0, 0.0), stepValues)
        assertEquals(4500.0, data.displayedToday(HealthMetric.CYCLING, unavailable))
        assertNull(data.displayedToday(HealthMetric.HEART, null))
        assertNull(data.latestMeasurement(MeasurementType.WEIGHT))
    }

    @Test
    fun listsOnlyTheThirtyNewestHeightsEvenWhenTheLatestIsOld() {
        val current = today.atStartOfDay().toInstant(ZoneOffset.UTC)
        val samples = List(35) { index ->
            Measurement(index.toLong(), current.minusSeconds(86_400L * (100 - index)).toEpochMilli(), 1.78, null, null)
        }
        val data = HealthSnapshot(
            today,
            emptyList(),
            mapOf(MeasurementType.HEIGHT to StoredMeasurements(samples.last(), samples)),
            ZoneOffset.UTC,
            hasStoredData = true,
            lastImportMs = null,
        )

        assertEquals(samples.last(), data.latestMeasurement(MeasurementType.HEIGHT)?.record)
        assertEquals(
            samples.takeLast(30),
            data.measurements(MeasurementType.HEIGHT, HistoryPeriod.WEEK).map { it.record },
        )
    }

    private fun snapshot(
        values: List<DailyValue>,
        weight: Measurement? = null,
        weightRecords: List<Measurement> = emptyList(),
    ): HealthSnapshot = HealthSnapshot(
        today,
        values,
        mapOf(MeasurementType.WEIGHT to StoredMeasurements(weight, weightRecords)),
        ZoneOffset.UTC,
        hasStoredData = values.isNotEmpty() || weight != null,
        lastImportMs = null,
    )
}
