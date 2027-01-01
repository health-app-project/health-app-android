// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.today

import io.github.healthappproject.core.HealthDatabaseStore
import io.github.healthappproject.ui.health.HistoryPeriod
import io.github.healthappproject.ui.health.UNITS_PER_KILO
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

internal class TodayData(
    val date: LocalDate,
    dailyValues: List<DailyValue>,
    storedWeights: StoredWeights,
    val zone: ZoneId,
    val hasStoredData: Boolean,
    lastImportMs: Long?,
) {
    private val values = dailyValues.groupBy(DailyValue::metric)
        .mapValues { (_, rows) -> rows.associate { it.day to it.value } }
    private val weightHistory = storedWeights.recent.map { it.toWeightPoint(zone) }

    val weight = storedWeights.latest?.toWeightPoint(zone)
    val lastImport = lastImportMs?.let { Instant.ofEpochMilli(it).atZone(zone) }

    fun amount(metric: DailyMetric): Double? = values[metric]?.get(date.toEpochDay())

    fun days(metric: DailyMetric, period: HistoryPeriod): List<MetricDay> = period.dates(date).map { day ->
        MetricDay(day, values[metric]?.get(day.toEpochDay()))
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

internal suspend fun HealthDatabaseStore.readToday(date: LocalDate, zone: ZoneId): TodayData =
    withDatabase { database ->
        val start = HistoryPeriod.MONTH.startDate(date)
        val end = date.plusDays(1)
        val startMs = start.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = end.atStartOfDay(zone).toInstant().toEpochMilli()
        TodayData(
            date,
            database.readDaily(start.toEpochDay(), end.toEpochDay()),
            StoredWeights(database.latestWeight(), database.readWeights(startMs, endMs)),
            zone,
            database.hasHealthData(),
            database.lastImport(null),
        )
    }
