// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.health

import io.github.healthappproject.core.HealthDatabaseStore
import io.github.healthappproject.healthimport.ImportSummary
import uniffi.core_ffi.DailyMetric
import uniffi.core_ffi.DailyValue
import uniffi.core_ffi.WeightMeasurement
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

internal data class MetricDay(val date: LocalDate, val value: Double?)

internal data class WeightPoint(val kilograms: Double, val date: LocalDate, val instant: Instant)

internal data class StoredWeights(val latest: WeightMeasurement?, val recent: List<WeightMeasurement>)

internal class HealthSnapshot(
    val date: LocalDate,
    dailyValues: List<DailyValue>,
    storedWeights: StoredWeights,
    val zone: ZoneId,
    val hasStoredData: Boolean,
    lastImportMs: Long?,
) {
    private val window = HistoryPeriod.MONTH.startDate(date).toEpochDay()..date.toEpochDay()
    private val values = dailyValues.filter { it.day in window }.groupBy(DailyValue::metric)
        .mapValues { (_, rows) -> rows.associate { it.day to it.value } }
    private val weightHistory = storedWeights.recent.map { it.toWeightPoint(zone) }

    val weight = storedWeights.latest?.toWeightPoint(zone)
    val lastImport = lastImportMs?.let { Instant.ofEpochMilli(it).atZone(zone) }

    fun amount(metric: DailyMetric): Double? = values[metric]?.get(date.toEpochDay())

    fun displayedToday(metric: HealthMetric, summary: ImportSummary?): Double? {
        val kind = metric.counterKind ?: return metric.dailyMetric?.let(::amount)
        val days = values[metric.dailyMetric].orEmpty()
        val value = days[date.toEpochDay()]
        val authorized = summary?.canRead(kind) ?: true
        return value ?: 0.0.takeIf { authorized && days.isNotEmpty() }
    }

    fun days(metric: HealthMetric, period: HistoryPeriod, summary: ImportSummary?): List<MetricDay> {
        val recorded = values[metric.dailyMetric].orEmpty()
        val todayValue = displayedToday(metric, summary)
        return period.dates(date).map { day ->
            MetricDay(day, if (day == date) todayValue else recorded[day.toEpochDay()])
        }
    }

    fun weights(period: HistoryPeriod): List<WeightPoint> {
        val start = period.startDate(date).atStartOfDay(zone).toInstant()
        return weightHistory.filter { it.instant >= start }
    }
}

private fun WeightMeasurement.toWeightPoint(zone: ZoneId): WeightPoint {
    val instant = Instant.ofEpochMilli(measuredAtUtcMs)
    val measuredZone = zoneOffsetSeconds?.let(ZoneOffset::ofTotalSeconds) ?: zone
    return WeightPoint(grams.toDouble() / UNITS_PER_KILO, instant.atZone(measuredZone).toLocalDate(), instant)
}

internal suspend fun HealthDatabaseStore.readHealthSnapshot(date: LocalDate, zone: ZoneId): HealthSnapshot =
    withDatabase { database ->
        val start = HistoryPeriod.MONTH.startDate(date)
        val end = date.plusDays(1)
        val startMs = start.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = end.atStartOfDay(zone).toInstant().toEpochMilli()
        HealthSnapshot(
            date,
            database.readDaily(start.toEpochDay(), end.toEpochDay()),
            StoredWeights(database.latestWeight(), database.readWeights(startMs, endMs)),
            zone,
            database.hasHealthData(),
            database.lastImport(null),
        )
    }
