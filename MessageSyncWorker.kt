// app/src/main/java/com/yourcompany/mymessenger/presentation/service/MessageSyncWorker.kt
package com.yourcompany.mymessenger.presentation.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.yourcompany.mymessenger.data.repository.MessagesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext

class MessageSyncWorker @AssistedInject constructor(
    @Assisted @ApplicationContext context: Context,
    @Assisted params: WorkerParameters,
    private val messagesRepository: MessagesRepository
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "MessageSyncWorker"
    }

    override suspend fun doWork(): Result {
        return try {
            Log.d(TAG, "Work started")

            // Выполняем синхронизацию
            val syncedCount = messagesRepository.syncMessages(force = true)

            Log.d(TAG, "Work completed. Synced $syncedCount messages")

            if (syncedCount > 0) {
                // Отправляем уведомление о новых сообщениях
                NotificationService.showNewMessagesNotification(
                    applicationContext,
                    syncedCount
                )
            }

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Work failed", e)

            // При ошибке пытаемся снова через некоторое время
            if (runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }
}