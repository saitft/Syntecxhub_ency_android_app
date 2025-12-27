# Quick Start Guide - Encrypted Android Chat

## 5-Minute Setup

### Prerequisites

- Android Studio installed
- Android SDK 34+ installed
- Device emulator or connected Android device (API 24+)

### Steps

#### 1. Open Project

```bash
# Navigate to project directory
cd ~/Desktop/encyandroid/Syntecxhub_ency_android_app

# Open in Android Studio
open -a "Android Studio" .
```

Or use File → Open in Android Studio

#### 2. Sync Gradle

- Android Studio will automatically sync Gradle files
- Wait for "Gradle sync finished"
- If it asks, click "Install missing dependencies"

#### 3. Build Project

```bash
Build → Make Project
```

Or press Ctrl+F9 (Windows/Linux) / Cmd+F9 (Mac)

#### 4. Run App

```bash
Run → Run 'app'
```

Or press Shift+F10 (Windows/Linux) / Ctrl+R (Mac)

#### 5. Select Device

- Choose emulator or connected device
- Click OK
- Wait for app to launch

---

## Testing the App (2 minutes)

### First Chat

1. App launches to empty conversation list
2. Tap "+ New Chat" button
3. Enter name: **Alice**
4. Tap "Create"

### Send Message

1. Chat window opens with Alice
2. Type: **"Hi Alice! This is encrypted!"**
3. Tap "Send"
4. Message appears with "Me" as sender
5. Message content is decrypted and visible

### Send Another Message

1. Type: **"This message is also encrypted with AES-256"**
2. Tap "Send"
3. Message appears immediately

### Go Back

1. Tap "← Back" button
2. See conversation list with Alice
3. Last message shows: "This message is also enc..."
4. Time shows when last message was sent

### Create Another Chat

1. Tap "+ New Chat"
2. Enter name: **Bob**
3. Tap "Create"
4. Send message to Bob

### Switch Between Chats

1. Tap "← Back"
2. See both Alice and Bob in conversation list
3. Tap Alice to switch to her chat
4. All Alice's messages are there
5. Go back, tap Bob to see his chat

---

## What's Happening Under the Hood

### Message 1: "Hi Alice!"

```
User Input → Encrypted with AES-256 → Base64 → Stored in SQLite
                                    ↓
                          Retrieved & Decrypted
                                    ↓
                             Displayed to User
```

### Encryption Details

- **Algorithm**: AES-256 (256-bit key)
- **Mode**: ECB (for prototype simplicity)
- **Plaintext**: "Hi Alice! This is encrypted!"
- **Encrypted**: "VGhpcyBpcyBiYXNlNjQgZW5jb2Rpbmc="
- **Key**: Unique per contact, stored securely

### Key Storage

1. First message to Alice
2. System generates 256-bit AES key
3. Key stored in EncryptedSharedPreferences
4. Master key managed by Android Keystore
5. Same key used for all Alice messages

---

## File Explorer View

### Database Location (Device)

```
/data/data/com.syntecxhub.encryptedchat/databases/chat_database
```

### Preferences Location

```
/data/data/com.syntecxhub.encryptedchat/shared_prefs/encrypted_keys.xml
```

### Access via ADB

```bash
# View database
adb shell sqlite3 /data/data/com.syntecxhub.encryptedchat/databases/chat_database

# Inside sqlite
sqlite> SELECT * FROM messages;
sqlite> SELECT * FROM conversations;
```

---

## Logcat Debugging

### View Logs

```bash
# In Android Studio: View → Tool Windows → Logcat
# Or command line:
adb logcat | grep "EncryptedChat"
```

### Key Events to Look For

```
✓ "Encryption Manager initialized"
✓ "Key generated for contact: Alice"
✓ "Message encrypted successfully"
✓ "Message stored in database"
✓ "Message decrypted for display"
```

---

## Troubleshooting

### App Won't Install

```
Problem: "adb install failed"
Solution:
- Ensure device is connected: adb devices
- Clear previous build: Build → Clean Project
- Rebuild and run
```

### No Messages Appear

```
Problem: "Message not showing after send"
Solution:
- Check Logcat for errors
- Verify database permissions
- Try restarting app
- Clear app data: Settings → Apps → Encrypted Chat → Storage → Clear
```

### Key Not Found Error

```
Problem: "Encryption key not initialized"
Solution:
- First message creates key automatically
- Try clearing app data and restarting
- Check Android version (needs API 21+)
```

### Build Fails

```
Problem: "Gradle build failed"
Solution:
- Click "Sync Now" if prompted
- File → Sync with Gradle Files
- Build → Clean Project
- Build → Rebuild Project
```

---

## Next Steps

### Learn the Code

1. Read [ARCHITECTURE.md](ARCHITECTURE.md) - System design
2. Read [SECURITY.md](SECURITY.md) - Security analysis
3. Read [USAGE.md](USAGE.md) - Detailed usage guide

### Key Files to Explore

```
✓ EncryptionManager.kt     - AES encryption logic
✓ SecureKeyStorage.kt      - Key storage system
✓ ChatViewModel.kt         - Business logic
✓ ChatFragment.kt          - UI code
✓ ChatDatabase.kt          - Database setup
```

### Modify the App

1. Try changing encryption algorithm (in EncryptionManager)
2. Add biometric authentication
3. Implement message search
4. Add group chat support
5. Connect to a backend server

---

## Important Notes

⚠️ **This is a prototype for learning purposes**

### For Production Use

- Read SECURITY.md thoroughly
- Implement recommended enhancements
- Get security audit
- Add authentication
- Connect to secure backend
- Implement E2E encryption protocol

### Current Limitations

- No server sync (local only)
- No user authentication
- ECB mode (should use GCM)
- No key rotation
- No message backups

---

## Technical Stack

| Component    | Technology                 |
| ------------ | -------------------------- |
| Language     | Kotlin                     |
| Framework    | Android (API 24-34)        |
| Architecture | MVVM                       |
| UI           | Fragment-based             |
| Database     | Room (SQLite)              |
| Encryption   | AES-256                    |
| Key Storage  | EncryptedSharedPreferences |
| Async        | Coroutines                 |
| Reactive     | LiveData/Flow              |

---

## Resources

### Documentation

- [README.md](README.md) - Overview
- [ARCHITECTURE.md](ARCHITECTURE.md) - System design
- [SECURITY.md](SECURITY.md) - Security analysis
- [USAGE.md](USAGE.md) - Detailed guide

### Official Documentation

- [Android Developers](https://developer.android.com/)
- [Kotlin Docs](https://kotlinlang.org/docs/)
- [Room Database Guide](https://developer.android.com/training/data-storage/room)
- [Jetpack Security](https://developer.android.com/jetpack/androidx/releases/security)

### Cryptography Resources

- [NIST Encryption Standards](https://csrc.nist.gov/projects/cryptographic-standards-and-guidelines/)
- [OWASP Mobile Security](https://owasp.org/www-project-mobile-security/)
- [Signal Protocol Spec](https://signal.org/docs/)

---

## Support

### Common Questions

**Q: Is this production-ready?**
A: No. This is an educational prototype. See SECURITY.md for production requirements.

**Q: Can I use this in my app?**
A: Yes, but add the recommended security enhancements first.

**Q: Where are messages stored?**
A: In SQLite database at `/data/data/.../databases/chat_database`

**Q: Are messages synced to a server?**
A: No, this is local-only. Add a backend for server sync.

**Q: Can I share this with friends?**
A: Yes! It's open source. They can build and run it.

---

**Version**: 1.0.0
**Last Updated**: December 2025
**License**: MIT

Get started now! 🚀
