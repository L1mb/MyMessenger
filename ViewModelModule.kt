package com.yourcompany.mymessenger.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.yourcompany.mymessenger.data.local.dao.MessageDao
import com.yourcompany.mymessenger.data.local.dao.UserDao
import com.yourcompany.mymessenger.data.repository.AuthRepository
import com.yourcompany.mymessenger.data.repository.MessagesRepository
import com.yourcompany.mymessenger.data.network.SupabaseService
import com.yourcompany.mymessenger.presentation.auth.AuthViewModel
import com.yourcompany.mymessenger.presentation.chat.ChatViewModel
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import javax.inject.Inject
import javax.inject.Singleton

@Module
@InstallIn(ViewModelComponent::class)
object ViewModelModule {

    @Provides
    @ViewModelScoped
    fun provideMessagesRepository(
        messageDao: MessageDao,
        userDao: UserDao,
        supabaseService: SupabaseService
    ): MessagesRepository {
        return MessagesRepository(
            messageDao = messageDao,
            userDao = userDao,
            supabaseService = supabaseService
        )
    }

    @Provides
    @ViewModelScoped
    fun provideChatViewModel(
        messagesRepository: MessagesRepository
    ): ChatViewModel {
        return ChatViewModel(messagesRepository)
    }

    @Provides
    @ViewModelScoped
    fun provideAuthViewModel(
        authRepository: AuthRepository
    ): AuthViewModel {
        return AuthViewModel(authRepository)
    }
}

@Singleton
class ViewModelFactory @Inject constructor(
    private val viewModels: MutableMap<Class<out ViewModel>, @JvmSuppressWildcards Provider<ViewModel>>
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val creator = viewModels[modelClass]
            ?: viewModels.entries.firstOrNull { modelClass.isAssignableFrom(it.key) }?.value
            ?: throw IllegalArgumentException("Unknown ViewModel class: $modelClass")

        return creator.get() as T
    }
}