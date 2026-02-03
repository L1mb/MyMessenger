package com.yourcompany.mymessenger.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import com.yourcompany.mymessenger.data.repository.MessagesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: MessagesRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        return@withContext try {
            Timber.d("Starting message synchronization...")

            // Синхронизация сообщений
            val syncedMessages = repository.syncMessages()

            Timber.d("Synchronized $syncedMessages messages")

            if (syncedMessages > 0) {
                val outputData = Data.Builder()
                    .putInt("synced_messages", syncedMessages)
                    .build()
                Result.success(outputData)
            } else {
                Result.success()
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to sync messages")

            if (runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }
}