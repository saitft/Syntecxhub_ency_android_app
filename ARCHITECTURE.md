# Encrypted Chat Android App - Architecture Overview

## Project Architecture

### High-Level Architecture Diagram

```
┌─────────────────────────────────────────────────────────────┐
│                     UI Layer (Fragments)                     │
│  ┌──────────────────┐  ┌──────────────────┐                 │
│  │ ConversationList │  │   ChatFragment   │                 │
│  │    Fragment      │  │   (Message UI)   │                 │
│  └──────────────────┘  └──────────────────┘                 │
│          ▲                      ▲                             │
└──────────┼──────────────────────┼──────────────────────────┘
           │                      │
           │   Updates            │ User Input
           │                      ▼
┌──────────┴──────────────────────────────────────────────────┐
│              ViewModel Layer (Business Logic)                │
│         ┌─────────────────────────────────────┐             │
│         │       ChatViewModel                  │             │
│         │  - Message management               │             │
│         │  - Encryption/Decryption            │             │
│         │  - Conversation logic               │             │
│         └─────────────────────────────────────┘             │
│                       ▲                                       │
└───────────────────────┼───────────────────────────────────┘
                        │
     ┌──────────────────┴──────────────────┐
     │                                     │
┌────▼─────────────────┐      ┌───────────▼──────────┐
│  Data Layer          │      │  Encryption Layer    │
│                      │      │                      │
│ ┌──────────────────┐ │      │ ┌────────────────┐   │
│ │ ChatDatabase     │ │      │ │Encryption      │   │
│ │ (Room ORM)       │ │      │ │Manager         │   │
│ │ - Messages       │ │      │ │ - AES-256      │   │
│ │ - Conversations  │ │      │ │ - Encrypt      │   │
│ └────────▲─────────┘ │      │ │ - Decrypt      │   │
│          │           │      │ └────────────────┘   │
│ ┌────────┴─────────┐ │      │                      │
│ │ MessageDao       │ │      │ ┌────────────────┐   │
│ │ ConversationDao  │ │      │ │SecureKeyStorage│   │
│ └──────────────────┘ │      │ │ - Store Keys   │   │
│                      │      │ │ - Retrieve Keys│   │
└──────────────────────┘      │ └────────────────┘   │
                              └──────────────────────┘
     ▲                                ▲
     │                                │
     └────────────────────────────────┘
              Storage Layer
         (EncryptedSharedPrefs)
```

---

## Component Details

### 1. UI Layer

#### ConversationListFragment

- **Purpose**: Display list of active conversations
- **Inputs**: LiveData from ViewModel
- **Outputs**: User tap events
- **Lifecycle**: Visible when app opens

```kotlin
ConversationListFragment
├── RecyclerView (Conversation items)
├── ConversationAdapter
├── NewChatDialogFragment (Modal)
└── Interacts with MainActivity
```

#### ChatFragment

- **Purpose**: Show conversation with specific contact
- **Inputs**: Contact name parameter
- **Outputs**: Messages, send events
- **Lifecycle**: Shown after tapping conversation

```kotlin
ChatFragment
├── Header (Contact name, Clear button, Back button)
├── RecyclerView (Messages)
├── MessageAdapter
└── Message Input (EditText + Send button)
```

#### MainActivity

- **Purpose**: Container for fragments
- **Responsibilities**:
  - Fragment transaction management
  - Navigation between fragments
  - Lifecycle management

---

### 2. ViewModel Layer

#### ChatViewModel

**Responsibilities**:

- Communication between UI and data/encryption layers
- Managing message lifecycle
- Key initialization
- Error handling

**Key Methods**:

```kotlin
setCurrentContact()        // Initialize chat with contact
sendMessage()             // Encrypt and store message
receiveMessage()          // Decrypt received message
getMessagesWithContact()  // Retrieve message history
deleteMessage()           // Remove single message
clearConversation()       // Clear all messages with contact
```

**State Management**:

- Uses LiveData for reactive updates
- ViewModelScope for coroutine management
- Survives configuration changes (screen rotation)

---

### 3. Encryption Layer

#### EncryptionManager

**Algorithm**: AES-256-ECB-PKCS5Padding

**Flow**:

