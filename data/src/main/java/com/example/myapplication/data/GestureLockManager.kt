package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest

private const val PREFS_NAME = "gesture_lock_prefs"
private const val KEY_GESTURE = "gesture_password"
private const val KEY_SETUP_STEP = "setup_step"
private const val KEY_FIRST_GESTURE = "first_gesture"
private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
private const val KEY_LOCKOUT_UNTIL = "lockout_until"
private const val KEY_LAST_FAILED_TIME = "last_failed_time"

private const val MAX_FAILED_ATTEMPTS = 5
private const val LOCKOUT_DURATION_MS = 30 * 1000L

object GestureLockManager {
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        prefs = EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    val isGestureSet: Boolean
        get() = prefs.getString(KEY_GESTURE, null) != null

    private var _isLocked = true
    val isLocked: Boolean get() = _isLocked

    private var _hasUnlockedThisSession = false
    val hasUnlockedThisSession: Boolean get() = _hasUnlockedThisSession

    private var _failedAttempts = 0
    val failedAttempts: Int get() = _failedAttempts

    val isLockedOut: Boolean
        get() {
            val lockoutUntil = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
            return lockoutUntil > 0L && System.currentTimeMillis() < lockoutUntil.toLong()
        }

    val remainingLockoutSeconds: Long
        get() {
            val lockoutUntil: Long = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
            val remaining: Long = lockoutUntil - System.currentTimeMillis()
            return if (remaining > 0L) remaining / 1000L else 0L
        }

    fun setUnlocked() {
        _isLocked = false
        _hasUnlockedThisSession = true
        resetFailedAttempts()
    }

    fun setLocked() {
        _isLocked = true
    }

    fun resetUnlockState() {
        _hasUnlockedThisSession = false
    }

    fun resetFailedAttempts() {
        _failedAttempts = 0
        prefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
    }

    private fun gestureToBytes(gesture: List<Int>): ByteArray {
        val combined = gesture.joinToString(",")
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(combined.toByteArray(Charsets.UTF_8))
    }

    private fun gestureToDisplayString(gesture: List<Int>): String {
        return gesture.joinToString("-")
    }

    fun saveGesture(gesture: List<Int>) {
        val hashBytes = gestureToBytes(gesture)
        val hashHex = hashBytes.joinToString("") { "%02x".format(it) }
        prefs.edit().putString(KEY_GESTURE, hashHex).apply()
        // 注意：不再存储明文手势图案，只存储哈希用于验证
        // 这样做更安全，防止攻击者通过提取明文图案重建手势
        resetFailedAttempts()
    }

    fun verifyGesture(gesture: List<Int>): GestureVerifyResult {
        if (isLockedOut) {
            return GestureVerifyResult.LOCKED_OUT
        }

        val savedHash = prefs.getString(KEY_GESTURE, null) ?: return GestureVerifyResult.WRONG
        val hashBytes = gestureToBytes(gesture)
        val inputHash = hashBytes.joinToString("") { "%02x".format(it) }
        val isCorrect = inputHash == savedHash

        if (isCorrect) {
            resetFailedAttempts()
            return GestureVerifyResult.SUCCESS
        } else {
            _failedAttempts++
            prefs.edit().putInt(KEY_FAILED_ATTEMPTS, _failedAttempts).apply()

            if (_failedAttempts >= MAX_FAILED_ATTEMPTS) {
                val lockoutUntil = System.currentTimeMillis() + LOCKOUT_DURATION_MS
                prefs.edit().putLong(KEY_LOCKOUT_UNTIL, lockoutUntil).apply()
                return GestureVerifyResult.LOCKED_OUT
            }

            return GestureVerifyResult.WRONG
        }
    }

    fun clearGesture() {
        prefs.edit().clear().apply()
        _failedAttempts = 0
        _isLocked = true
    }

    fun getAttemptsRemaining(): Int {
        return (MAX_FAILED_ATTEMPTS - _failedAttempts).coerceAtLeast(0)
    }

    val maxAttempts: Int get() = MAX_FAILED_ATTEMPTS
}

enum class GestureVerifyResult {
    SUCCESS,
    WRONG,
    LOCKED_OUT
}
