// app/src/main/java/com/yourcompany/mymessenger/data/local/entity/LocalMessage.kt
package com.yourcompany.mymessenger.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.yourcompany.mymessenger.data.local.converter.DateConverter
import java.util.Date
import java.util.UUID

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["sender_id"]),
        Index(value = ["receiver_id"]),
        Index(value = ["timestamp"]),
        Index(value = ["sync_status"]),
        Index(value = ["server_id"], unique = true)
    ],
    foreignKeys = [
        ForeignKey(
            entity = LocalUser::class,
            parentColumns = ["id"],
            childColumns = ["sender_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ]
)
data class LocalMessage(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "local_id")
    val localId: Long = 0,

    @ColumnInfo(name = "server_id")
    val serverId: Long? = null,

    @ColumnInfo(name = "text", index = true)
    val text: String,

    @ColumnInfo(name = "sender_id", index = true)
    val senderId: String,

    @ColumnInfo(name = "sender_name")
    val senderName: String,

    @ColumnInfo(name = "receiver_id", index = true)
    val receiverId: String = "public",

    @ColumnInfo(name = "receiver_name")
    val receiverName: String = "Все",

    @ColumnInfo(name = "timestamp", index = true)
    val timestamp: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "is_read")
    val isRead: Boolean = false,

    @ColumnInfo(name = "is_delivered")
    val isDelivered: Boolean = false,

    @ColumnInfo(name = "is_sent")
    val isSent: Boolean = true,

    @ColumnInfo(name = "message_type")
    val messageType: String = "public",

    @ColumnInfo(name = "attachment_url")
    val attachmentUrl: String? = null,

    @ColumnInfo(name = "attachment_type")
    val attachmentType: String? = null,

    @ColumnInfo(name = "reply_to_id")
    val replyToId: Long? = null,

    @ColumnInfo(name = "edited")
    val edited: Boolean = false,

    @ColumnInfo(name = "deleted")
    val deleted: Boolean = false,

    @ColumnInfo(name = "sync_status", index = true)
    val syncStatus: MessageSyncStatus = MessageSyncStatus.PENDING,

    @ColumnInfo(name = "sync_error")
    val syncError: String? = null,

    @ColumnInfo(name = "sync_attempts")
    val syncAttempts: Int = 0,

    @ColumnInfo(name = "created_at")
    @TypeConverters(DateConverter::class)
    val createdAt: Date = Date(),

    @ColumnInfo(name = "updated_at")
    @TypeConverters(DateConverter::class)
    val updatedAt: Date = Date(),

    @ColumnInfo(name = "deleted_at")
    @TypeConverters(DateConverter::class)
    val deletedAt: Date? = null,

    @ColumnInfo(name = "client_id")
    val clientId: String = UUID.randomUUID().toString(),

    @ColumnInfo(name = "metadata")
    val metadata: String? = null
) {
    fun isFromUser(userId: String): Boolean = senderId == userId
    fun isGroupMessage(): Boolean = receiverId.startsWith("group_")
    fun isPrivateMessage(): Boolean = messageType == "private"
    fun isPublicMessage(): Boolean = messageType == "public"

    companion object {
        fun createDraft(
            text: String,
            senderId: String,
            senderName: String,
            receiverId: String = "public"
        ): LocalMessage {
            return LocalMessage(
                text = text,
                senderId = senderId,
                senderName = senderName,
                receiverId = receiverId,
                receiverName = if (receiverId == "public") "Все" else receiverId,
                isSent = false,
                syncStatus = MessageSyncStatus.DRAFT
            )
        }

        fun fromNetwork(
            serverId: Long,
            text: String,
            senderId: String,
            senderName: String,
            timestamp: Long,
            receiverId: String = "public",
            receiverName: String = "Все",
            messageType: String = "public"
        ): LocalMessage {
            return LocalMessage(
                serverId = serverId,
                text = text,
                senderId = senderId,
                senderName = senderName,
                receiverId = receiverId,
                receiverName = receiverName,
                timestamp = timestamp,
                messageType = messageType,
                syncStatus = MessageSyncStatus.SYNCED,
                isSent = true,
                isDelivered = true
            )
        }
    }
}

enum class MessageSyncStatus {
    DRAFT,          // Черновик (не отправлен)
    PENDING,        // Ожидает отправки
    SENDING,        // Отправляется
    SENT,           // Отправлено на сервер
    SYNCED,         // Синхронизировано
    FAILED,         // Ошибка отправки
    RETRY           // Повторная попытка
}