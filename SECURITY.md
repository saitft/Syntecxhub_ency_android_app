# Encrypted Chat - Key Security Discussion

## Overview

This document provides an in-depth analysis of the security architecture, risks, and recommendations for the Encrypted Chat Android application.

## 1. Encryption Implementation

### Current Approach

- **Algorithm**: AES (Advanced Encryption Standard)
- **Key Size**: 256-bit
- **Mode**: ECB (Electronic Code Book)
- **Padding**: PKCS5
- **Encoding**: Base64

### Encryption Flow

```
User Input → Plaintext
    ↓
Encryption (AES-256-ECB) → Base64 Ciphertext
    ↓
Database Storage
    ↓
User Display: Ciphertext decrypted on-demand
```

## 2. Key Storage Security Analysis

### Current Implementation: EncryptedSharedPreferences

```
Benefits:
✓ Hardware-backed encryption (when available)
✓ Master Key from Android Keystore
✓ Built-in by Google
✓ Easy to implement
✓ Better than plain SharedPreferences

Limitations:
⚠ Still file-based storage
⚠ Can be extracted with root access
⚠ Not ideal for highly sensitive applications
⚠ Keys not deleted from memory automatically
```

### Key Storage Stack (Current)

```
User's Plaintext Key
    ↓ (AES-256-GCM)
Android EncryptedSharedPreferences
    ↓ (Hardware KEK)
Android Keystore
    ↓ (TEE/Secure Enclave)
Device Hardware
```

## 3. Security Risks & Mitigations

### Risk Level 1: HIGH - ECB Mode Pattern Leakage

**Issue**: Same plaintext always produces same ciphertext

```
Message: "Secret" (always)
Ciphertext: "X7FgKp..." (always)

Attacker can: Build plaintext-ciphertext dictionary
```

**Impact**: Medium (requires frequency analysis over time)

**Mitigation - Production**:

```kotlin
// Use GCM mode instead
private const val TRANSFORMATION = "AES/GCM/NoPadding"

// Add authentication
cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
```

---

### Risk Level 2: HIGH - Root Access Vulnerability

**Issue**: Rooted devices can access app private storage

**Attack Vector**:

```
Attacker gains root → /data/data/com.syntecxhub.encryptedchat/
→ Access EncryptedSharedPreferences file
→ Extract Master Key from Keystore (if compromised)
→ Decrypt all messages
```

**Impact**: Critical for rooted devices

**Mitigation**:

```kotlin
// 1. Biometric Authentication Gate
if (isBiometricAvailable()) {
    requestBiometricAuth {
        // Only then access keys
        retrieveKey(contactName)
    }
}

// 2. Key Derivation from Password
fun deriveKeyFromPassword(password: String, salt: ByteArray): SecretKey {
    val pbeKey = PBEKeySpec(password.toCharArray(), salt, 65536, 256)
    val keyFactory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    return keyFactory.generateSecret(pbeKey)
}

// 3. Time-Limited Keys
class TimeLimitedKey(
    val key: SecretKey,
    val expiryTime: Long = System.currentTimeMillis() + 3600000 // 1 hour
) {
    fun isExpired() = System.currentTimeMillis() > expiryTime
}
```

---

### Risk Level 3: MEDIUM - Long-Lived Keys

**Issue**: No key rotation mechanism

**Attack Scenario**:

```
2020: Key generated for contact "Bob"
2025: Same key still in use (5 years)
     If key is compromised, all 5 years of messages exposed
```

**Mitigation**:

```kotlin
// Key Rotation System
interface KeyRotationPolicy {
    fun shouldRotate(lastRotation: Long): Boolean
}

class TimeBasedRotation(val intervalMillis: Long = 7776000000) : KeyRotationPolicy {
    override fun shouldRotate(lastRotation: Long): Boolean {
        return System.currentTimeMillis() - lastRotation > intervalMillis
    }
}

// Implement rotation
fun rotateKeyIfNeeded(contactName: String) {
    val lastRotation = getLastKeyRotation(contactName)
    if (rotationPolicy.shouldRotate(lastRotation)) {
        val newKey = encryptionManager.generateKey()
        // Re-encrypt existing messages with new key
        reencryptMessages(contactName, newKey)
        keyStorage.storeKey("key_$contactName", newKey)
    }
}
```

---

### Risk Level 4: MEDIUM - Memory-Based Key Exposure

**Issue**: Keys held in memory during app lifetime

**Vulnerability**:

```
Apps in memory → Attacker takes memory dump → Find keys in RAM
```

**Mitigation**:

```kotlin
// Zero-out sensitive data
fun secureKeyCleanup(key: SecretKey) {
    // For byte arrays
    val encoded = key.encoded
    for (i in encoded.indices) {
        encoded[i] = 0
    }
}

// Use byte arrays instead of Strings
class SecureString(private val bytes: ByteArray) {
    fun getValue(): String = String(bytes, Charsets.UTF_8)

    fun destroy() {
        bytes.fill(0)
    }
}

// Clear sensitive data on app background
override fun onPause() {
    super.onPause()
    // Clear decrypted content from memory
    decryptedMessageCache.clear()
    currentKey = null
}
```

---

### Risk Level 5: CRITICAL - No End-to-End Encryption

**Issue**: This is a local prototype without server communication

**Current Flow** (Prototype):

```
Alice (Encrypted locally)
    ↓
Message stored in database (encrypted)
    ↓
(No server - local only)
```

