package com.yourcompany.mymessenger.data.local.dao

import androidx.room.*
import com.yourcompany.mymessenger.data.model.User
import java.util.Date

@Dao
interface UserDao {

    @Query("SELECT * FROM users WHERE id = :userId")
    suspend fun getUser(userId: String): User?

    @Query("SELECT * FROM users ORDER BY last_seen DESC")
    suspend fun getUsers(): List<User>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<User>)

    @Update
    suspend fun updateUser(user: User)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUser(userId: String)

    @Query("DELETE FROM users")
    suspend fun deleteAllUsers()

    @Query("UPDATE users SET last_seen = :timestamp WHERE id = :userId")
    suspend fun updateLastSeen(userId: String, timestamp: Long)

    @Query("UPDATE users SET is_online = false WHERE last_seen < :cutoffDate")
    suspend fun markOfflineIfInactive(cutoffDate: Date)

    @Query("SELECT * FROM users WHERE is_online = 1")
    suspend fun getOnlineUsers(): List<User>

    @Query("SELECT COUNT(*) FROM users WHERE is_online = 1")
    suspend fun getOnlineCount(): Int
}