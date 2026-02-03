// app/src/main/java/com/yourcompany/mymessenger/data/local/dao/MessageDao.kt
package com.yourcompany.mymessenger.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.yourcompany.mymessenger.data.local.entity.LocalMessage
import com.yourcompany.mymessenger.data.local.entity.MessageSyncStatus
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface MessageDao {
    // Basic CRUD operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: LocalMessage): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<LocalMessage>)

    @Update
    suspend fun update(message: LocalMessage)

    @Update
    suspend fun updateAll(messages: List<LocalMessage>)

    @Delete
    suspend fun delete(message: LocalMessage)

    @Query("DELETE FROM messages WHERE local_id = :localId")
    suspend fun deleteById(localId: Long)

    @Query("DELETE FROM messages")
    suspend fun deleteAll()

    // Queries
    @Query("SELECT * FROM messages WHERE local_id = :localId")
    suspend fun getById(localId: Long): LocalMessage?

    @Query("SELECT * FROM messages WHERE server_id = :serverId")
    suspend fun getByServerId(serverId: Long): LocalMessage?

    @Query("SELECT * FROM messages WHERE client_id = :clientId")
    suspend fun getByClientId(clientId: String): LocalMessage?

    // Flow queries for reactive updates
    @Query("SELECT * FROM messages WHERE local_id = :localId")
    fun observeById(localId: Long): Flow<LocalMessage?>

    @Query("SELECT * FROM messages ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<LocalMessage>>

    @Query("SELECT * FROM messages WHERE sender_id = :userId OR receiver_id = :userId ORDER BY timestamp DESC")
    fun observeByUserId(userId: String): Flow<List<LocalMessage>>

    @Query("SELECT * FROM messages WHERE (sender_id = :currentUserId AND receiver_id = :otherUserId) OR (sender_id = :otherUserId AND receiver_id = :currentUserId) ORDER BY timestamp ASC")
    fun observeConversation(currentUserId: String, otherUserId: String): Flow<List<LocalMessage>>

    @Query("SELECT * FROM messages WHERE receiver_id = 'public' ORDER BY timestamp DESC")
    fun observePublicChat(): Flow<List<LocalMessage>>

    // Paging queries
    @Query("SELECT * FROM messages WHERE (sender_id = :currentUserId AND receiver_id = :otherUserId) OR (sender_id = :otherUserId AND receiver_id = :currentUserId) ORDER BY timestamp DESC")
    fun getConversationPaged(currentUserId: String, otherUserId: String): PagingSource<Int, LocalMessage>

    @Query("SELECT * FROM messages WHERE receiver_id = 'public' ORDER BY timestamp DESC")
    fun getPublicChatPaged(): PagingSource<Int, LocalMessage>

    // Sync operations
    @Query("SELECT * FROM messages WHERE sync_status = :syncStatus ORDER BY timestamp ASC")
    suspend fun getBySyncStatus(syncStatus: MessageSyncStatus): List<LocalMessage>

    @Query("SELECT * FROM messages WHERE sync_status IN (:syncStatuses) ORDER BY timestamp ASC")
    suspend fun getBySyncStatuses(syncStatuses: List<MessageSyncStatus>): List<LocalMessage>

    @Query("UPDATE messages SET sync_status = :newStatus WHERE local_id = :localId")
    suspend fun updateSyncStatus(localId: Long, newStatus: MessageSyncStatus)

    @Query("UPDATE messages SET sync_status = :newStatus, sync_error = :error WHERE local_id = :localId")
    suspend fun updateSyncStatusWithError(localId: Long, newStatus: MessageSyncStatus, error: String?)

    @Query("UPDATE messages SET sync_status = :newStatus, sync_attempts = sync_attempts + 1 WHERE local_id = :localId")
    suspend fun incrementSyncAttempts(localId: Long, newStatus: MessageSyncStatus)

    // Mark as read/delivered
    @Query("UPDATE messages SET is_read = :isRead WHERE local_id = :localId")
    suspend fun markAsRead(localId: Long, isRead: Boolean = true)

    @Query("UPDATE messages SET is_delivered = :isDelivered WHERE local_id = :localId")
    suspend fun markAsDelivered(localId: Long, isDelivered: Boolean = true)

    @Transaction
    @Query("UPDATE messages SET is_read = 1 WHERE receiver_id = :userId AND sender_id != :userId AND is_read = 0")
    suspend fun markAllAsRead(userId: String)

    // Search
    @Query("SELECT * FROM messages WHERE text LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    suspend fun search(query: String): List<LocalMessage>

    @Query("SELECT * FROM messages WHERE text LIKE '%' || :query || '%' AND (sender_id = :userId OR receiver_id = :userId) ORDER BY timestamp DESC")
    suspend fun searchUserMessages(query: String, userId: String): List<LocalMessage>

    // Statistics
    @Query("SELECT COUNT(*) FROM messages WHERE sync_status = :syncStatus")
    suspend fun countBySyncStatus(syncStatus: MessageSyncStatus): Int

    @Query("SELECT COUNT(*) FROM messages WHERE sender_id = :userId AND is_read = 0")
    suspend fun countUnreadSentMessages(userId: String): Int

    @Query("SELECT COUNT(*) FROM messages WHERE receiver_id = :userId AND is_read = 0")
    suspend fun countUnreadReceivedMessages(userId: String): Int

    @Query("SELECT COUNT(*) FROM messages WHERE (sender_id = :userId OR receiver_id = :userId)")
    suspend fun countUserMessages(userId: String): Int

    // Cleanup
    @Query("DELETE FROM messages WHERE deleted = 1 AND deleted_at < :cutoffDate")
    suspend fun cleanupDeletedMessages(cutoffDate: Date)

    @Query("DELETE FROM messages WHERE sync_status = :syncStatus AND updated_at < :cutoffDate")
    suspend fun cleanupOldFailedMessages(syncStatus: MessageSyncStatus, cutoffDate: Date)

    // Last message
    @Query("SELECT * FROM messages WHERE (sender_id = :currentUserId AND receiver_id = :otherUserId) OR (sender_id = :otherUserId AND receiver_id = :currentUserId) ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastMessage(currentUserId: String, otherUserId: String): LocalMessage?

    @Query("SELECT * FROM messages WHERE receiver_id = 'public' ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastPublicMessage(): LocalMessage?

    // Bulk operations
    @Transaction
    suspend fun insertOrUpdateAll(messages: List<LocalMessage>) {
        messages.forEach { message ->
            val existing = getByServerId(message.serverId ?: 0)
            if (existing != null) {
                // Update existing
                val updated = existing.copy(
                    text = message.text,
                    senderName = message.senderName,
                    isRead = message.isRead,
                    isDelivered = message.isDelivered,
                    updatedAt = Date()
                )
                update(updated)
            } else {
                // Insert new
                insert(message)
            }
        }
    }

    // Unsynced messages
    @Query("SELECT * FROM messages WHERE sync_status != 'SYNCED' ORDER BY timestamp ASC")
    fun observeUnsyncedMessages(): Flow<List<LocalMessage>>
}