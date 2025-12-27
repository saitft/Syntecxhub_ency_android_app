package com.syntecxhub.encryptedchat.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.syntecxhub.encryptedchat.database.ChatDatabase
import com.syntecxhub.encryptedchat.encryption.EncryptionException
import com.syntecxhub.encryptedchat.encryption.EncryptionManager
import com.syntecxhub.encryptedchat.encryption.SecureKeyStorage
import com.syntecxhub.encryptedchat.model.Message
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.SecretKey

class ChatViewModel(
    private val database: ChatDatabase,
    private val keyStorage: SecureKeyStorage
) : ViewModel() {

    private val encryptionManager = EncryptionManager()
    private var currentContact: String = ""
    private var encryptionKey: SecretKey? = null

    fun setCurrentContact(contactName: String) {
        currentContact = contactName
        initializeKey(contactName)
    }

    /**
     * Initialize or retrieve encryption key for contact
     */
    private fun initializeKey(contactName: String) {
        val keyName = getKeyNameForContact(contactName)
        if (keyStorage.hasKey(keyName)) {
            encryptionKey = keyStorage.getKey(keyName)
        } else {
            // Generate new key for this contact
            encryptionKey = encryptionManager.generateKey()
            keyStorage.storeKey(keyName, encryptionKey!!)
        }
    }

    /**
     * Get messages for current contact
     */
    fun getMessagesWithContact(): androidx.lifecycle.LiveData<List<Message>> {
        return database.messageDao().getMessagesWithContact(currentContact)
            .asLiveData()
    }

    /**
     * Send and encrypt a message
     */
    fun sendMessage(messageText: String, onError: (String) -> Unit) {
        if (currentContact.isEmpty()) {
            onError("No contact selected")
            return
        }

        if (encryptionKey == null) {
            onError("Encryption key not initialized")
            return
        }

        viewModelScope.launch {
            try {
                val encrypted = encryptionManager.encrypt(messageText, encryptionKey!!)
                val message = Message(
                    sender = "Me",
                    recipientName = currentContact,
                    encryptedContent = encrypted,
                    isFromMe = true,
                    decryptedContent = messageText // Cache plaintext for display
                )

                val messageId = database.messageDao().insertMessage(message)
                updateConversation(currentContact, messageText)
            } catch (e: EncryptionException) {
                onError("Encryption error: ${e.message}")
            } catch (e: Exception) {
                onError("Failed to send message: ${e.message}")
            }
        }
    }

    /**
     * Receive and decrypt a message (simulated)
     */
    fun receiveMessage(senderName: String, encryptedMessage: String, onError: (String) -> Unit) {
        if (encryptionKey == null) {
            initializeKey(senderName)
        }

        viewModelScope.launch {
            try {
                val decrypted = encryptionManager.decrypt(encryptedMessage, encryptionKey!!)
                val message = Message(
                    sender = senderName,
                    recipientName = currentContact,
                    encryptedContent = encryptedMessage,
                    isFromMe = false,
                    decryptedContent = decrypted
                )

                database.messageDao().insertMessage(message)
                updateConversation(senderName, decrypted)
            } catch (e: EncryptionException) {
                onError("Decryption error: ${e.message}")
            } catch (e: Exception) {
                onError("Failed to receive message: ${e.message}")
            }
        }
    }

    /**
     * Update conversation list with latest message
     */
    private suspend fun updateConversation(contactName: String, messagePreview: String) {
        val existingConversation = database.conversationDao().getConversation(contactName)
        if (existingConversation != null) {
            database.conversationDao().updateConversation(
                existingConversation.copy(
                    lastMessageTime = System.currentTimeMillis(),
                    lastMessagePreview = messagePreview.take(50)
                )
            )
        } else {
            database.conversationDao().insertConversation(
                com.syntecxhub.encryptedchat.model.Conversation(
                    contactName = contactName,
                    lastMessagePreview = messagePreview.take(50)
                )
            )
        }
    }

    /**
     * Get all conversations
     */
    fun getAllConversations() = database.conversationDao().getAllConversations().asLiveData()

    /**
     * Delete a message
     */
    fun deleteMessage(messageId: Long, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                database.messageDao().deleteMessage(messageId)
            } catch (e: Exception) {
                onError("Failed to delete message: ${e.message}")
            }
        }
    }

    /**
     * Clear conversation history
     */
    fun clearConversation(contactName: String, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                database.messageDao().deleteAllMessagesWithContact(contactName)
                database.conversationDao().deleteConversation(contactName)
            } catch (e: Exception) {
                onError("Failed to clear conversation: ${e.message}")
            }
        }
    }

    private fun getKeyNameForContact(contactName: String): String {
        return "key_$contactName"
    }

    fun getFormattedTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
}

class ChatViewModelFactory(
    private val database: ChatDatabase,
    private val keyStorage: SecureKeyStorage
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ChatViewModel(database, keyStorage) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
