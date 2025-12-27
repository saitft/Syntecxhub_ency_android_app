package com.syntecxhub.encryptedchat.encryption

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import javax.crypto.SecretKey

/**
 * Secure Key Storage using Android EncryptedSharedPreferences
 *
 * SECURITY DISCUSSION:
 * ✓ EncryptedSharedPreferences provides hardware-backed encryption when available
 * ✓ Uses Master Key from Android Keystore
 * ✓ Better than plain SharedPreferences
 *
 * ⚠ RISKS & LIMITATIONS:
 * - Root users can still access app data
 * - Not suitable for extremely sensitive applications
 * - For production, consider additional server-side verification
 * - Keys could be extracted from memory during runtime
 * - Consider biometric authentication for additional security
 *
 * RECOMMENDATIONS FOR PRODUCTION:
 * 1. Use Android Keystore exclusively (not SharedPreferences)
 * 2. Implement biometric authentication for key access
 * 3. Use TLS with certificate pinning for server communication
 * 4. Implement key rotation policies
 * 5. Log access attempts and audit trails
 * 6. Consider end-to-end encryption with double ratchet (Signal protocol)
 */
class SecureKeyStorage(context: Context) {

    private val sharedPreferences = EncryptedSharedPreferences.create(
        context,
        "encrypted_keys",
        getMasterKey(context),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private fun getMasterKey(context: Context): MasterKey {
        return MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    /**
     * Store encryption key securely
     */
    fun storeKey(keyName: String, key: SecretKey) {
        val encryptionManager = EncryptionManager()
        val keyString = encryptionManager.keyToString(key)
        sharedPreferences.edit().putString(keyName, keyString).apply()
    }

    /**
     * Retrieve stored encryption key
     */
    fun getKey(keyName: String): SecretKey? {
        val keyString = sharedPreferences.getString(keyName, null) ?: return null
        return EncryptionManager().stringToKey(keyString)
    }

    /**
     * Check if key exists
     */
    fun hasKey(keyName: String): Boolean {
        return sharedPreferences.contains(keyName)
    }

    /**
     * Delete stored key
     */
    fun deleteKey(keyName: String) {
        sharedPreferences.edit().remove(keyName).apply()
    }

    /**
     * Clear all stored keys (use with caution)
     */
    fun clearAllKeys() {
        sharedPreferences.edit().clear().apply()
    }
}