```
User Input (String)
    ↓
toByteArray(UTF-8)
    ↓
Cipher.doFinal() [AES-256 Encryption]
    ↓
Base64.encodeToString()
    ↓
Return: Base64 String (Safe for transmission/storage)
```

**Reverse for Decryption**:

```
Base64 String
    ↓
Base64.decode()
    ↓
Cipher.doFinal() [AES-256 Decryption]
    ↓
String(ByteArray, UTF-8)
    ↓
Return: Plaintext
```

#### SecureKeyStorage

**Implementation**: EncryptedSharedPreferences

**Features**:

- Hardware-backed encryption (when available)
- Master Key from Android Keystore
- Per-contact key management
- Automatic key generation on first use

**Methods**:

```kotlin
storeKey(keyName, key)    // Save key securely
getKey(keyName)           // Retrieve key
hasKey(keyName)           // Check if key exists
deleteKey(keyName)        // Remove specific key
clearAllKeys()            // Remove all keys (dangerous!)
```

---

### 4. Data Layer

#### ChatDatabase (Room ORM)

**Entities**:

1. **Message Entity**

```kotlin
@Entity(tableName = "messages")
data class Message(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val sender: String,              // "Me" or contact name
    val recipientName: String,       // Contact name
    val encryptedContent: String,    // Base64 AES-256
    val timestamp: Long,             // Epoch millis
    val isFromMe: Boolean,           // Direction flag
    val decryptedContent: String     // Cached plaintext
)
```

2. **Conversation Entity**

```kotlin
@Entity(tableName = "conversations")
data class Conversation(
    @PrimaryKey val contactName: String,
    val lastMessageTime: Long,
    val lastMessagePreview: String   // First 50 chars
)
```

**DAOs**:

```kotlin
// MessageDao
insertMessage(message)
getMessagesWithContact(contactName): Flow<List<Message>>
updateMessage(message)
deleteMessage(messageId)
deleteAllMessagesWithContact(contactName)

// ConversationDao
insertConversation(conversation)
updateConversation(conversation)
getAllConversations(): Flow<List<Conversation>>
getConversation(contactName)
deleteConversation(contactName)
```

---

### 5. Data Flow Diagram

#### Sending a Message

```
User Types Message
        ↓
[ChatFragment: EditText.text]
        ↓
User Taps "Send"
        ↓
[ChatViewModel.sendMessage(text)]
        ↓
[EncryptionManager.encrypt(text, key)]
        ↓
[Base64 encoded ciphertext]
        ↓
[Create Message object with encrypted content]
        ↓
[ChatDatabase.messageDao().insertMessage()]
        ↓
[Room writes to SQLite]
        ↓
[LiveData stream updated]
        ↓
[MessageAdapter receives new item]
        ↓
[RecyclerView refreshes]
        ↓
[UI displays message with decrypted content]
```

#### Receiving a Message (Simulated)

```
Server sends encrypted message (in production)
        ↓
[ChatViewModel.receiveMessage(encrypted)]
        ↓
[EncryptionManager.decrypt(ciphertext, key)]
        ↓
[Plaintext message]
        ↓
[Create Message object]
        ↓
[ChatDatabase.messageDao().insertMessage()]
        ↓
[Same flow as sending...]
```

#### Reading Message History

```
User Opens Chat
        ↓
[ChatFragment.setCurrentContact("Alice")]
        ↓
[ChatViewModel.setCurrentContact("Alice")]
        ↓
Initialize key from SecureKeyStorage
        ↓
[viewModel.getMessagesWithContact()]
        ↓
[messageDao.getMessagesWithContact("Alice")]
        ↓
[Room queries SQLite]
        ↓
[Returns Flow<List<Message>>]
        ↓
[Convert to LiveData]
        ↓
[Emit latest messages]
        ↓
[MessageAdapter.submitList()]
        ↓
[RecyclerView displays all messages]
        ↓
Messages show with decrypted content
```

---

## Thread Safety & Coroutines

### Coroutine Scopes

```
MainActivity
    └── ChatViewModel (viewModelScope)
            ├── Database operations (suspend)
            │   └── Dispatchers.IO (default for Room)
            │
            ├── Encryption operations (blocking)
            │   └── Main thread (short duration)
            │
            └── UI updates
                └── Dispatchers.Main
```

