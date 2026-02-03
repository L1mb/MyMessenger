package com.yourcompany.mymessenger.data.network.model

import com.yourcompany.mymessenger.data.model.LocalMessage
import kotlinx.serialization.Serializable
import java.util.Date

@Serializable
data class NetworkMessage(
    val id: String,
    val text: String,
    val chat_id: String,
    val sender_id: String,
    val sender_name: String? = null,
    val reply_to: String? = null,
    val created_at: String,
    val updated_at: String? = null,
    val is_read: Boolean = false,
    val is_edited: Boolean = false
) {
    fun toLocalMessage(): LocalMessage {
        return LocalMessage(
            id = this.id,
            text = this.text,
            timestamp = parseDate(this.created_at),
            isMine = false, // TODO: Определить по текущему пользователю
            senderId = this.sender_id,
            senderName = this.sender_name ?: "Unknown",
            chatId = this.chat_id,
            replyTo = this.reply_to,
            isRead = this.is_read,
            isEdited = this.is_edited,
            status = "received"
        )
    }

    private fun parseDate(dateString: String): Long {
        return try {
            Date.parse(dateString)
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }
}

@Serializable
data class NetworkMessageInsert(
    val text: String,
    val chat_id: String,
    val sender_id: String,
    val reply_to: String? = null,
    val created_at: String
)

@Serializable
data class NetworkMessageUpdate(
    val text: String? = null,
    val is_read: Boolean? = null,
    val is_edited: Boolean? = null,
    val updated_at: String = Date().toISOString()
) {
    private fun Date.toISOString(): String {
        return toInstant().toString()
    }
}