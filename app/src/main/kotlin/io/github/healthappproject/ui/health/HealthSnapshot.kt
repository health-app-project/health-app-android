// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.health

import io.github.healthappproject.core.HealthDatabaseStore
import io.github.healthappproject.healthimport.ImportSummary
import uniffi.core_ffi.DailyMetric
import uniffi.core_ffi.DailyValue
import uniffi.core_ffi.Measurement
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

internal data class MetricDay(val date: LocalDate, val value: Double?)

internal data class MeasurementPoint(val record: Measurement, val date: LocalDate) {
    val instant: Instant get() = Instant.ofEpochMilli(record.measuredAtUtcMs)
    val isManual: Boolean get() = record.healthConnectId == null
    val moment: MeasurementMoment get() = MeasurementMoment(instant, record.zoneOffsetSeconds)
}

internal data class StoredMeasurements(val latest: Measurement?, val recent: List<Measurement>)

internal class HealthSnapshot(
    val date: LocalDate,
    dailyValues: List<DailyValue>,
    measurements: Map<MeasurementType, StoredMeasurements>,
    val zone: ZoneId,
    val hasStoredData: Boolean,
    lastImportMs: Long?,
) {
    private val window = HistoryPeriod.MONTH.startDate(date).toEpochDay()..date.toEpochDay()
    private val values = dailyValues.filter { it.day in window }.groupBy(DailyValue::metric)
        .mapValues { (_, rows) -> rows.associate { it.day to it.value } }
    private val latestMeasurements = measurements.mapValues { (_, rows) -> rows.latest?.toPoint(zone) }
    private val measurementHistory = measurements.mapValues { (type, rows) ->
        val recent = if (type.hasChart) rows.recent else rows.recent.takeLast(HistoryPeriod.MONTH.days)
        recent.map { it.toPoint(zone) }
    }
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

    fun latestMeasurement(type: MeasurementType): MeasurementPoint? = latestMeasurements[type]

    fun measurements(type: MeasurementType, period: HistoryPeriod): List<MeasurementPoint> {
        val rows = measurementHistory[type].orEmpty()
        if (!type.hasChart) return rows
        val start = period.startDate(date).atStartOfDay(zone).toInstant()
        return rows.filter { it.instant >= start }
    }
}

private fun Measurement.toPoint(zone: ZoneId): MeasurementPoint {
    val instant = Instant.ofEpochMilli(measuredAtUtcMs)
    val measuredZone = zoneOffsetSeconds?.let(ZoneOffset::ofTotalSeconds) ?: zone
    return MeasurementPoint(this, instant.atZone(measuredZone).toLocalDate())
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
            MeasurementType.entries.associateWith { type ->
                val recent = if (type.hasChart) {
                    database.readMeasurements(type.kind, startMs, endMs, null)
                } else {
                    database.readMeasurements(
                        type.kind,
                        Long.MIN_VALUE,
                        Long.MAX_VALUE,
                        HistoryPeriod.MONTH.days.toUInt(),
                    )
                }
                StoredMeasurements(database.latestMeasurement(type.kind), recent)
            },
            zone,
            database.hasHealthData(),
            database.lastImport(null),
        )
    }
