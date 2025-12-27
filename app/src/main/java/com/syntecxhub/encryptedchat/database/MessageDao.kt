package com.syntecxhub.encryptedchat.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.syntecxhub.encryptedchat.model.Conversation
import com.syntecxhub.encryptedchat.model.Message
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Insert
    suspend fun insertMessage(message: Message): Long

    @Update
    suspend fun updateMessage(message: Message)

    @Query("SELECT * FROM messages WHERE recipientName = :contactName ORDER BY timestamp DESC")
    fun getMessagesWithContact(contactName: String): Flow<List<Message>>

    @Query("SELECT * FROM messages WHERE recipientName = :contactName ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastMessageWithContact(contactName: String): Message?

    @Query("SELECT * FROM messages WHERE id = :messageId")
    suspend fun getMessageById(messageId: Long): Message?

    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: Long)

    @Query("DELETE FROM messages WHERE recipientName = :contactName")
    suspend fun deleteAllMessagesWithContact(contactName: String)
}

@Dao
interface ConversationDao {
    @Insert
    suspend fun insertConversation(conversation: Conversation)

    @Update
    suspend fun updateConversation(conversation: Conversation)

    @Query("SELECT * FROM conversations ORDER BY lastMessageTime DESC")
    fun getAllConversations(): Flow<List<Conversation>>

    @Query("SELECT * FROM conversations WHERE contactName = :contactName")
    suspend fun getConversation(contactName: String): Conversation?

    @Query("DELETE FROM conversations WHERE contactName = :contactName")
    suspend fun deleteConversation(contactName: String)
}
