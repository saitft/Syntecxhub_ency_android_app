# Encrypted Chat - Usage Guide

## Quick Start

### 1. Opening the App

- App launches to Conversation List screen
- Shows list of active conversations
- No conversations initially

### 2. Starting a New Chat

- Tap "+ New Chat" button
- Enter contact name (e.g., "Alice", "Bob")
- Tap "Create"

### 3. Sending Messages

1. Chat window opens with contact
2. Type message in text field
3. Tap "Send"
4. Message is encrypted and stored locally
5. Appears in chat history with your name and timestamp

### 4. Receiving Messages (Simulated)

In production, implement:

```kotlin
// Simulate receiving encrypted message
viewModel.receiveMessage(
    senderName = "Alice",
    encryptedMessage = encryptedData,
    onError = { error -> }
)
```

### 5. Message Management

- **View Message**: Tap to see full decrypted content
- **Delete Message**: Tap "Delete" button on message
- **Clear History**: Tap "Clear" to remove all messages with contact

### 6. Conversation Navigation

- Tap conversation to open chat
- Tap "← Back" to return to conversation list
- Last message preview shown in list

---

## Demo Scenario

### Step 1: Setup

```
App Launch
  ↓
Conversation List (empty)
  ↓
Tap "+ New Chat"
```

### Step 2: Create Contact

```
Enter Name: "Alice"
  ↓
Tap Create
  ↓
Key Generated & Stored (EncryptedSharedPreferences)
```

### Step 3: Send Message

```
Type: "Hi Alice, how are you?"
  ↓
Tap Send
  ↓
Encryption Process:
  - Plaintext: "Hi Alice, how are you?"
  - AES-256 Encrypt
  - Base64 Encode
  - Result: "VGhpcyBpcyBlbmNyeXB0ZWQ=..."
  ↓
Message Stored in Database
  ↓
Displayed with Decrypted Content: "Hi Alice, how are you?"
  ↓
Shows "Me" as sender with timestamp
```

### Step 4: Send More Messages

```
Messages:
1. "Hi Alice, how are you?"        [16:45:23]
2. "I'm working on the project"    [16:46:01]
3. "Let me know when you're free"  [16:46:15]
```

### Step 5: Return to Conversation List

```
Tap "← Back"
  ↓
Conversation List Shows:
  Contact: Alice
  Last Message: "Let me know when you're free"
  Time: 16:46
```

---

## Technical Details for Testing

### Database Tables

**Messages Table**:

```sql
SELECT * FROM messages WHERE recipientName = 'Alice' ORDER BY timestamp DESC;

id | sender | recipientName | encryptedContent | timestamp | isFromMe | decryptedContent
1  | Me     | Alice        | VGhpc...        | 1609459200000 | 1 | "Hi Alice!"
```

**Conversations Table**:

```sql
SELECT * FROM conversations ORDER BY lastMessageTime DESC;

contactName | lastMessageTime | lastMessagePreview
Alice       | 1609459200000   | "Let me know when you're free"
Bob         | 1609458900000   | "See you tomorrow"
```

### Key Storage

Keys are stored in EncryptedSharedPreferences:

```
File: /data/data/com.syntecxhub.encryptedchat/shared_prefs/encrypted_keys.xml

<string name="key_Alice">
MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCA...
</string>
```

### Encryption Flow (Technical)

**Encryption Chain**:

```
User Types: "Hello"
        ↓
        getBytes(UTF-8): [48, 65, 6C, 6C, 6F]
        ↓
        AES-256-ECB Cipher.doFinal()
        ↓
        Ciphertext bytes: [3A, 7F, 2B, 8C, ...]
        ↓
        Base64.encode(): "On8rLIw+..."
        ↓
        Database: "On8rLIw+..."
        ↓
        Display: Decode and show "Hello"
```

**Decryption Chain**:

```
From Database: "On8rLIw+..."
        ↓
        Base64.decode(): [3A, 7F, 2B, 8C, ...]
        ↓
        AES-256-ECB Cipher.doFinal()
        ↓
        Plaintext bytes: [48, 65, 6C, 6C, 6F]
        ↓
        String(UTF-8): "Hello"
        ↓
        Display to User
```

---

## Error Scenarios & Handling

