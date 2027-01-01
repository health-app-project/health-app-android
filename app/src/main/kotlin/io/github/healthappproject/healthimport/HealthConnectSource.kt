// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.healthimport

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Length
import uniffi.core_ffi.DailyMetric
import uniffi.core_ffi.DailyValue
import uniffi.core_ffi.ImportKind
import uniffi.core_ffi.ImportedMeasurement
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneOffset
import kotlin.math.roundToLong
import kotlin.reflect.KClass

internal class HealthConnectSource(private val client: HealthConnectClient) : DistanceSource {
    suspend fun daily(kind: ImportKind, window: ImportWindow): List<DailyValue> = when (kind) {
        ImportKind.STEPS -> aggregateDays(
            window,
            mapOf(DailyMetric.STEPS to StepsRecord.COUNT_TOTAL),
            StepsRecord::class,
            StepsRecord::startTime,
        )

        ImportKind.ACTIVE_CALORIES -> aggregateDays(
            window,
            mapOf(DailyMetric.ACTIVE_CALORIES to ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
            ActiveCaloriesBurnedRecord::class,
            ActiveCaloriesBurnedRecord::startTime,
        )

        ImportKind.HEART_RATE -> aggregateDays(
            window,
            mapOf(
                DailyMetric.HEART_RATE_MIN to HeartRateRecord.BPM_MIN,
                DailyMetric.HEART_RATE_AVERAGE to HeartRateRecord.BPM_AVG,
                DailyMetric.HEART_RATE_MAX to HeartRateRecord.BPM_MAX,
            ),
            HeartRateRecord::class,
            HeartRateRecord::startTime,
        )

        else -> error("An unsupported daily import type was requested.")
    }

    override suspend fun dailyDistance(window: ImportWindow): List<DailyValue> = aggregateDays(
        window,
        mapOf(DailyMetric.NON_CYCLING_DISTANCE to DistanceRecord.DISTANCE_TOTAL),
        DistanceRecord::class,
        DistanceRecord::startTime,
    )

    override suspend fun distance(interval: TimeInterval): Double? = client.aggregate(
        AggregateRequest(setOf(DistanceRecord.DISTANCE_TOTAL), TimeRangeFilter.between(interval.start, interval.end)),
    )[DistanceRecord.DISTANCE_TOTAL]?.inMeters

    override suspend fun cyclingSessions(window: ImportWindow): List<TimeInterval> {
        // A session can start before the import window. The provider limits this read to permitted history.
        return readPages(ExerciseSessionRecord::class, TimeRangeFilter.before(window.end))
            .filter { it.endTime > window.start && it.exerciseType in cyclingTypes }
            .map { TimeInterval(it.startTime, it.endTime) }
    }

    suspend fun measurements(kind: ImportKind, window: ImportWindow): List<ImportedMeasurement> {
        val filter = if (window.fullHistory) {
            TimeRangeFilter.before(window.end)
        } else {
            TimeRangeFilter.between(Instant.ofEpochMilli(window.firstMeasurementMs), window.end)
        }
        val measurements = when (kind) {
            ImportKind.WEIGHT -> readPages(WeightRecord::class, filter).map {
                ImportedMeasurement(
                    it.metadata.id,
                    it.time.toEpochMilli(),
                    it.zoneOffset?.totalSeconds,
                    it.weight.inGrams.roundToLong().toDouble(),
                )
            }

            ImportKind.HEIGHT -> readPages(HeightRecord::class, filter).map {
                ImportedMeasurement(
                    it.metadata.id,
                    it.time.toEpochMilli(),
                    it.zoneOffset?.totalSeconds,
                    it.height.inMeters,
                )
            }

            else -> error("An unsupported measurement import type was requested.")
        }
        return measurements.filter { it.measuredAtUtcMs in window.firstMeasurementMs until window.end.toEpochMilli() }
    }

    private suspend fun <T : Record> aggregateDays(
        window: ImportWindow,
        metrics: Map<DailyMetric, AggregateMetric<*>>,
        recordType: KClass<T>,
        recordStart: (T) -> Instant,
    ): List<DailyValue> {
        val firstDay = if (window.fullHistory) {
            earliestDay(recordType, recordStart, window.end) ?: return emptyList()
        } else {
            window.startDay
        }
        val requestedMetrics = metrics.values.toSet()
        return buildList {
            for ((start, end) in dailyAggregateRanges(firstDay, window.endLocal)) {
                val request = AggregateGroupByPeriodRequest(
                    requestedMetrics,
                    TimeRangeFilter.between(start, end),
                    Period.ofDays(1),
                )
                for (day in client.aggregateGroupByPeriod(request)) {
                    val date = day.startTime.toLocalDate().toEpochDay()
                    val values = metrics.mapNotNull { (metric, healthMetric) ->
                        numericValue(day.result[healthMetric])?.let { DailyValue(date, metric, it) }
                    }
                    addAll(values)
                }
            }
        }
    }

    private suspend fun <T : Record> earliestDay(
        recordType: KClass<T>,
        recordStart: (T) -> Instant,
        until: Instant,
    ): LocalDate? {
        // Anchor period buckets at midnight even when the SDK's unbounded start is not midnight.
        val first = client.readRecords(ReadRecordsRequest(recordType, TimeRangeFilter.before(until), pageSize = 1))
            .records.firstOrNull()
        return first?.let(recordStart)?.atOffset(ZoneOffset.MIN)?.toLocalDate()
    }

    private suspend fun <T : Record> readPages(type: KClass<T>, filter: TimeRangeFilter): List<T> = buildList {
        var token: String? = null
        do {
            val page = client.readRecords(ReadRecordsRequest(type, filter, pageToken = token))
            addAll(page.records)
            token = nextPageToken(token, page.pageToken)
        } while (token != null)
    }

    private fun numericValue(value: Any?): Double? = when (value) {
        is Number -> value.toDouble()
        is Energy -> value.inKilocalories
        is Length -> value.inMeters
        else -> null
    }

    private companion object {
        val cyclingTypes = setOf(
            ExerciseSessionRecord.EXERCISE_TYPE_BIKING,
            ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY,
        )
    }
}

internal fun nextPageToken(previous: String?, returned: String?): String? {
    // The standalone provider's protobuf response uses an empty string when no token is present.
    val next = returned?.takeUnless(String::isEmpty)
    check(next == null || next != previous) { "Health Connect did not advance to the next page." }
    return next
}
