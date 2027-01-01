// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.healthimport

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

private const val RECENT_DAYS = 30L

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

internal fun importWindow(end: Instant, zone: ZoneId, lastImportMs: Long?, historyAllowed: Boolean): ImportWindow {
    val recent = end.atZone(zone).toLocalDate().minusDays(RECENT_DAYS - 1)
    if (historyAllowed && lastImportMs == null) {
        return ImportWindow(LocalDate.MIN, end, zone, fullHistory = true)
    }
    val recentMs = recent.atStartOfDay(zone).toInstant().toEpochMilli()
    val firstMs = if (historyAllowed && lastImportMs != null) minOf(recentMs, lastImportMs) else recentMs
    val start = Instant.ofEpochMilli(firstMs).atZone(zone).toLocalDate()
    return ImportWindow(start, end, zone, measurementStartMs = firstMs)
}
