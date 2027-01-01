// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.healthimport

import uniffi.core_ffi.DailyMetric
import uniffi.core_ffi.DailyValue
import java.time.Instant
import java.time.ZoneId

internal data class TimeInterval(val start: Instant, val end: Instant)

internal interface DistanceSource {
    suspend fun cyclingSessions(window: ImportWindow): List<TimeInterval>
    suspend fun dailyDistance(window: ImportWindow): List<DailyValue>
    suspend fun distance(interval: TimeInterval): Double?
}

internal suspend fun readDistances(
    source: DistanceSource,
    window: ImportWindow,
    exerciseAllowed: Boolean,
): List<DailyValue>? {
    if (!exerciseAllowed) return null
    val sessions = source.cyclingSessions(window)
    val dailyTotals = source.dailyDistance(window)
    val cycling = mutableMapOf<Long, Double>()
    for (interval in mergeIntervals(sessions, window).flatMap { splitAtMidnight(it, window.zone) }) {
        val distance = source.distance(interval) ?: continue
        val day = interval.start.atZone(window.zone).toLocalDate().toEpochDay()
        cycling[day] = (cycling[day] ?: 0.0) + distance
    }

    return dailyTotals.map { total ->
        total.copy(value = (total.value - (cycling[total.day] ?: 0.0)).coerceAtLeast(0.0))
    } + cycling.map { (day, distance) -> DailyValue(day, DailyMetric.CYCLING_DISTANCE, distance) }
}

private fun mergeIntervals(sessions: List<TimeInterval>, window: ImportWindow): List<TimeInterval> {
    val merged = mutableListOf<TimeInterval>()
    val intervals = sessions.map { TimeInterval(maxOf(it.start, window.start), minOf(it.end, window.end)) }
        .filter { it.start < it.end }
        .sortedBy { it.start }

    for (interval in intervals) {
        val latest = merged.lastOrNull()
        if (latest != null && interval.start <= latest.end) {
            merged[merged.lastIndex] = TimeInterval(latest.start, maxOf(latest.end, interval.end))
        } else {
            merged += interval
        }
    }
    return merged
}

private fun splitAtMidnight(interval: TimeInterval, zone: ZoneId): List<TimeInterval> = buildList {
    var start = interval.start
    while (start < interval.end) {
        val midnight = start.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant()
        val end = minOf(midnight, interval.end)
        add(TimeInterval(start, end))
        start = end
    }
}
