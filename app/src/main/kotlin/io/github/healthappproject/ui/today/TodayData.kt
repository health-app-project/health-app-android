// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.today

import io.github.healthappproject.core.HealthDatabaseStore
import uniffi.core_ffi.DailyMetric
import uniffi.core_ffi.DailyValue
import uniffi.core_ffi.WeightMeasurement
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.roundToLong

private const val WEEK_DAYS = 7L
private const val UNITS_PER_KILO = 1000.0

internal data class StepDay(val date: LocalDate, val count: Long?)

internal data class TodayWeight(val kilograms: Double, val date: LocalDate)

internal class TodayData(
    val date: LocalDate,
    dailyValues: List<DailyValue>,
    latestWeight: WeightMeasurement?,
    zone: ZoneId,
    val hasStoredData: Boolean,
    lastImportMs: Long?,
) {
    private val currentValues = dailyValues.filter { it.day == date.toEpochDay() }.associate { it.metric to it.value }
    val stepDays = dailyValues.filter { it.metric == DailyMetric.STEPS }.associate { it.day to it.value.roundToLong() }
        .let { counts ->
            (WEEK_DAYS - 1 downTo 0).map { offset ->
                val day = date.minusDays(offset)
                StepDay(day, counts[day.toEpochDay()])
            }
        }

    val weight = latestWeight?.let { record ->
        val measuredZone = record.zoneOffsetSeconds?.let(ZoneOffset::ofTotalSeconds) ?: zone
        val measuredDate = Instant.ofEpochMilli(record.measuredAtUtcMs).atZone(measuredZone).toLocalDate()
        TodayWeight(record.grams.toDouble() / UNITS_PER_KILO, measuredDate)
    }

    val lastImport = lastImportMs?.let { Instant.ofEpochMilli(it).atZone(zone) }

    fun amount(metric: DailyMetric): Double? = currentValues[metric]

    fun kilometers(metric: DailyMetric): Double? = amount(metric)?.div(UNITS_PER_KILO)
}

internal suspend fun HealthDatabaseStore.readToday(date: LocalDate, zone: ZoneId): TodayData =
    withDatabase { database ->
        TodayData(
            date,
            database.readDaily(date.minusDays(WEEK_DAYS - 1).toEpochDay(), date.plusDays(1).toEpochDay()),
            database.latestWeight(),
            zone,
            database.hasHealthData(),
            database.lastImport(null),
        )
    }
