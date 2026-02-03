package com.yourcompany.mymessenger.di

import android.content.Context
import androidx.room.Room
import com.yourcompany.mymessenger.data.local.database.MessengerDatabase
import com.yourcompany.mymessenger.data.local.dao.MessageDao
import com.yourcompany.mymessenger.data.local.dao.UserDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideMessengerDatabase(@ApplicationContext context: Context): MessengerDatabase {
        return Room.databaseBuilder(
            context,
            MessengerDatabase::class.java,
            "messenger.db"
        )
            .addMigrations(
                // Пример миграции с версии 1 на 2
                // Migration(1, 2) { database ->
                //     database.execSQL("ALTER TABLE messages ADD COLUMN reply_to_id TEXT")
                // }
            )
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()
    }

    @Provides
    @Singleton
    fun provideMessageDao(database: MessengerDatabase): MessageDao {
        return database.messageDao()
    }

    @Provides
    @Singleton
    fun provideUserDao(database: MessengerDatabase): UserDao {
        return database.userDao()
    }
}