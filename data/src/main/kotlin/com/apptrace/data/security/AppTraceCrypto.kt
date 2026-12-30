package com.apptrace.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import java.io.File
import java.security.KeyStore
import java.security.NoSuchProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts and decrypts AppTrace's private persisted files (index JSONs & HTTP bodies)
 * at rest using **Android Keystore AES-256-GCM**.
 *
 * File format (when encrypted):
 * `[6-byte magic "ATENC1"][12-byte GCM IV][AES-GCM ciphertext + 128-bit auth tag]`
 *
 * Security guarantees:
 * - Fails closed on Android runtime if Keystore encryption fails or is unavailable,
 *   preventing silent plaintext leakage to disk.
 * - Handles invalidated Keystore keys gracefully by attempting key regeneration.
 * - Handles corrupted ciphertext or authentication tag mismatches safely without crashing.
 * - On JVM unit test environments (where `AndroidKeyStore` is absent), transparently
 *   operates in raw byte mode for test simplicity.
 */
internal object AppTraceCrypto {
    private const val TAG = "AppTraceCrypto"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "apptrace_storage_aes256_gcm"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private val MAGIC = byteArrayOf(
        'A'.code.toByte(),
        'T'.code.toByte(),
        'E'.code.toByte(),
        'N'.code.toByte(),
        'C'.code.toByte(),
        '1'.code.toByte(),
    )

    @Volatile
    private var cachedKey: SecretKey? = null

    @Volatile
    private var isJvmUnitTestEnvironment = false

    /**
     * Encrypts [content] and atomically writes it to [file].
     * Fails closed if encryption fails on an Android device to avoid plaintext leakage.
     */
    fun writeTextEncryptedAtomically(file: File, content: String): Boolean {
        val plainBytes = content.toByteArray(Charsets.UTF_8)
        val payload = encryptOrNull(plainBytes) ?: return false
        return runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeBytes(payload)
            if (!tmp.renameTo(file)) {
                file.writeBytes(payload)
                tmp.delete()
            }
            true
        }.getOrElse { err ->
            Log.e(TAG, "Failed atomic file write to ${file.name}: ${err.message}")
            false
        }
    }

    /**
     * Decrypts text from [file], handling legacy unencrypted files, key invalidation,
     * and corrupted ciphertext safely without throwing exceptions.
     */
    fun readTextDecrypted(file: File): String {
        return runCatching {
            if (!file.exists()) return ""
            val raw = file.readBytes()
            if (raw.isEmpty()) return ""

            if (!hasMagicHeader(bytes = raw)) {
                // Legacy unencrypted file or JVM test environment
                return raw.toString(Charsets.UTF_8)
            }

            val key = getOrCreateKey() ?: return ""
            decryptWithKey(key = key, raw = raw)
        }.getOrElse { err ->
            Log.w(TAG, "Decryption failed for ${file.name}: ${err.message}")
            ""
        }
    }

    private fun encryptOrNull(plainBytes: ByteArray): ByteArray? {
        val key = getOrCreateKey()
        if (key == null && !isJvmUnitTestEnvironment) {
            Log.e(TAG, "Android Keystore unavailable; refusing to persist unencrypted data to disk.")
            return null
        }
        if (key == null) {
            // JVM unit test fallback
            return plainBytes
        }

        return runCatching {
            encryptWithKey(key = key, plainBytes = plainBytes)
        }.onFailure { err ->
            Log.e(TAG, "Encryption failed: ${err.message}")
        }.getOrNull()
    }

    /**
     * Encrypts [plainBytes] using a provider-generated GCM IV so Android Keystore keys with
     * `randomizedEncryptionRequired = true` do not reject the call.
     */
    internal fun encryptWithKey(key: SecretKey, plainBytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        check(iv != null && iv.size == GCM_IV_BYTES) {
            "Unexpected GCM IV length: ${iv?.size}"
        }
        val encrypted = cipher.doFinal(plainBytes)
        return ByteArray(MAGIC.size + iv.size + encrypted.size).apply {
            System.arraycopy(MAGIC, 0, this, 0, MAGIC.size)
            System.arraycopy(iv, 0, this, MAGIC.size, iv.size)
            System.arraycopy(encrypted, 0, this, MAGIC.size + iv.size, encrypted.size)
        }
    }

    /** Decrypts an `ATENC1`-framed payload produced by [encryptWithKey]. */
    internal fun decryptWithKey(key: SecretKey, raw: ByteArray): String {
        val ivStart = MAGIC.size
        val ctStart = ivStart + GCM_IV_BYTES
        if (raw.size <= ctStart) return ""

        val iv = raw.copyOfRange(ivStart, ctStart)
        val cipherBytes = raw.copyOfRange(ctStart, raw.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(cipherBytes).toString(Charsets.UTF_8)
    }

    private fun hasMagicHeader(bytes: ByteArray): Boolean {
        if (bytes.size < MAGIC.size) return false
        for (i in MAGIC.indices) {
            if (bytes[i] != MAGIC[i]) return false
        }
        return true
    }

    private fun getOrCreateKey(): SecretKey? {
        cachedKey?.let { return it }
        if (isJvmUnitTestEnvironment) return null

        return synchronized(this) {
            cachedKey?.let { return@synchronized it }
            if (isJvmUnitTestEnvironment) return@synchronized null

            runCatching {
                val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
                val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
                if (existing != null) {
                    cachedKey = existing
                    return@runCatching existing
                }
                generateNewKey(keyStore)
            }.getOrElse { err ->
                // Check if this is a non-Android JVM unit test environment
                if (err is ClassNotFoundException || err is NoSuchProviderException || err.message?.contains("AndroidKeyStore") == true) {
                    isJvmUnitTestEnvironment = true
                    null
                } else {
                    Log.e(TAG, "Failed to load/generate Keystore key: ${err.message}")
                    // Attempt key recovery if existing key was invalidated
                    runCatching {
                        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
                        keyStore.deleteEntry(KEY_ALIAS)
                        generateNewKey(keyStore)
                    }.getOrNull()
                }
            }
        }
    }

    private fun generateNewKey(keyStore: KeyStore): SecretKey {
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_PROVIDER,
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey().also { cachedKey = it }
    }

    /** Reset state for unit testing. */
    internal fun resetForTesting() {
        synchronized(this) {
            cachedKey = null
            isJvmUnitTestEnvironment = false
        }
    }
}
