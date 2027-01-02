// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.measurement

import uniffi.core_ffi.HealthDatabase
import uniffi.core_ffi.ImportKind
import uniffi.core_ffi.Measurement

internal fun HealthDatabase.restoreManualMeasurement(kind: ImportKind, original: Measurement) {
    restoreManualMeasurement(kind, original) { restoredKind, instant, offset, value ->
        addMeasurement(restoredKind, instant, offset, value)
    }
}

internal fun restoreManualMeasurement(
    kind: ImportKind,
    original: Measurement,
    add: (ImportKind, Long, Int?, Double) -> Unit,
) {
    add(kind, original.measuredAtUtcMs, original.zoneOffsetSeconds, original.value)
}
