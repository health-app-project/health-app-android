// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.healthimport

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import uniffi.core_ffi.DailyMetric
import uniffi.core_ffi.DailyValue
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class HealthImportTest {
    private val zone = ZoneId.of("Europe/Paris")
    private val firstDay = LocalDate.parse("2026-03-28")
    private val secondDay = firstDay.plusDays(1)
    private val window = ImportWindow(firstDay, at(secondDay.plusDays(1), 0), zone)

    @Test
    fun subtractsOneRideFromTheDailyTotal() = testOnDevice {
        val ride = TimeInterval(at(firstDay, 8), at(firstDay, 9))
        val source = TestDistances(listOf(ride), listOf(total(firstDay, 9_000.0)), mapOf(ride to 5_000.0))

        val values = distances(source)

        assertEquals(listOf(ride), source.requests)
        assertEquals(5_000.0, values.amount(firstDay, DailyMetric.CYCLING_DISTANCE))
        assertEquals(4_000.0, values.amount(firstDay, DailyMetric.NON_CYCLING_DISTANCE))
    }

    @Test
    fun mergesOverlapsAndClipsASessionThatStartedBeforeTheWindow() = testOnDevice {
        val merged = TimeInterval(window.start, at(firstDay, 3))
        val sessions = listOf(
            TimeInterval(at(firstDay, 1), merged.end),
            TimeInterval(at(firstDay.minusDays(1), 23), at(firstDay, 2)),
        )
        val source = TestDistances(sessions, listOf(total(firstDay, 2_000.0)), mapOf(merged to 2_100.0))

        val values = distances(source)

        assertEquals(listOf(merged), source.requests)
        assertEquals(2_100.0, values.amount(firstDay, DailyMetric.CYCLING_DISTANCE))
        assertEquals(0.0, values.amount(firstDay, DailyMetric.NON_CYCLING_DISTANCE))
    }

    @Test
    fun splitsARideAtLocalMidnight() = testOnDevice {
        val midnight = at(secondDay, 0)
        val evening = TimeInterval(at(firstDay, 23), midnight)
        val morning = TimeInterval(midnight, at(secondDay, 4))
        val source = TestDistances(
            listOf(TimeInterval(evening.start, morning.end)),
            listOf(total(firstDay, 6_000.0), total(secondDay, 7_000.0)),
            mapOf(evening to 2_000.0, morning to 3_000.0),
        )

        val values = distances(source)

        assertEquals(listOf(evening, morning), source.requests)
        assertEquals(2_000.0, values.amount(firstDay, DailyMetric.CYCLING_DISTANCE))
        assertEquals(3_000.0, values.amount(secondDay, DailyMetric.CYCLING_DISTANCE))
        assertEquals(4_000.0, values.amount(firstDay, DailyMetric.NON_CYCLING_DISTANCE))
        assertEquals(4_000.0, values.amount(secondDay, DailyMetric.NON_CYCLING_DISTANCE))
    }

    @Test
    fun skipsBothDistancesWhenExercisePermissionIsDenied() = testOnDevice {
        val source = TestDistances(emptyList(), listOf(total(firstDay, 2_000.0)), emptyMap())
        assertNull(readDistances(source, window, exerciseAllowed = false))
        assertFalse(source.sessionsRead)
        assertFalse(source.totalRead)
    }

    @Test
    fun skipsBothDistancesWhenReadingSessionsFails() = testOnDevice {
        val source = TestDistances(null, listOf(total(firstDay, 2_000.0)), emptyMap())
        assertNull(attemptImport { distances(source) })
        assertTrue(source.sessionsRead)
        assertFalse(source.totalRead)
    }

    @Test
    fun leavesAnUnobservedCyclingDistanceAbsent() = testOnDevice {
        val ride = TimeInterval(at(firstDay, 8), at(firstDay, 9))
        val source = TestDistances(listOf(ride), listOf(total(firstDay, 9_000.0)), emptyMap())
        val values = distances(source)
        assertNull(values.amount(firstDay, DailyMetric.CYCLING_DISTANCE))
        assertEquals(9_000.0, values.amount(firstDay, DailyMetric.NON_CYCLING_DISTANCE))
    }

    @Test
    fun usesHistoryOnlyWhenPermittedAndKeepsRecentDaysInTheWindow() {
        val now = at(secondDay, 12)
        val older = secondDay.minusDays(45)
        val lastImportMs = at(older, 10).toEpochMilli()
        val historical = importWindow(now, zone, lastImportMs, historyAllowed = true, historyImported = true)
        val firstImport = importWindow(now, zone, null, historyAllowed = false, historyImported = false)
        val permissionRemoved = importWindow(now, zone, lastImportMs, historyAllowed = false, historyImported = true)
        assertEquals(secondDay.minusDays(29), firstImport.startDay)
        assertEquals(older, historical.startDay)
        assertEquals(lastImportMs, historical.firstMeasurementMs)
        assertEquals(secondDay.minusDays(29), permissionRemoved.startDay)
    }

    @Test
    fun usesTheFullWindowWhenHistoryIsGrantedAfterAPreviousImport() {
        val previousImportMs = at(firstDay, 12).toEpochMilli()
        val window = importWindow(
            at(secondDay, 12),
            zone,
            previousImportMs,
            historyAllowed = true,
            historyImported = false,
        )

        assertTrue(window.fullHistory)
        assertEquals(Long.MIN_VALUE, window.firstMeasurementMs)
    }

    @Test
    fun splitsLongHistoryIntoAdjacentMidnightAlignedRequests() {
        val since = LocalDate.of(2000, 1, 1)
        val end = firstDay.atTime(12, 0)
        val ranges = dailyAggregateRanges(since, end).toList()

        assertTrue(ranges.size > 1)
        assertEquals(since.atStartOfDay(), ranges.first().first)
        assertEquals(end, ranges.last().second)
        val bounded = ranges.all { (start, stop) ->
            start == start.toLocalDate().atStartOfDay() && stop <= start.plusDays(365)
        }
        assertTrue(bounded)
        assertTrue(ranges.zipWithNext().all { (left, right) -> left.second == right.first })
    }

    @Test
    fun acceptsAnEmptyContinuationTokenFromTheStandaloneProvider() {
        assertNull(nextPageToken(null, null))
        assertNull(nextPageToken(null, ""))
        assertNull(nextPageToken("first", ""))
        assertEquals("second", nextPageToken("first", "second"))
        assertThrows(IllegalStateException::class.java) { nextPageToken("first", "first") }
    }

    private suspend fun distances(source: DistanceSource) = requireNotNull(
        readDistances(source, window, exerciseAllowed = true),
    )

    private fun total(day: LocalDate, meters: Double) = DailyValue(
        day.toEpochDay(),
        DailyMetric.NON_CYCLING_DISTANCE,
        meters,
    )

    private fun List<DailyValue>.amount(day: LocalDate, metric: DailyMetric) =
        singleOrNull { it.day == day.toEpochDay() && it.metric == metric }?.value

    private fun at(day: LocalDate, hour: Int): Instant = day.atTime(hour, 0).atZone(zone).toInstant()

    @Suppress("detekt:ForbiddenMethodCall")
    private fun testOnDevice(test: suspend () -> Unit) = runBlocking { test() }

    private class TestDistances(
        private val sessions: List<TimeInterval>?,
        private val totals: List<DailyValue>,
        private val measured: Map<TimeInterval, Double>,
    ) : DistanceSource {
        val requests = mutableListOf<TimeInterval>()
        var sessionsRead = false
            private set
        var totalRead = false
            private set

        override suspend fun cyclingSessions(window: ImportWindow): List<TimeInterval> {
            sessionsRead = true
            return sessions ?: throw SecurityException("Synthetic exercise permission failure")
        }

        override suspend fun dailyDistance(window: ImportWindow): List<DailyValue> {
            totalRead = true
            return totals
        }

        override suspend fun distance(interval: TimeInterval): Double? {
            requests += interval
            return measured[interval]
        }
    }
}
