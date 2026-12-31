// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.core

import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import uniffi.core_ffi.HealthDatabaseException
import java.io.File
import java.security.KeyStore
import java.util.UUID

class HealthDatabaseStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "health-database-test-${UUID.randomUUID()}"
    private val databaseFile = File(context.noBackupFilesDir, "$name.db")
    private val keyFile = File(context.noBackupFilesDir, "$name.bin")
    private val wrappingAlias = "$name-wrapping"

    @After
    fun removeTestDatabase() {
        databaseFile.delete()
        File(context.noBackupFilesDir, "$name.db-journal").delete()
        keyFile.delete()
        File(context.noBackupFilesDir, "$name.tmp").delete()
        androidKeyStore().deleteEntry(wrappingAlias)
    }

    @Test
    fun createsTheKeyAndDatabaseWhenBothAreMissing() = runTestOnDevice {
        assertFalse(keyFile.exists())
        assertFalse(databaseFile.exists())

        newStore().withDatabase { database ->
            assertTrue(database.readWeights(0, 100).isEmpty())
        }

        assertTrue(keyFile.isFile)
        assertTrue(databaseFile.length() > 0)
    }

    @Test
    fun recreatesOnlyTheDatabaseWhenTheKeyAlreadyExists() = runTestOnDevice {
        DatabaseKeyStore(context, databaseFile, name).withKey { }
        val storedKey = keyFile.readBytes()
        assertFalse(databaseFile.exists())

        newStore().withDatabase { database ->
            assertTrue(database.readWeights(0, 100).isEmpty())
        }

        assertTrue(databaseFile.length() > 0)
        assertTrue(storedKey.contentEquals(keyFile.readBytes()))
    }

    @Test
    fun readsTheSameMeasurementFromANewStore() = runTestOnDevice {
        val id = newStore().withDatabase { it.addWeight(MEASURED_AT, WEIGHT_GRAMS) }

        newStore().withDatabase { database ->
            val measurement = database.readWeights(MEASURED_AT, MEASURED_AT + 1).single()
            assertTrue(measurement.id == id)
            assertTrue(measurement.measuredAtUtcMs == MEASURED_AT)
            assertTrue(measurement.grams == WEIGHT_GRAMS)
        }
    }

    @Test
    fun keepsTheDatabaseIntactWhenTheKeyIsMissing() {
        runTestOnDevice { newStore().withDatabase { it.addWeight(MEASURED_AT, WEIGHT_GRAMS) } }
        assertTrue(keyFile.delete())
        androidKeyStore().deleteEntry(wrappingAlias)
        val storedDatabase = databaseFile.readBytes()

        assertThrows(DatabaseKeyStoreException::class.java) {
            runTestOnDevice { newStore().withDatabase { } }
        }

        assertFalse(keyFile.exists())
        assertFalse(androidKeyStore().containsAlias(wrappingAlias))
        assertTrue(storedDatabase.contentEquals(databaseFile.readBytes()))
    }

    @Test
    fun keepsAnAlteredDatabaseIntactWhenOpeningFails() {
        runTestOnDevice { newStore().withDatabase { it.addWeight(MEASURED_AT, WEIGHT_GRAMS) } }
        val altered = databaseFile.readBytes()
        val offset = altered.size / 2
        altered[offset] = (altered[offset].toInt() xor 1).toByte()
        databaseFile.writeBytes(altered)
        val storedKey = keyFile.readBytes()

        assertThrows(HealthDatabaseException.Unreadable::class.java) {
            runTestOnDevice { newStore().withDatabase { } }
        }

        assertTrue(altered.contentEquals(databaseFile.readBytes()))
        assertTrue(storedKey.contentEquals(keyFile.readBytes()))
    }

    private fun newStore() = HealthDatabaseStore(context, databaseFile.name, name)

    private fun androidKeyStore() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    @Suppress("detekt:ForbiddenMethodCall")
    private fun runTestOnDevice(test: suspend () -> Unit) = runBlocking { test() }

    private companion object {
        private const val MEASURED_AT = 50L
        private const val WEIGHT_GRAMS = 72_504u
    }
}
