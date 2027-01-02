// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.healthimport

import android.content.Context
import androidx.annotation.StringRes
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import io.github.healthappproject.R
import io.github.healthappproject.core.HealthDatabaseStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import uniffi.core_ffi.HealthDatabase
import uniffi.core_ffi.ImportKind
import java.time.Clock
import java.time.ZoneId

internal enum class HealthConnectStatus(@param:StringRes val message: Int?) {
    AVAILABLE(null),
    INSTALL_OR_UPDATE(R.string.health_connect_install_or_update),
    UNAVAILABLE(R.string.health_connect_unavailable),
}

internal fun healthConnectStatus(context: Context): HealthConnectStatus =
    when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> HealthConnectStatus.AVAILABLE
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectStatus.INSTALL_OR_UPDATE
        else -> HealthConnectStatus.UNAVAILABLE
    }

internal data class ImportSummary(
    val status: HealthConnectStatus,
    val missingPermissions: Set<String> = emptySet(),
    val connected: Boolean = false,
    val failed: Boolean = false,
) {
    fun canRead(kind: ImportKind): Boolean = status == HealthConnectStatus.AVAILABLE &&
        HealthReadPermissions.byKind.getValue(kind) !in missingPermissions &&
        (kind != ImportKind.DISTANCE || HealthReadPermissions.exercisePermission !in missingPermissions)
}

internal object HealthReadPermissions {
    val byKind = mapOf(
        ImportKind.STEPS to HealthPermission.getReadPermission(StepsRecord::class),
        ImportKind.ACTIVE_CALORIES to HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        ImportKind.DISTANCE to HealthPermission.getReadPermission(DistanceRecord::class),
        ImportKind.HEART_RATE to HealthPermission.getReadPermission(HeartRateRecord::class),
        ImportKind.WEIGHT to HealthPermission.getReadPermission(WeightRecord::class),
        ImportKind.HEIGHT to HealthPermission.getReadPermission(HeightRecord::class),
    )
    val exercisePermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    const val HISTORY_PERMISSION = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY
}

internal class ForegroundHealthImport(context: Context, private val clock: Clock = Clock.systemUTC()) {
    private val appContext = context.applicationContext
    private val databaseStore = HealthDatabaseStore(appContext)

    suspend fun refresh(): ImportSummary {
        val status = healthConnectStatus(appContext)
        if (status != HealthConnectStatus.AVAILABLE) return ImportSummary(status)

        val client = HealthConnectClient.getOrCreate(appContext)
        val granted = client.permissionController.getGrantedPermissions()
        val historyStatus = client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY)
        val historyAvailable = historyStatus == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        val historyPermissions = if (historyAvailable) setOf(HealthReadPermissions.HISTORY_PERMISSION) else emptySet()
        val requested =
            HealthReadPermissions.byKind.values.toSet() + HealthReadPermissions.exercisePermission + historyPermissions
        val readable = HealthReadPermissions.byKind.filterValues { it in granted }.keys
        val summary = ImportSummary(status, missingPermissions = requested - granted, connected = readable.isNotEmpty())
        val source = HealthConnectSource(client)
        val startedAt = clock.instant()
        val zone = ZoneId.systemDefault()
        val historyAllowed = historyAvailable && HealthReadPermissions.HISTORY_PERMISSION in granted
        return databaseStore.withDatabase { database ->
            var failed = false
            for (kind in readable) {
                val imported = attemptImport {
                    val window = importWindow(
                        startedAt,
                        zone,
                        database.lastImport(kind),
                        historyAllowed,
                        database.hasImportedHistory(kind),
                    )
                    importType(database, source, kind, window, summary.canRead(ImportKind.DISTANCE))
                    true
                }
                if (imported == null) failed = true
            }
            summary.copy(failed = failed)
        }
    }

    private suspend fun importType(
        database: HealthDatabase,
        source: HealthConnectSource,
        kind: ImportKind,
        window: ImportWindow,
        exerciseAllowed: Boolean,
    ) {
        currentCoroutineContext().ensureActive()
        val importedAt = window.end.toEpochMilli()
        when (kind) {
            ImportKind.WEIGHT, ImportKind.HEIGHT -> {
                val values = source.measurements(kind, window)
                currentCoroutineContext().ensureActive()
                database.replaceMeasurements(
                    kind,
                    window.firstMeasurementMs,
                    importedAt,
                    values,
                    importedAt,
                    window.fullHistory,
                )
            }

            else -> {
                val values = if (kind == ImportKind.DISTANCE) {
                    readDistances(source, window, exerciseAllowed) ?: return
                } else {
                    source.daily(kind, window)
                }
                currentCoroutineContext().ensureActive()
                database.replaceDaily(
                    kind,
                    window.startDay.toEpochDay(),
                    window.lastDay.plusDays(1).toEpochDay(),
                    values,
                    importedAt,
                    window.fullHistory,
                )
            }
        }
    }
}

// Providers and the database can fail independently for each type. Keep system cancellation intact.
@Suppress("detekt:TooGenericExceptionCaught")
internal suspend fun <T> attemptImport(block: suspend () -> T): T? = try {
    block()
} catch (error: CancellationException) {
    throw error
} catch (_: Exception) {
    null
}
