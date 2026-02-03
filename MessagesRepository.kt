package com.yourcompany.mymessenger.data.repository

import com.yourcompany.mymessenger.data.local.dao.MessageDao
import com.yourcompany.mymessenger.data.local.dao.UserDao
import com.yourcompany.mymessenger.data.model.LocalMessage
import com.yourcompany.mymessenger.data.network.SupabaseService
import com.yourcompany.mymessenger.data.network.model.NetworkMessage
import com.yourcompany.mymessenger.data.network.model.NetworkMessageInsert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import timber.log.Timber
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessagesRepository @Inject constructor(
    private val messageDao: MessageDao,
    private val userDao: UserDao,
    private val supabaseService: SupabaseService
) {
    private val _messageFlow = MutableSharedFlow<List<LocalMessage>>()
    val messageFlow: Flow<List<LocalMessage>> = _messageFlow

    suspend fun getMessages(chatId: String): List<LocalMessage> {
        return messageDao.getMessagesByChat(chatId)
    }

    suspend fun sendMessage(message: LocalMessage) {
        try {
            // Сохраняем сообщение локально
            messageDao.insertMessage(message)

            // Создаем сетевую модель
            val networkMessage = NetworkMessageInsert(
                text = message.text,
                chat_id = message.chatId,
                sender_id = message.senderId,
                reply_to = message.replyTo,
                created_at = Date(message.timestamp).toISOString()
            )

            // Отправляем на сервер
            val response = supabaseService.sendMessage(networkMessage)
            Timber.d("Message sent successfully: ${response.id}")

            // Обновляем статус сообщения
            messageDao.updateMessageStatus(message.id, "sent")

        } catch (e: Exception) {
            Timber.e(e, "Failed to send message")
            messageDao.updateMessageStatus(message.id, "failed")
            throw e
        }
    }

    suspend fun sendMessageToServer(message: LocalMessage): String {
        val networkMessage = NetworkMessageInsert(
            text = message.text,
            chat_id = message.chatId,
            sender_id = message.senderId,
            reply_to = message.replyTo,
            created_at = Date(message.timestamp).toISOString()
        )

        val response = supabaseService.sendMessage(networkMessage)
        return response.id
    }

    suspend fun connectToRealtime(chatId: String, onMessageReceived: (NetworkMessage) -> Unit) {
        try {
            supabaseService.connectToRealtime(chatId) { networkMessage ->
                Timber.d("Realtime message received: ${networkMessage.id}")

                // Конвертируем в локальную модель
                val localMessage = networkMessage.toLocalMessage()

                // Сохраняем в БД
                messageDao.insertMessage(localMessage)

                // Уведомляем о новом сообщении
                _messageFlow.emit(listOf(localMessage))

                // Вызываем callback
                onMessageReceived(networkMessage)
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to connect to realtime")
            throw e
        }
    }

    suspend fun disconnectFromRealtime() {
        supabaseService.disconnectFromRealtime()
    }

    suspend fun getUnsentMessages(): List<LocalMessage> {
        return messageDao.getUnsentMessages()
    }

    suspend fun fetchNewMessages(): List<LocalMessage> {
        try {
            // Получаем последнее сообщение для определения offset
            val lastMessage = messageDao.getLastMessage()
            val since = lastMessage?.timestamp ?: 0

            // Загружаем новые сообщения с сервера
            val networkMessages = supabaseService.getNewMessages(since)

            // Конвертируем в локальные сообщения
            return networkMessages.map { it.toLocalMessage() }

        } catch (e: Exception) {
            Timber.e(e, "Failed to fetch new messages")
            return emptyList()
        }
    }

    suspend fun fetchUsersStatus(): List<com.yourcompany.mymessenger.data.model.User> {
        try {
            val networkUsers = supabaseService.getUsersStatus()
            return networkUsers.map { it.toLocalUser() }
        } catch (e: Exception) {
            Timber.e(e, "Failed to fetch users status")
            return emptyList()
        }
    }

    suspend fun updateUsersStatus(users: List<com.yourcompany.mymessenger.data.model.User>) {
        userDao.insertUsers(users)
    }

    suspend fun saveMessages(messages: List<LocalMessage>) {
        messageDao.insertMessages(messages)
    }

    suspend fun clearLocalMessages(chatId: String) {
        messageDao.deleteMessagesByChat(chatId)
    }

    suspend fun markAllAsRead(chatId: String) {
        messageDao.markAllAsRead(chatId)
    }

    suspend fun deleteMessage(messageId: String) {
        messageDao.deleteMessage(messageId)

        try {
            // Также удаляем с сервера
            supabaseService.deleteMessage(messageId)
        } catch (e: Exception) {
            Timber.e(e, "Failed to delete message from server")
        }
    }

    suspend fun logout() {
        supabaseService.logout()
        // Очищаем локальные данные при выходе
        messageDao.deleteAllMessages()
        userDao.deleteAllUsers()
    }

    private fun Date.toISOString(): String {
        return toInstant().toString()
    }
}