### Thread Mapping

| Operation           | Thread | Scope          |
| ------------------- | ------ | -------------- |
| UI events           | Main   | Fragment       |
| ViewModel logic     | Main   | viewModelScope |
| Database operations | IO     | suspend (Room) |
| Encryption          | Main   | Short duration |
| UI updates          | Main   | Automatic      |

---

## State Management

### LiveData Flow

```
ViewModel holds:
├── Messages LiveData
│   └── Updated when messages inserted/deleted
│
└── Conversations LiveData
    └── Updated when conversation list changes

Fragment observes:
├── messages.observe { list -> updateUI(list) }
└── conversations.observe { list -> updateUI(list) }
```

### ViewModel State Persistence

- Survives configuration changes (rotation)
- Automatically recreated on process death
- Use SavedStateHandle for more persistence

---

## Dependency Injection

Current approach: Manual (simplicity for prototype)

```kotlin
// Could be improved with Hilt
val database = ChatDatabase.getDatabase(context)
val keyStorage = SecureKeyStorage(context)
val factory = ChatViewModelFactory(database, keyStorage)
val viewModel = ViewModelProvider(this, factory)[ChatViewModel::class.java]
```

Production recommendation: Hilt or Dagger

---

## Error Handling Strategy

```
Try-Catch Blocks
        ↓
        ├── Encryption errors
        │   └── EncryptionException
        │
        ├── Database errors
        │   └── SQLException
        │
        └── Generic errors
            └── General Exception

        ↓
        Callback with error message
        ↓
        Toast to user
```

---

## Database Schema

### Messages Table

```sql
CREATE TABLE messages (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    sender TEXT NOT NULL,
    recipientName TEXT NOT NULL,
    encryptedContent TEXT NOT NULL,
    timestamp INTEGER NOT NULL,
    isFromMe INTEGER NOT NULL,
    decryptedContent TEXT
);

CREATE INDEX idx_messages_recipient
    ON messages(recipientName);
CREATE INDEX idx_messages_timestamp
    ON messages(timestamp DESC);
```

### Conversations Table

```sql
CREATE TABLE conversations (
    contactName TEXT PRIMARY KEY,
    lastMessageTime INTEGER NOT NULL,
    lastMessagePreview TEXT
);
```

---

## Security Architecture

```
┌─────────────────────────────────────┐
│   Plaintext Messages (in memory)    │
└────────────┬────────────────────────┘
             │
             ▼
┌──────────────────────────────────────┐
│   AES-256 Encryption (EncryptionMgr) │
└────────────┬──────────────────────────┘
             │
             ▼
┌──────────────────────────────────────┐
│   Base64 Encoding (safe for storage) │
└────────────┬──────────────────────────┘
             │
             ▼
┌──────────────────────────────────────┐
│   Database Storage (Room + SQLite)   │
└────────────┬──────────────────────────┘
             │
             ▼
┌──────────────────────────────────────┐
│   Encrypted File on Device           │
│   (/data/data/.../databases/)        │
└────────────┬──────────────────────────┘
             │
             ▼
┌──────────────────────────────────────┐
│   AES-256-GCM Keystore Encryption    │
│   (for encryption keys storage)      │
└────────────┬──────────────────────────┘
             │
             ▼
┌──────────────────────────────────────┐
│   Android Keystore (System)          │
│   EncryptedSharedPreferences         │
└──────────────────────────────────────┘
```

---

## Performance Considerations

### Optimizations

1. **Caching**: Decrypted content cached in Message object
2. **Pagination**: Could add for large message histories
3. **Indexing**: Database indexes on frequently queried columns
4. **DiffUtil**: Efficient RecyclerView updates

### Potential Bottlenecks

1. **Encryption/Decryption**: AES operations on main thread

   - Solution: Move to IO dispatcher for large batches

2. **Database Queries**: Selecting all messages

   - Solution: Implement pagination with LIMIT/OFFSET

3. **Memory**: Storing all messages in memory
   - Solution: Virtual scrolling for large lists

---

**Version**: 1.0
**Last Updated**: December 2025