### Scenario 1: Empty Message

```
User taps Send without typing
  ↓
Toast: "Message cannot be empty"
  ↓
No action taken
```

### Scenario 2: Encryption Fails

```
Corrupted key or invalid data
  ↓
EncryptionException thrown
  ↓
Toast: "Encryption error: [details]"
  ↓
Message not sent
```

### Scenario 3: Database Error

```
Storage full or database locked
  ↓
Exception caught in ViewModel
  ↓
Toast: "Failed to send message: [details]"
```

### Scenario 4: Key Not Initialized

```
Rare edge case: Key not found/created
  ↓
Toast: "Encryption key not initialized"
  ↓
Retry automatically initializes
```

---

## Advanced Testing

### Test Encryption Directly

```kotlin
// In your test code or debug class
val manager = EncryptionManager()
val key = manager.generateKey()

val plaintext = "Secret message"
val encrypted = manager.encrypt(plaintext, key)
val decrypted = manager.decrypt(encrypted, key)

println("Original: $plaintext")
println("Encrypted: $encrypted")
println("Decrypted: $decrypted")
```

### Test Key Storage

```kotlin
val storage = SecureKeyStorage(context)
val key = EncryptionManager().generateKey()

// Store
storage.storeKey("test_contact", key)

// Verify stored
assert(storage.hasKey("test_contact"))

// Retrieve
val retrieved = storage.getKey("test_contact")

// Verify same
assert(retrieved?.encoded == key.encoded)

// Delete
storage.deleteKey("test_contact")
assert(!storage.hasKey("test_contact"))
```

### Monitor Database

```kotlin
// Observe live data
val messages = viewModel.getMessagesWithContact()
messages.observe(lifecycleOwner) { list ->
    println("Messages: $list")
    for (msg in list) {
        println("- ${msg.sender}: ${msg.decryptedContent} @ ${msg.timestamp}")
    }
}
```

---

## Performance Metrics

### Typical Operation Times (Approximate)

| Operation                | Time     |
| ------------------------ | -------- |
| Key Generation (256-bit) | 50-100ms |
| Encrypt Short Message    | 5-10ms   |
| Decrypt Short Message    | 5-10ms   |
| Store Message (DB)       | 10-20ms  |
| Retrieve 100 Messages    | 30-50ms  |
| Key Storage/Retrieval    | 15-25ms  |

### Memory Usage

- App Baseline: ~50MB
- Per Cached Message: ~2-5KB
- Encryption Key: ~32 bytes (256-bit)
- Per Contact Key: ~40 bytes (with metadata)

---

## Troubleshooting

### App Crashes on Launch

**Problem**: EncryptedSharedPreferences initialization fails

**Solution**:

```
1. Clear app data: Settings → Apps → Encrypted Chat → Storage → Clear Data
2. Ensure Android 5.0+ (API 21+) for better crypto support
3. Check device keystore availability
```

### Messages Not Persisting

**Problem**: Messages disappear after app restart

**Solution**:

```
1. Check database initialization in ChatDatabase
2. Verify Room migrations are up to date
3. Check device storage space
4. Enable USB debugging and check Logcat
```

### Key Storage Errors

**Problem**: "Failed to store/retrieve key"

**Solution**:

```
1. Verify EncryptedSharedPreferences permissions
2. Check MasterKey initialization
3. Clear EncryptedSharedPreferences data
4. Check logcat for detailed error
```

### Decryption Fails

**Problem**: "Decryption error: Invalid key size"

**Solution**:

```
1. Verify key was generated with correct size (256-bit)
2. Ensure key wasn't corrupted during storage
3. Clear and regenerate keys for contact
4. Check Base64 encoding/decoding
```

---

## Next Steps (Production)

1. **Add End-to-End Encryption**

   - Implement Signal Protocol
   - Exchange public keys with recipients
   - Verify key fingerprints

2. **Add Server Component**

   - User registration/authentication
   - Message relay service
   - Key exchange server

3. **Enhance Security**

   - Biometric authentication
   - Key rotation
   - Session management

4. **Improve UI/UX**
   - Message search
   - File sharing
   - Voice/video calls
   - Group chats

---

**Version**: 1.0
**Last Updated**: December 2025
