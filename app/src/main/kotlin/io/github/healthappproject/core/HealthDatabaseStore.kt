// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.core

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.core_ffi.HealthDatabase
import java.io.File

internal class HealthDatabaseStore(
    context: Context,
    private val databaseName: String = "health.db",
    private val keyName: String = "database-key",
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val appContext = context.applicationContext

    /** Opens the database off the main thread and closes the handle when [useDatabase] ends. */
    suspend fun <T> withDatabase(useDatabase: suspend (HealthDatabase) -> T): T = withContext(ioDispatcher) {
        val file = File(appContext.noBackupFilesDir, databaseName)
        val keyStore = DatabaseKeyStore(appContext, file, keyName, ioDispatcher)
        val database = keyStore.withKey { HealthDatabase.open(file.absolutePath, it) }
        database.use { useDatabase(it) }
    }
}
