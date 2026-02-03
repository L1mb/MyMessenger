package com.yourcompany.mymessenger.presentation.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.yourcompany.mymessenger.R
import com.yourcompany.mymessenger.presentation.MainActivity
import com.yourcompany.mymessenger.presentation.chat.ChatActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@AndroidEntryPoint
class NotificationService @Inject constructor(
    private val context: Context
) {
    companion object {
        private const val CHANNEL_ID_MESSAGES = "messages_channel"
        private const val CHANNEL_ID_CALLS = "calls_channel"
        private const val CHANNEL_ID_SYSTEM = "system_channel"

        const val NOTIFICATION_ID_MESSAGE = 1000
        const val NOTIFICATION_ID_CALL = 2000
        const val NOTIFICATION_ID_SYSTEM = 3000

        const val GROUP_KEY_MESSAGES = "com.yourcompany.mymessenger.MESSAGES"
    }

    private val notificationManager: NotificationManagerCompat by lazy {
        NotificationManagerCompat.from(context)
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Канал для сообщений
            val messagesChannel = NotificationChannel(
                CHANNEL_ID_MESSAGES,
                context.getString(R.string.notification_channel_messages),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_messages_description)
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }

            // Канал для звонков
            val callsChannel = NotificationChannel(
                CHANNEL_ID_CALLS,
                context.getString(R.string.notification_channel_calls),
                NotificationManager.IMPORTANCE_MAX
            ).apply {
                description = context.getString(R.string.notification_channel_calls_description)
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            // Канал для системных уведомлений
            val systemChannel = NotificationChannel(
                CHANNEL_ID_SYSTEM,
                context.getString(R.string.notification_channel_system),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_system_description)
                enableLights(false)
                enableVibration(false)
                setShowBadge(false)
            }

            notificationManager.createNotificationChannels(
                listOf(messagesChannel, callsChannel, systemChannel)
            )
        }
    }

    fun showMessageNotification(
        messageId: String,
        senderName: String,
        messageText: String,
        chatId: String,
        avatarUrl: String? = null
    ) {
        // Intent для открытия чата
        val intent = Intent(context, ChatActivity::class.java).apply {
            putExtra("chat_id", chatId)
            putExtra("message_id", messageId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            chatId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Создание уведомления
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_MESSAGES)
            .setSmallIcon(R.drawable.ic_message_notification)
            .setLargeIcon(
                avatarUrl?.let { loadBitmapFromUrl(it) }
                    ?: BitmapFactory.decodeResource(context.resources, R.drawable.ic_default_avatar)
            )
            .setContentTitle(senderName)
            .setContentText(messageText)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(messageText)
                    .setSummaryText("Новое сообщение")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setGroup(GROUP_KEY_MESSAGES)
            .setGroupSummary(true)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setVibrate(longArrayOf(0, 250, 250, 250))
            .addAction(
                R.drawable.ic_reply,
                "Ответить",
                createReplyPendingIntent(chatId, messageId)
            )
            .addAction(
                R.drawable.ic_mark_read,
                "Прочитано",
                createMarkAsReadPendingIntent(messageId)
            )
            .build()

        notificationManager.notify(NOTIFICATION_ID_MESSAGE + chatId.hashCode(), notification)
        showSummaryNotification()
    }

    fun showIncomingCallNotification(callerName: String, callId: String) {
        val answerIntent = Intent(context, CallService::class.java).apply {
            action = "ANSWER_CALL"
            putExtra("call_id", callId)
        }
        val answerPendingIntent = PendingIntent.getService(
            context,
            callId.hashCode(),
            answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(context, CallService::class.java).apply {
            action = "DECLINE_CALL"
            putExtra("call_id", callId)
        }
        val declinePendingIntent = PendingIntent.getService(
            context,
            callId.hashCode() + 1,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_CALLS)
            .setSmallIcon(R.drawable.ic_call)
            .setContentTitle("Входящий звонок")
            .setContentText("$callerName звонит вам")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(Notification.CATEGORY_CALL)
            .setOngoing(true)
            .setFullScreenIntent(createFullScreenIntent(callId), true)
            .addAction(R.drawable.ic_call_answer, "Ответить", answerPendingIntent)
            .addAction(R.drawable.ic_call_decline, "Отклонить", declinePendingIntent)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
            .setVibrate(longArrayOf(0, 1000, 1000, 1000))
            .build()

        notificationManager.notify(NOTIFICATION_ID_CALL, notification)
    }

    fun showSystemNotification(title: String, message: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_SYSTEM)
            .setSmallIcon(R.drawable.ic_system_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_SYSTEM, notification)
    }

    fun cancelMessageNotification(chatId: String) {
        notificationManager.cancel(NOTIFICATION_ID_MESSAGE + chatId.hashCode())
    }

    fun cancelCallNotification() {
        notificationManager.cancel(NOTIFICATION_ID_CALL)
    }

    private fun showSummaryNotification() {
        val summaryNotification = NotificationCompat.Builder(context, CHANNEL_ID_MESSAGES)
            .setSmallIcon(R.drawable.ic_message_notification)
            .setContentTitle("Новые сообщения")
            .setContentText("У вас есть непрочитанные сообщения")
            .setGroup(GROUP_KEY_MESSAGES)
            .setGroupSummary(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notificationManager.notify(NOTIFICATION_ID_MESSAGE, summaryNotification)
    }

    private fun createReplyPendingIntent(chatId: String, messageId: String): PendingIntent {
        val intent = Intent(context, ChatActivity::class.java).apply {
            putExtra("chat_id", chatId)
            putExtra("reply_to", messageId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return PendingIntent.getActivity(
            context,
            (chatId + messageId).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createMarkAsReadPendingIntent(messageId: String): PendingIntent {
        val intent = Intent(context, MessageSyncService::class.java).apply {
            action = "MARK_AS_READ"
            putExtra("message_id", messageId)
        }
        return PendingIntent.getService(
            context,
            messageId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createFullScreenIntent(callId: String): PendingIntent {
        val intent = Intent(context, CallActivity::class.java).apply {
            putExtra("call_id", callId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        return PendingIntent.getActivity(
            context,
            callId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun loadBitmapFromUrl(url: String): android.graphics.Bitmap? {
        // Реализация загрузки изображения
        return try {
            // Используйте Glide, Coil или другую библиотеку
            null
        } catch (e: Exception) {
            null
        }
    }
}