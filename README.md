# Encrypted Android Chat Prototype

A secure messaging application for Android that encrypts messages using AES-256 encryption on the client side.

## Features

✅ **Client-Side AES Encryption**
- Messages are encrypted/decrypted locally on the device
- No plaintext transmission (in production with proper backend)
- 256-bit AES encryption strength

✅ **Message Management**
- Send and receive encrypted messages
- Message history with timestamps
- Delete individual messages or clear conversation history
- View decrypted content with sender information

✅ **Secure Key Storage**
- Uses Android EncryptedSharedPreferences with hardware-backed encryption
- Master Key from Android Keystore
- Per-contact encryption keys

✅ **UI/UX**
- Clean conversation list interface
- Real-time message display
- Time-formatted messages
- Error handling and user feedback

## Project Structure

```
app/src/main/
├── java/com/syntecxhub/encryptedchat/
│   ├── encryption/
│   │   ├── EncryptionManager.kt       # AES encryption/decryption logic
│   │   └── SecureKeyStorage.kt        # Secure key storage implementation
│   ├── model/
│   │   └── Message.kt                 # Data models
│   ├── database/
│   │   ├── ChatDatabase.kt            # Room database setup
│   │   └── MessageDao.kt              # Database operations
│   └── ui/
│       ├── MainActivity.kt            # Main activity
│       ├── ChatFragment.kt            # Chat interface
│       ├── ConversationListFragment.kt # Conversation list
│       ├── ChatViewModel.kt           # Chat business logic
│       ├── MessageAdapter.kt          # Message list adapter
│       ├── ConversationAdapter.kt     # Conversation adapter
│       └── NewChatDialogFragment.kt   # New chat dialog
└── res/layout/                        # UI layouts
```

## Architecture

### Encryption Module (`EncryptionManager`)
- **Algorithm**: AES/ECB/PKCS5Padding
- **Key Size**: 256-bit
- **Encoding**: Base64 for encrypted data

```kotlin
// Generate key
val key = encryptionManager.generateKey()

// Encrypt
val ciphertext = encryptionManager.encrypt("Hello", key)

// Decrypt
val plaintext = encryptionManager.decrypt(ciphertext, key)
```

### Key Storage (`SecureKeyStorage`)
- Uses Android EncryptedSharedPreferences
- Hardware-backed encryption when available
- Master Key managed by Android Keystore

```kotlin
// Store key
keyStorage.storeKey("key_Alice", encryptionKey)

// Retrieve key
val key = keyStorage.getKey("key_Alice")

// Check existence
if (keyStorage.hasKey("key_Alice")) { ... }
```

### Database (Room)
- **Message Table**: Stores encrypted messages with metadata
- **Conversation Table**: Tracks active conversations
- **Async Operations**: Uses Kotlin coroutines

### ViewModel Pattern
- `ChatViewModel` manages business logic
- LiveData for reactive UI updates
- Separation of concerns between UI and logic

## Security Considerations

### ✓ What We're Doing Right
- Client-side encryption prevents plaintext on device
- Hardware-backed key storage when available
- Secure random key generation
- Base64 encoding for safe message transmission

### ⚠️ Known Limitations & Risks

1. **ECB Mode Vulnerability**
   - Current implementation uses ECB which is not recommended
   - **Risk**: Same plaintext produces same ciphertext (pattern leakage)
   - **Production Fix**: Use GCM mode for authenticated encryption

2. **SharedPreferences Storage**
   - While encrypted, root users can still access app data
   - **Risk**: If device is rooted/compromised, keys can be extracted
   - **Production Recommendation**: 
     - Consider biometric authentication before accessing keys
     - Implement additional server-side verification
     - Use Android Keystore exclusively (no SharedPreferences)

3. **Key Management**
   - Keys stored per-contact (no key rotation)
   - **Risk**: Long-lived keys increase breach impact
   - **Production Recommendation**:
     - Implement key rotation policies
     - Use key derivation functions (PBKDF2/Argon2)

