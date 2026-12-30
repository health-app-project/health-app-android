// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.core

import uniffi.core_ffi.coreVersion
import uniffi.core_ffi.generateDatabaseKey

internal object HealthCore {
    fun version(): String = coreVersion()

    fun newDatabaseKey(): ByteArray = generateDatabaseKey()
}
