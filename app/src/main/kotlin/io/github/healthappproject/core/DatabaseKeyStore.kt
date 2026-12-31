// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.NoSuchFileException
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.BasicFileAttributes
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal class DatabaseKeyStoreException(message: String, cause: Throwable? = null) : Exception(message, cause)

internal class DatabaseKeyStore(
    context: Context,
    private val databaseFile: File,
    private val name: String,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val appContext = context.applicationContext
    private val alias = "$name-wrapping"

    /** Supplies the key on an IO thread and clears its bytes when [useKey] returns or throws. */
    suspend fun <T> withKey(useKey: (ByteArray) -> T): T = withContext(ioDispatcher) {
        val key = synchronized(storageLock) { loadOrCreate() }
        try {
            useKey(key)
        } finally {
            key.fill(0)
        }
    }

    private fun loadOrCreate(): ByteArray {
        val file = File(appContext.noBackupFilesDir, "$name.bin")
        val stored = readRecord(file)
        if (stored == null) ensureDatabaseIsAbsent()
        return try {
            val wrappingKey = readWrappingKey()
            if (stored == null) {
                createKey(file, wrappingKey ?: generateWrappingKey())
            } else {
                decrypt(stored, wrappingKey)
            }
        } catch (error: GeneralSecurityException) {
            throw DatabaseKeyStoreException("Cannot unlock the database key with Android Keystore.", error)
        } catch (error: ProviderException) {
            throw DatabaseKeyStoreException("Android Keystore could not protect or unlock the database key.", error)
        }
    }

    private fun ensureDatabaseIsAbsent() {
        try {
            Files.readAttributes(databaseFile.toPath(), BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS)
        } catch (_: NoSuchFileException) {
            return
        } catch (error: IOException) {
            throw DatabaseKeyStoreException("Cannot check whether the local database exists.", error)
        }
        throw DatabaseKeyStoreException("The local database exists but its protected key is missing.")
    }

    private fun readWrappingKey(): SecretKey? = try {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        keyStore.getKey(alias, null) as? SecretKey
    } catch (error: IOException) {
        throw DatabaseKeyStoreException("Cannot load Android Keystore.", error)
    }

    private fun readRecord(file: File): ByteArray? = try {
        DataInputStream(Files.newInputStream(file.toPath())).use { input ->
            val record = ByteArray(RECORD_SIZE)
            input.readFully(record)
            if (input.read() != -1) {
                throw DatabaseKeyStoreException("The stored database key has an invalid size.")
            }
            record
        }
    } catch (_: NoSuchFileException) {
        null
    } catch (error: IOException) {
        throw DatabaseKeyStoreException("Cannot read the stored database key.", error)
    }

    private fun decrypt(record: ByteArray, wrappingKey: SecretKey?): ByteArray {
        if (record[0] != FORMAT_VERSION) {
            throw DatabaseKeyStoreException("The stored database key has an unsupported format version.")
        }
        if (wrappingKey == null) {
            throw DatabaseKeyStoreException("The Keystore key for the stored database key is missing.")
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val parameters = GCMParameterSpec(TAG_SIZE * Byte.SIZE_BITS, record, 1, IV_SIZE)
        cipher.init(Cipher.DECRYPT_MODE, wrappingKey, parameters)
        cipher.updateAAD(record, 0, 1)
        return cipher.doFinal(record, CIPHERTEXT_OFFSET, CIPHERTEXT_SIZE)
    }

    private fun createKey(file: File, wrappingKey: SecretKey): ByteArray {
        val key = HealthCore.newDatabaseKey()
        var stored = false
        try {
            check(key.size == KEY_SIZE) { "The core returned an invalid database key length." }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, wrappingKey)
            cipher.updateAAD(byteArrayOf(FORMAT_VERSION))
            val iv = cipher.iv
            check(iv.size == IV_SIZE) { "Android Keystore returned an invalid initialization vector length." }
            writeRecord(file, iv, cipher.doFinal(key))
            stored = true
            return key
        } finally {
            if (!stored) key.fill(0)
        }
    }

    private fun writeRecord(file: File, iv: ByteArray, encryptedKey: ByteArray) {
        val temporary = File(file.parentFile, "$name.tmp")
        try {
            FileOutputStream(temporary).use { output ->
                output.write(FORMAT_VERSION.toInt())
                output.write(iv)
                output.write(encryptedKey)
                output.fd.sync()
            }
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } catch (error: IOException) {
            throw DatabaseKeyStoreException("Cannot save the protected database key.", error)
        } finally {
            temporary.delete()
        }
    }

    private fun generateWrappingKey(): SecretKey {
        val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(KEY_SIZE * Byte.SIZE_BITS)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(spec)
        return generator.generateKey()
    }

    private companion object {
        private val storageLock = Any()
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val FORMAT_VERSION: Byte = 1
        private const val KEY_SIZE = 32
        private const val IV_SIZE = 12
        private const val TAG_SIZE = 16
        private const val CIPHERTEXT_OFFSET = 1 + IV_SIZE
        private const val CIPHERTEXT_SIZE = KEY_SIZE + TAG_SIZE
        private const val RECORD_SIZE = CIPHERTEXT_OFFSET + CIPHERTEXT_SIZE
    }
}
