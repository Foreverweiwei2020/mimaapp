package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.SecureRandom

private const val DB_KEY_PREFS_NAME = "db_key_prefs"
private const val KEY_DB_KEY = "db_encryption_key"

/**
 * Manages AES-256 database encryption keys stored in EncryptedSharedPreferences.
 * The generated passphrase is used with SQLCipher to encrypt the Room database.
 */
@Suppress("UNUSED")
object DatabaseKeyManager {
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        prefs = EncryptedSharedPreferences.create(
            context,
            DB_KEY_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    /**
     * Returns a 32-byte passphrase for database encryption.
     * The passphrase is stored securely in EncryptedSharedPreferences and used with
     * SQLCipher to encrypt the Room database via [AppDatabase].
     */
    fun getPassphrase(): ByteArray {
        val storedKey = prefs.getString(KEY_DB_KEY, null)
        return if (storedKey != null && storedKey.isNotBlank()) {
            try {
                Base64.decode(storedKey, Base64.NO_WRAP).also {
                    if (it.size < 16) throw IllegalArgumentException("Key too short")
                    AppLogger.d("DatabaseKeyManager: using existing encryption key (${it.size} bytes)")
                }
            } catch (e: Exception) {
                AppLogger.e("DatabaseKeyManager: stored key is invalid, regenerating", e)
                prefs.edit().remove(KEY_DB_KEY).apply()
                generateAndStoreKey()
            }
        } else {
            AppLogger.d("DatabaseKeyManager: no existing key found, generating new one")
            generateAndStoreKey()
        }
    }

    private fun generateAndStoreKey(): ByteArray {
        val secureRandom = SecureRandom()
        val keyBytes = ByteArray(32)
        secureRandom.nextBytes(keyBytes)

        val encoded = Base64.encodeToString(keyBytes, Base64.NO_WRAP)
        prefs.edit().putString(KEY_DB_KEY, encoded).apply()

        AppLogger.d("DatabaseKeyManager: generated new 32-byte encryption key")
        return keyBytes
    }
}
