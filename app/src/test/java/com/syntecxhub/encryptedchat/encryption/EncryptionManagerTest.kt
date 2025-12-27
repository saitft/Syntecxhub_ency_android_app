package com.syntecxhub.encryptedchat.encryption

import org.junit.Test
import org.junit.Assert.*

class EncryptionManagerTest {

    private val encryptionManager = EncryptionManager()

    @Test
    fun testKeyGeneration() {
        val key1 = encryptionManager.generateKey()
        val key2 = encryptionManager.generateKey()

        assertNotNull(key1)
        assertNotNull(key2)
        // Keys should be different
        assertNotEquals(
            encryptionManager.keyToString(key1),
            encryptionManager.keyToString(key2)
        )
    }

    @Test
    fun testEncryption() {
        val key = encryptionManager.generateKey()
        val plaintext = "This is a secret message!"

        val ciphertext = encryptionManager.encrypt(plaintext, key)

        assertNotNull(ciphertext)
        assertNotEquals(plaintext, ciphertext)
        assertTrue(ciphertext.isNotEmpty())
    }

    @Test
    fun testDecryption() {
        val key = encryptionManager.generateKey()
        val plaintext = "This is a secret message!"

        val ciphertext = encryptionManager.encrypt(plaintext, key)
        val decrypted = encryptionManager.decrypt(ciphertext, key)

        assertEquals(plaintext, decrypted)
    }

    @Test
    fun testRoundTrip() {
        val key = encryptionManager.generateKey()
        val messages = listOf(
            "Hello",
            "World!",
            "This is a longer message with special chars: !@#$%",
            "123456789",
            ""
        )

        for (message in messages) {
            val encrypted = encryptionManager.encrypt(message, key)
            val decrypted = encryptionManager.decrypt(encrypted, key)
            assertEquals("Failed for: $message", message, decrypted)
        }
    }

    @Test
    fun testKeyConversion() {
        val key1 = encryptionManager.generateKey()
        val keyString = encryptionManager.keyToString(key1)
        val key2 = encryptionManager.stringToKey(keyString)

        // Keys should be identical
        assertEquals(
            encryptionManager.keyToString(key1),
            encryptionManager.keyToString(key2)
        )
    }

    @Test(expected = EncryptionException::class)
    fun testDecryptionWithWrongKey() {
        val key1 = encryptionManager.generateKey()
        val key2 = encryptionManager.generateKey()
        val plaintext = "Secret message"

        val ciphertext = encryptionManager.encrypt(plaintext, key1)
        // This should throw EncryptionException
        encryptionManager.decrypt(ciphertext, key2)
    }

    @Test(expected = EncryptionException::class)
    fun testCorruptedCiphertext() {
        val key = encryptionManager.generateKey()
        val plaintext = "Secret message"
        val ciphertext = encryptionManager.encrypt(plaintext, key)
        
        // Corrupt the ciphertext
        val corruptedCiphertext = ciphertext.substring(0, ciphertext.length - 1) + "X"
        
        // This should throw EncryptionException
        encryptionManager.decrypt(corruptedCiphertext, key)
    }

    @Test
    fun testECBModePatternLeakage() {
        // This test demonstrates the ECB weakness
        val key = encryptionManager.generateKey()
        val plaintext = "SAME"

        val c1 = encryptionManager.encrypt(plaintext, key)
        val c2 = encryptionManager.encrypt(plaintext, key)

        // ECB produces same ciphertext for same plaintext
        // This is a KNOWN VULNERABILITY!
        assertEquals(c1, c2)
        println("⚠️ WARNING: ECB mode pattern leakage detected!")
        println("   Same plaintext produces same ciphertext")
        println("   This is why production should use GCM mode")
    }

    @Test
    fun testLargeMessage() {
        val key = encryptionManager.generateKey()
        val largeMessage = "A".repeat(10000)

        val encrypted = encryptionManager.encrypt(largeMessage, key)
        val decrypted = encryptionManager.decrypt(encrypted, key)

        assertEquals(largeMessage, decrypted)
    }
}