**Production Scenario** (Missing):

```
Alice (Encrypt with her key)
    ↓ HTTP/HTTPS (NOT SECURE - plaintext in transit)
Server (Plaintext visible to server)
    ↓ HTTP/HTTPS (NOT SECURE - plaintext in transit)
Bob (Plaintext received)

⚠️ Problem: Server sees plaintext!
```

**Production Solution - Signal Protocol**:

```kotlin
// Implement Double Ratchet Algorithm
class DoubleRatchetSession(
    val dh: DHPublicKey,     // Diffie-Hellman
    val root_key: SecretKey  // Root key
) {
    fun ratchet(messageKey: SecretKey) {
        // Forward secrecy: Each message derives new key
        // Compromise of current key doesn't expose past messages
    }
}

// Example: Signal Library
// implementation("org.signal:libsignal-android:0.x.x")
```

---

### Risk Level 6: HIGH - No User Authentication

**Issue**: Anyone with device access can read all messages

**Vulnerability**:

```
Unlock phone (password guessing, biometric spoof)
→ Open app (no additional auth)
→ View all encrypted message content
→ Access all contact keys
```

**Mitigation**:

```kotlin
// Biometric Authentication
class BiometricAuthManager(context: Context) {
    fun authenticate(callback: (success: Boolean) -> Unit) {
        val biometricPrompt = BiometricPrompt(context, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult
                ) {
                    callback(true)
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Encrypted Chat")
            .setNegativeButtonText("Cancel")
            .build()

        biometricPrompt.authenticate(promptInfo)
    }
}

// Session Management
class SecureSession {
    var lastActivityTime = System.currentTimeMillis()
    val timeoutMillis = 300000 // 5 minutes

    fun isValid(): Boolean {
        val elapsed = System.currentTimeMillis() - lastActivityTime
        return elapsed < timeoutMillis
    }
}
```

---

## 4. Compliance & Regulations

### GDPR (General Data Protection Regulation)

- ✓ Encryption helps satisfy "encryption at rest" requirement
- ⚠ Need data retention policies
- ⚠ Need user consent for data collection
- ⚠ Need right-to-be-forgotten implementation

### CCPA (California Consumer Privacy Act)

- ⚠ Need clear privacy policy
- ✓ Encryption supports data security requirement
- ⚠ Need opt-out mechanisms

---

## 5. Cryptographic Best Practices

### Key Derivation (for password-based encryption)

```kotlin
// Good: PBKDF2
fun deriveKeyPBKDF2(password: String, salt: ByteArray): SecretKey {
    val pbeKey = PBEKeySpec(password.toCharArray(), salt, 65536, 256)
    val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    val key = factory.generateSecret(pbeKey)
    pbeKey.clearPassword()
    return SecretKeySpec(key.encoded, "AES")
}

// Better: Argon2 (memory-hard)
// implementation("de.mkammerer:argon2-jvm:2.11")
fun deriveKeyArgon2(password: String, salt: ByteArray): SecretKey {
    val hash = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id)
    val encodedHash = hash.hash(16, 1024, 4, password)
    return SecretKeySpec(encodedHash, 0, 32, "AES")
}
```

### Secure Random

```kotlin
// Good
val random = SecureRandom()
val iv = ByteArray(16)
random.nextBytes(iv)

// Avoid
val random = Random()  // NOT cryptographically secure
```

---

## 6. Testing Security

### Unit Tests for Encryption

```kotlin
@Test
fun testEncryptionConsistency() {
    val manager = EncryptionManager()
    val key = manager.generateKey()
    val plaintext = "Test message"

    // Same key, same plaintext = same ciphertext (ECB weakness!)
    val c1 = manager.encrypt(plaintext, key)
    val c2 = manager.encrypt(plaintext, key)

    assertEquals(c1, c2)  // This is a vulnerability!
}

@Test
fun testKeyStorage() {
    val storage = SecureKeyStorage(context)
    val key = EncryptionManager().generateKey()

    storage.storeKey("test_key", key)
    assert(storage.hasKey("test_key"))

    val retrieved = storage.getKey("test_key")
    assertEquals(key.encoded, retrieved?.encoded)
}
```

---

## 7. Security Checklist for Production

- [ ] Switch from ECB to GCM mode
- [ ] Implement biometric authentication
- [ ] Add key rotation mechanism
- [ ] Implement message authentication (HMAC)
- [ ] Add TLS with certificate pinning
- [ ] Implement Signal/Double Ratchet protocol
- [ ] Add session timeout
- [ ] Implement audit logging
- [ ] Security code review
- [ ] Penetration testing
- [ ] Compliance audit (GDPR, CCPA)
- [ ] Secure key backup mechanism
- [ ] Implement secure deletion
- [ ] Add device integrity checks
- [ ] Implement certificate transparency

---

## 8. Additional Resources

### Libraries to Consider

- **Tink** (Google): Modern encryption library
- **Bouncy Castle**: Comprehensive crypto library
- **Signal Protocol Library**: Industry-standard E2EE
- **Android Keystore**: Hardware-backed key storage

### Reading

- OWASP Mobile Security Testing Guide
- CWE Top 25 (Crypto-related)
- NIST Cryptographic Standards
- Signal Protocol Specification

---

**Document Version**: 1.0
**Last Updated**: December 2025
**Status**: PROTOTYPE - NOT FOR PRODUCTION
