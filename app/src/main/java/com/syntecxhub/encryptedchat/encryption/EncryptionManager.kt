package com.syntecxhub.encryptedchat.encryption

import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import java.security.SecureRandom

/**
 * AES Encryption/Decryption Manager
 * Handles all cryptographic operations for message encryption
 *
 * Security Considerations:
 * - Uses AES-256 in ECB mode (for simplicity in prototype)
 * - For production, use GCM mode for authenticated encryption
 * - Keys should be stored in Android Keystore for enhanced security
 * - This prototype stores keys in SharedPreferences (NOT recommended for prod)
 */
class EncryptionManager {

    companion object {
        private const val TRANSFORMATION = "AES/ECB/PKCS5Padding"
        private const val ALGORITHM = "AES"
        private const val KEY_SIZE = 256 // bits
    }

    /**
     * Generate a new 256-bit AES key
     */
    fun generateKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(ALGORITHM)
        keyGenerator.init(KEY_SIZE, SecureRandom())
        return keyGenerator.generateKey()
    }

    /**
     * Convert SecretKey to Base64 string for storage
     */
    fun keyToString(key: SecretKey): String {
        return Base64.encodeToString(key.encoded, Base64.DEFAULT)
    }

    /**
     * Restore SecretKey from Base64 string
     */
    fun stringToKey(keyString: String): SecretKey {
        val decodedKey = Base64.decode(keyString, Base64.DEFAULT)
        return SecretKeySpec(decodedKey, 0, decodedKey.size, ALGORITHM)
    }

    /**
     * Encrypt plaintext message using AES
     *
     * @param plaintext The message to encrypt
     * @param key The AES encryption key
     * @return Base64 encoded encrypted message
     */
    fun encrypt(plaintext: String, key: SecretKey): String {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val encryptedBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(encryptedBytes, Base64.DEFAULT)
        } catch (e: Exception) {
            throw EncryptionException("Encryption failed: ${e.message}", e)
        }
    }

    /**
     * Decrypt Base64 encoded ciphertext using AES
     *
     * @param ciphertext Base64 encoded encrypted message
     * @param key The AES decryption key
     * @return Decrypted plaintext message
     */
    fun decrypt(ciphertext: String, key: SecretKey): String {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key)
            val decodedBytes = Base64.decode(ciphertext, Base64.DEFAULT)
            val decryptedBytes = cipher.doFinal(decodedBytes)
            String(decryptedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            throw EncryptionException("Decryption failed: ${e.message}", e)
        }
    }
}

class EncryptionException(message: String, cause: Throwable? = null) : Exception(message, cause)