4. **Memory Security**
   - Keys kept in memory during app lifetime
   - **Risk**: Memory dumps could reveal keys
   - **Production Recommendation**:
     - Zero-out sensitive data
     - Use byte arrays instead of Strings
     - Clear memory on app background

5. **Communication**
   - This is a local prototype without server communication
   - **Risk**: No end-to-end encryption with recipient
   - **Production Recommendation**:
     - Use TLS with certificate pinning
     - Implement Signal protocol or double ratchet
     - Verify recipient identity (fingerprints)

6. **Authentication**
   - No user authentication implemented
   - **Risk**: Anyone with device access can read messages
   - **Production Recommendation**:
     - Implement biometric/PIN authentication
     - Session timeouts
     - Secure logout

## Building & Running

### Requirements
- Android Studio 2023.1+
- Android SDK 34+
- Kotlin 1.9+

### Steps
1. Clone the repository
2. Open in Android Studio
3. Build > Make Project
4. Run on emulator or device (API 24+)

## Dependencies

```gradle
// Core Android
androidx.core:core-ktx:1.12.0
androidx.appcompat:appcompat:1.6.1
com.google.android.material:material:1.11.0

// Lifecycle & LiveData
androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2

// Room Database
androidx.room:room-runtime:2.6.1

// Security
androidx.security:security-crypto:1.1.0-alpha06

// JSON (optional for future features)
com.google.code.gson:gson:2.10.1
```

## Usage Examples

### Encrypting a Message
```kotlin
val message = "Hello, this is secret!"
val encrypted = encryptionManager.encrypt(message, encryptionKey)
// encrypted = "VGhpcyBpcyBlbmNyeXB0ZWQ=..." (Base64 encoded)
```

### Decrypting a Message
```kotlin
val decrypted = encryptionManager.decrypt(encrypted, encryptionKey)
// decrypted = "Hello, this is secret!"
```

### Sending a Message via ViewModel
```kotlin
viewModel.sendMessage("Hello Alice!") { error ->
    if (error != null) {
        Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
    }
}
```

## Error Handling

The app implements comprehensive error handling:

1. **Encryption/Decryption Errors**
   - `EncryptionException` wraps all crypto operations
   - Invalid ciphertext or corrupted data caught

2. **Database Errors**
   - Try-catch blocks in ViewModel
   - User-friendly error messages via Toast

3. **Network Errors** (future implementation)
   - Retry logic for message delivery
   - Offline message queue

## Testing

To test the encryption locally:

```kotlin
val manager = EncryptionManager()
val key = manager.generateKey()
val plaintext = "Test message"

val encrypted = manager.encrypt(plaintext, key)
val decrypted = manager.decrypt(encrypted, key)

assert(plaintext == decrypted)
```

## Future Enhancements

1. **End-to-End Encryption**
   - Implement Signal protocol
   - Public key infrastructure
   - Key exchange mechanism

2. **Server Integration**
   - Cloud message relay
   - User registration & authentication
   - Secure message delivery confirmation

3. **Advanced Security**
   - Biometric authentication
   - Key rotation mechanisms
   - Encrypted local backups

4. **UI Improvements**
   - Message read receipts
   - Typing indicators
   - File/media sharing
   - Group chats

5. **Performance**
   - Message pagination
   - Database indexing
   - Caching optimization

## Disclaimer

⚠️ **This is a prototype for educational purposes.**

This application demonstrates encryption concepts but is NOT suitable for production use without:
- Security audit by professionals
- Comprehensive key management system
- Secure backend integration
- User authentication & authorization
- Compliance with relevant regulations (GDPR, etc.)

## License

MIT License - See LICENSE file for details

## Security Reporting

For security vulnerabilities, please report to: security@syntecxhub.com

---

**Last Updated**: December 2025
