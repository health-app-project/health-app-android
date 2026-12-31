// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.core

import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.security.KeyStore
import java.util.UUID

class DatabaseKeyStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "database-key-test-${UUID.randomUUID()}"
    private val storedFile = File(context.noBackupFilesDir, "$name.bin")

    @After
    fun removeTestKey() {
        storedFile.delete()
        File(context.noBackupFilesDir, "$name.tmp").delete()
        deleteWrappingKey()
    }

    @Test
    fun rereadsTheSameKeyFromANewInstance() = runTestOnDevice {
        val first = newStore().withKey { it.copyOf() }
        try {
            newStore().withKey { reloaded ->
                assertTrue("The reloaded key must match", first.contentEquals(reloaded))
            }
        } finally {
            first.fill(0)
        }
    }

    @Test
    fun storesOnlyTheVersionIvAndCiphertext() = runTestOnDevice {
        newStore().withKey { key ->
            assertEquals(32, key.size)
            val stored = storedFile.readBytes()
            assertEquals(61, stored.size)
            assertEquals(1, stored[0].toInt())
            val containsPlaintext = (0..stored.size - key.size).any { offset ->
                key.indices.all { index -> stored[offset + index] == key[index] }
            }
            assertFalse("The stored file must not contain the plaintext key", containsPlaintext)
        }
    }

    @Test
    fun rejectsAlteredCiphertextWithoutReplacingTheFile() {
        runTestOnDevice { newStore().withKey { } }
        val altered = storedFile.readBytes()
        altered[altered.lastIndex] = (altered.last().toInt() xor 1).toByte()
        storedFile.writeBytes(altered)

        assertStoredKeyIsUnavailable(altered)
    }

    @Test
    fun keepsTheFileWhenTheKeystoreKeyIsMissing() {
        runTestOnDevice { newStore().withKey { } }
        val stored = storedFile.readBytes()
        deleteWrappingKey()

        assertStoredKeyIsUnavailable(stored)
    }

    @Test
    fun clearsThePlaintextWhenTheCallerThrows() {
        var observed: ByteArray? = null
        assertThrows(IllegalStateException::class.java) {
            runTestOnDevice {
                newStore().withKey { key ->
                    observed = key
                    error("Test callback failed")
                }
            }
        }
        assertTrue("The plaintext buffer must be cleared", requireNotNull(observed).all { it == 0.toByte() })
    }

    private fun assertStoredKeyIsUnavailable(expectedFile: ByteArray) {
        assertThrows(DatabaseKeyStoreException::class.java) {
            runTestOnDevice {
                newStore().withKey { fail("An unreadable record must never yield a key") }
            }
        }
        assertTrue("The stored file must remain intact", expectedFile.contentEquals(storedFile.readBytes()))
    }

    private fun newStore() = DatabaseKeyStore(context, File(context.noBackupFilesDir, "$name.db"), name)

    private fun deleteWrappingKey() {
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry("$name-wrapping")
    }

    @Suppress("detekt:ForbiddenMethodCall")
    private fun runTestOnDevice(test: suspend () -> Unit) = runBlocking { test() }
}
