// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.healthappproject.R
import io.github.healthappproject.core.HealthDatabaseStore
import io.github.healthappproject.healthimport.ForegroundHealthImport
import io.github.healthappproject.healthimport.HealthConnectStatus
import io.github.healthappproject.healthimport.ImportSummary
import io.github.healthappproject.healthimport.attemptImport
import io.github.healthappproject.ui.health.HealthFormat
import io.github.healthappproject.ui.health.HealthMetric
import io.github.healthappproject.ui.health.HealthSnapshot
import io.github.healthappproject.ui.health.MeasurementPoint
import io.github.healthappproject.ui.health.measurementMoment
import io.github.healthappproject.ui.health.readHealthSnapshot
import io.github.healthappproject.ui.measurement.AddedMeasurement
import io.github.healthappproject.ui.measurement.MeasurementDraft
import io.github.healthappproject.ui.measurement.RemovedMeasurement
import io.github.healthappproject.ui.measurement.restoreManualMeasurement
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import uniffi.core_ffi.HealthDatabase
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal class HealthState(application: Application) : AndroidViewModel(application) {
    private val foregroundImport = ForegroundHealthImport(application)
    private val databaseStore = HealthDatabaseStore(application)
    private val databaseAccess = Mutex()
    private var importJob: Job? = null

    var snapshot by mutableStateOf<HealthSnapshot?>(null)
        private set
    var summary by mutableStateOf<ImportSummary?>(null)
        private set
    var importing by mutableStateOf(false)
        private set
    var draft by mutableStateOf<MeasurementDraft?>(null)
        private set
    var added by mutableStateOf<AddedMeasurement?>(null)
    var removed by mutableStateOf<RemovedMeasurement?>(null)
        private set
    var undoFailed by mutableStateOf(false)

    fun refreshImport() {
        if (importJob?.isActive == true) return
        importJob = viewModelScope.launch {
            importing = true
            databaseAccess.withLock {
                reloadSnapshot()
                summary = attemptImport { foregroundImport.refresh() }
                    ?: (summary ?: ImportSummary(HealthConnectStatus.AVAILABLE)).copy(failed = true)
                if (!reloadSnapshot()) summary = summary?.copy(failed = true)
            }
            importing = false
        }
    }

    fun pauseImport() {
        importJob?.cancel()
        importJob = null
        importing = false
    }

    fun openMeasurement(metric: HealthMetric, original: MeasurementPoint?, format: HealthFormat) {
        val date = original?.date ?: LocalDate.now()
        val input = original?.let { format.input(it.record.value, metric.unit) }.orEmpty()
        draft = MeasurementDraft(metric, original, date, input)
    }

    fun closeMeasurement() {
        if (draft?.saving != true) draft = null
    }

    fun saveMeasurement(value: Double) {
        val editor = draft ?: return
        val type = requireNotNull(editor.metric.measurement)
        val date = editor.date
        val stored = editor.storedValue(value)
        val moment = measurementMoment(date, Instant.now(), ZoneId.systemDefault(), editor.original)
        writeMeasurement(R.string.measurement_save_failed, write = {
            val timestamp = moment.instant.toEpochMilli()
            val original = editor.original
            if (original == null) {
                addMeasurement(type.kind, timestamp, moment.offsetSeconds, stored)
            } else {
                updateMeasurement(original.record.id, type.kind, timestamp, moment.offsetSeconds, stored)
            }
        }) {
            draft = null
            if (editor.original == null) added = AddedMeasurement(editor.metric, date)
        }
    }

    fun deleteMeasurement() {
        val editor = draft ?: return
        val original = editor.original ?: return
        writeMeasurement(R.string.measurement_delete_failed, { deleteMeasurement(original.record.id) }) {
            draft = null
            removed = RemovedMeasurement(editor.metric, original)
        }
    }

    fun dismissRemoval(removal: RemovedMeasurement) {
        if (removed == removal) removed = null
    }

    fun restoreMeasurement(removal: RemovedMeasurement) {
        val kind = requireNotNull(removal.metric.measurement).kind
        dismissRemoval(removal)
        viewModelScope.launch {
            val stored = modifyDatabase { restoreManualMeasurement(kind, removal.original.record) }
            if (!stored) undoFailed = true
        }
    }

    private fun writeMeasurement(error: Int, write: suspend HealthDatabase.() -> Unit, onSuccess: () -> Unit) {
        val editor = draft ?: return
        if (editor.saving) return
        editor.saving = true
        editor.error = null
        viewModelScope.launch {
            if (modifyDatabase(write)) onSuccess() else editor.error = error
            editor.saving = false
        }
    }

    private suspend fun modifyDatabase(write: suspend HealthDatabase.() -> Unit): Boolean = databaseAccess.withLock {
        val completed = attemptImport { databaseStore.withDatabase { it.write() } } != null
        if (completed) reloadSnapshot()
        completed
    }

    private suspend fun reloadSnapshot(): Boolean {
        val zone = ZoneId.systemDefault()
        val stored = attemptImport { databaseStore.readHealthSnapshot(LocalDate.now(zone), zone) } ?: return false
        snapshot = stored
        return true
    }
}
