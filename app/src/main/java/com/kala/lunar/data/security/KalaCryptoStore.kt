package com.kala.lunar.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Wraps the SQLCipher database passphrase and local encrypted safety snapshots
 * using a hardware-backed (when available) AndroidKeyStore AES-256-GCM master key.
 */
@Singleton
class KalaCryptoStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        gen.init(spec)
        return gen.generateKey()
    }

    fun getOrCreateDatabasePassphrase(): ByteArray {
        val stored = prefs.getString(KEY_WRAPPED_DB_PASS, null)
        if (stored != null) {
            runCatching { return decryptBytes(Base64.decode(stored, Base64.NO_WRAP)) }
        }
        val fresh = ByteArray(32)
        SecureRandom().nextBytes(fresh)
        // Store hex string bytes (64 ASCII chars) so SQLCipher handles cleanly across JNI/ATTACH
        val hexBytes = fresh.joinToString("") { "%02x".format(it) }.toByteArray(Charsets.UTF_8)
        val wrapped = encryptBytes(hexBytes)
        prefs.edit().putString(KEY_WRAPPED_DB_PASS, Base64.encodeToString(wrapped, Base64.NO_WRAP)).commit()
        return hexBytes
    }

    fun encryptBytes(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plain)
        return ByteArray(1 + iv.size + ciphertext.size).also { out ->
            out[0] = iv.size.toByte()
            System.arraycopy(iv, 0, out, 1, iv.size)
            System.arraycopy(ciphertext, 0, out, 1 + iv.size, ciphertext.size)
        }
    }

    fun decryptBytes(blob: ByteArray): ByteArray {
        require(blob.size > 13) { "Encrypted payload is truncated." }
        val ivLen = blob[0].toInt() and 0xFF
        require(ivLen in 12..16 && blob.size > 1 + ivLen) { "Invalid IV header." }
        val iv = blob.copyOfRange(1, 1 + ivLen)
        val ciphertext = blob.copyOfRange(1 + ivLen, blob.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext)
    }

    fun getOrCreateE2eeSyncKeyBase64(): String {
        val existing = prefs.getString(KEY_E2EE_SYNC, null)
        if (!existing.isNullOrBlank()) {
            runCatching { return String(decryptBytes(Base64.decode(existing, Base64.NO_WRAP)), Charsets.UTF_8) }
        }
        val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val b64 = Base64.encodeToString(raw, Base64.NO_WRAP)
        setE2eeSyncKeyBase64(b64)
        return b64
    }

    fun setE2eeSyncKeyBase64(keyBase64: String) {
        val wrapped = encryptBytes(keyBase64.trim().toByteArray(Charsets.UTF_8))
        prefs.edit().putString(KEY_E2EE_SYNC, Base64.encodeToString(wrapped, Base64.NO_WRAP)).apply()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "kala_master_key_v1"
        private const val PREFS_NAME = "kala_sec_prefs"
        private const val KEY_WRAPPED_DB_PASS = "wrapped_db_pass_v1"
        private const val KEY_E2EE_SYNC = "wrapped_e2ee_sync_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
