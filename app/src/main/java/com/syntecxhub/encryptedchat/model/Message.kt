package com.syntecxhub.encryptedchat.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

/**
 * Data model for encrypted messages
 */
@Entity(tableName = "messages")
data class Message(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sender: String,
    val recipientName: String,
    val encryptedContent: String, // Base64 encoded AES encrypted message
    val timestamp: Long = System.currentTimeMillis(),
    val isFromMe: Boolean, // true if sent by current user, false if received
    val decryptedContent: String = "" // Cached decrypted content for display
) {
    fun isEncrypted(): Boolean = encryptedContent.isNotEmpty()
}

/**
 * Data model for chat conversations
 */
@Entity(tableName = "conversations")
data class Conversation(
    @PrimaryKey
    val contactName: String,
    val lastMessageTime: Long = System.currentTimeMillis(),
    val lastMessagePreview: String = ""
)
