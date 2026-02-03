// app/src/main/java/com/yourcompany/mymessenger/data/local/entity/LocalUser.kt
package com.yourcompany.mymessenger.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.yourcompany.mymessenger.data.local.converter.DateConverter
import java.util.Date

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["phone"], unique = true),
        Index(value = ["username"], unique = true),
        Index(value = ["last_seen"])
    ]
)
data class LocalUser(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "email")
    val email: String? = null,

    @ColumnInfo(name = "phone")
    val phone: String? = null,

    @ColumnInfo(name = "username")
    val username: String? = null,

    @ColumnInfo(name = "display_name")
    val displayName: String? = null,

    @ColumnInfo(name = "avatar_url")
    val avatarUrl: String? = null,

    @ColumnInfo(name = "bio")
    val bio: String? = null,

    @ColumnInfo(name = "status")
    val status: UserStatus = UserStatus.OFFLINE,

    @ColumnInfo(name = "last_seen")
    @TypeConverters(DateConverter::class)
    val lastSeen: Date? = null,

    @ColumnInfo(name = "is_online")
    val isOnline: Boolean = false,

    @ColumnInfo(name = "is_verified")
    val isVerified: Boolean = false,

    @ColumnInfo(name = "is_blocked")
    val isBlocked: Boolean = false,

    @ColumnInfo(name = "is_contact")
    val isContact: Boolean = false,

    @ColumnInfo(name = "created_at")
    @TypeConverters(DateConverter::class)
    val createdAt: Date = Date(),

    @ColumnInfo(name = "updated_at")
    @TypeConverters(DateConverter::class)
    val updatedAt: Date = Date(),

    @ColumnInfo(name = "metadata")
    val metadata: String? = null
) {
    fun getDisplayName(): String {
        return displayName ?: username ?: email?.substringBefore("@") ?: "Пользователь"
    }

    companion object {
        fun createGuest(): LocalUser {
            val guestId = "guest_${System.currentTimeMillis()}"
            return LocalUser(
                id = guestId,
                username = "Гость",
                displayName = "Гость",
                status = UserStatus.ONLINE
            )
        }

        fun fromSupabaseUser(supabaseUser: SupabaseUser): LocalUser {
            return LocalUser(
                id = supabaseUser.id,
                email = supabaseUser.email,
                username = supabaseUser.userMetadata?.get("username")?.toString(),
                displayName = supabaseUser.userMetadata?.get("display_name")?.toString(),
                avatarUrl = supabaseUser.userMetadata?.get("avatar_url")?.toString(),
                createdAt = Date(supabaseUser.createdAt ?: System.currentTimeMillis()),
                updatedAt = Date()
            )
        }
    }
}

enum class UserStatus {
    ONLINE,
    OFFLINE,
    AWAY,
    BUSY,
    DO_NOT_DISTURB
}

// Для Supabase интеграции
data class SupabaseUser(
    val id: String,
    val email: String?,
    val phone: String?,
    val userMetadata: Map<String, Any>?,
    val createdAt: Long?
)