package com.yourcompany.mymessenger.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourcompany.mymessenger.data.model.LocalMessage
import com.yourcompany.mymessenger.data.repository.MessagesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val messagesRepository: MessagesRepository
) : ViewModel() {

    private val _messages = MutableStateFlow<List<LocalMessage>>(emptyList())
    val messages: StateFlow<List<LocalMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _connectionStatus = MutableStateFlow("connecting")
    val connectionStatus: StateFlow<String> = _connectionStatus.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    private val _replyMessage = MutableStateFlow<LocalMessage?>(null)
    val replyMessage: StateFlow<LocalMessage?> = _replyMessage.asStateFlow()

    private val _syncStatus = MutableStateFlow("syncing")
    val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var currentChatId: String = "public_chat"

    fun loadMessages() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            try {
                val loadedMessages = withContext(Dispatchers.IO) {
                    messagesRepository.getMessages(currentChatId)
                }
                _messages.value = loadedMessages

                // Обновляем счетчик непрочитанных
                updateUnreadCount(loadedMessages)

                _syncStatus.value = "synced"
            } catch (e: Exception) {
                Timber.e(e, "Error loading messages")
                _error.value = "Failed to load messages: ${e.message}"
                _syncStatus.value = "sync_error"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun updateUnreadCount(messages: List<LocalMessage>) {
        val count = messages.count { !it.isRead && !it.isMine }
        _unreadCount.value = count
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return

        viewModelScope.launch {
            try {
                val replyTo = _replyMessage.value?.id
                val message = LocalMessage(
                    id = System.currentTimeMillis().toString(),
                    text = text,
                    timestamp = System.currentTimeMillis(),
                    isMine = true,
                    senderId = "current_user",
                    senderName = "Me",
                    chatId = currentChatId,
                    replyTo = replyTo,
                    status = "sending"
                )

                // Добавляем сообщение локально
                val currentMessages = _messages.value.toMutableList()
                currentMessages.add(message)
                _messages.value = currentMessages

                // Отправляем на сервер
                withContext(Dispatchers.IO) {
                    messagesRepository.sendMessage(message)
                }

                // Обновляем статус сообщения
                updateMessageStatus(message.id, "sent")

            } catch (e: Exception) {
                Timber.e(e, "Error sending message")
                _error.value = "Failed to send message: ${e.message}"
            }
        }
    }

    private fun updateMessageStatus(messageId: String, status: String) {
        val updatedMessages = _messages.value.map { message ->
            if (message.id == messageId) {
                message.copy(status = status)
            } else {
                message
            }
        }
        _messages.value = updatedMessages
    }

    private fun connectToRealtime() {
        viewModelScope.launch {
            _connectionStatus.value = "connecting"

            try {
                withContext(Dispatchers.IO) {
                    messagesRepository.connectToRealtime(currentChatId) { realtimeMessage ->
                        // Обработка входящих сообщений в реальном времени
                        handleRealtimeMessage(realtimeMessage)
                    }
                }
                _connectionStatus.value = "connected"
            } catch (e: Exception) {
                Timber.e(e, "Error connecting to realtime")
                _connectionStatus.value = "disconnected"
                _error.value = "Connection error: ${e.message}"
            }
        }
    }

    private fun handleRealtimeMessage(message: Any) {
        // TODO: Обработать сообщение из реального времени
        viewModelScope.launch {
            loadMessages() // Перезагружаем сообщения при новом сообщении
        }
    }

    fun refreshMessages() {
        loadMessages()
    }

    fun logout() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                messagesRepository.logout()
            }
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    messagesRepository.clearLocalMessages(currentChatId)
                }
                _messages.value = emptyList()
                _unreadCount.value = 0
            } catch (e: Exception) {
                Timber.e(e, "Error clearing chat")
                _error.value = "Failed to clear chat: ${e.message}"
            }
        }
    }

    fun setReplyMessage(message: LocalMessage) {
        _replyMessage.value = message
    }

    fun clearReply() {
        _replyMessage.value = null
    }

    fun markAllMessagesAsRead() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    messagesRepository.markAllAsRead(currentChatId)
                }
                loadMessages() // Перезагружаем для обновления статуса
            } catch (e: Exception) {
                Timber.e(e, "Error marking messages as read")
                _error.value = "Failed to mark messages as read: ${e.message}"
            }
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    messagesRepository.deleteMessage(messageId)
                }
                loadMessages() // Перезагружаем сообщения
            } catch (e: Exception) {
                Timber.e(e, "Error deleting message")
                _error.value = "Failed to delete message: ${e.message}"
            }
        }
    }

    private fun observeMessageFlow() {
        viewModelScope.launch {
            messagesRepository.messageFlow.collect { newMessages ->
                if (newMessages.isNotEmpty()) {
                    val currentMessages = _messages.value.toMutableList()
                    currentMessages.addAll(newMessages)
                    _messages.value = currentMessages
                    updateUnreadCount(currentMessages)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                messagesRepository.disconnectFromRealtime()
            }
        }
    }
}