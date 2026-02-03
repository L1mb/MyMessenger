package com.yourcompany.mymessenger.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.yourcompany.mymessenger.data.local.dao.MessageDao
import com.yourcompany.mymessenger.data.local.dao.UserDao
import com.yourcompany.mymessenger.data.model.LocalMessage
import com.yourcompany.mymessenger.data.model.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

@Database(
    entities = [LocalMessage::class, User::class],
    version = 1,
    exportSchema = false
)
abstract class MessengerDatabase : RoomDatabase() {

    abstract fun messageDao(): MessageDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: MessengerDatabase? = null

        fun getInstance(context: Context): MessengerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MessengerDatabase::class.java,
                    "messenger_database"
                )
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)

                            // Запускаем инициализацию в фоновом потоке
                            Executors.newSingleThreadExecutor().execute {
                                val database = getInstance(context)
                                initializeDatabase(database)
                            }
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            // Можно добавить логику при открытии БД
                        }
                    })
                    .fallbackToDestructiveMigration()
                    .build()

                INSTANCE = instance
                instance
            }
        }

        private fun initializeDatabase(database: MessengerDatabase) {
            // Создаем корутину в IO dispatcher
            CoroutineScope(Dispatchers.IO).launch {
                // Здесь можно добавить начальные данные
                // Например, создать тестовых пользователей
            }
        }
    }
}