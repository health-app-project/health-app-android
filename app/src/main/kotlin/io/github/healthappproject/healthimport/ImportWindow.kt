// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.healthimport

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

private const val RECENT_DAYS = 30L
private const val DAILY_AGGREGATE_BATCH_DAYS = 365L

internal class ImportWindow(
    val startDay: LocalDate,
    val end: Instant,
    val zone: ZoneId,
    val fullHistory: Boolean = false,
    private val measurementStartMs: Long? = null,
) {
    val start: Instant get() = startDay.atStartOfDay(zone).toInstant()
    val endLocal: LocalDateTime get() = end.atZone(zone).toLocalDateTime()
    val lastDay: LocalDate get() = end.minusNanos(1).atZone(zone).toLocalDate()
    val firstMeasurementMs get() = if (fullHistory) Long.MIN_VALUE else measurementStartMs ?: start.toEpochMilli()
}

internal fun importWindow(
    end: Instant,
    zone: ZoneId,
    lastImportMs: Long?,
    historyAllowed: Boolean,
    historyImported: Boolean,
): ImportWindow {
    val recent = end.atZone(zone).toLocalDate().minusDays(RECENT_DAYS - 1)
    if (historyAllowed && !historyImported) {
        return ImportWindow(LocalDate.MIN, end, zone, fullHistory = true)
    }
    val recentMs = recent.atStartOfDay(zone).toInstant().toEpochMilli()
    val firstMs = if (historyAllowed && lastImportMs != null) minOf(recentMs, lastImportMs) else recentMs
    val start = Instant.ofEpochMilli(firstMs).atZone(zone).toLocalDate()
    return ImportWindow(start, end, zone, measurementStartMs = firstMs)
}

internal fun dailyAggregateRanges(
    firstDay: LocalDate,
    end: LocalDateTime,
): Sequence<Pair<LocalDateTime, LocalDateTime>> = sequence {
    var start = firstDay.atStartOfDay()
    while (start < end) {
        // Health Connect limits the number of daily groups in a single request.
        val next = minOf(start.plusDays(DAILY_AGGREGATE_BATCH_DAYS), end)
        yield(start to next)
        start = next
    }
}
