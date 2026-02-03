package com.yourcompany.mymessenger.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourcompany.mymessenger.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _authState = MutableStateFlow(AuthState())
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    fun onAuthEvent(event: AuthEvent) {
        when (event) {
            is AuthEvent.EmailChanged -> {
                _authState.value = _authState.value.copy(
                    email = event.email,
                    emailError = null
                )
            }
            is AuthEvent.PasswordChanged -> {
                _authState.value = _authState.value.copy(
                    password = event.password,
                    passwordError = null
                )
            }
            is AuthEvent.NameChanged -> {
                _authState.value = _authState.value.copy(
                    name = event.name,
                    nameError = null
                )
            }
            AuthEvent.Login -> login()
            AuthEvent.Register -> register()
            AuthEvent.ClearErrors -> {
                _authState.value = _authState.value.copy(
                    emailError = null,
                    passwordError = null,
                    nameError = null,
                    error = null
                )
            }
        }
    }

    private fun login() {
        val email = _authState.value.email
        val password = _authState.value.password

        // Валидация
        if (email.isBlank()) {
            _authState.value = _authState.value.copy(
                emailError = "Email is required"
            )
            return
        }

        if (password.isBlank()) {
            _authState.value = _authState.value.copy(
                passwordError = "Password is required"
            )
            return
        }

        viewModelScope.launch {
            _authState.value = _authState.value.copy(
                isLoading = true,
                error = null
            )

            try {
                authRepository.login(email, password)
                _authState.value = _authState.value.copy(
                    isLoading = false,
                    isAuthenticated = true
                )
            } catch (e: Exception) {
                Timber.e(e, "Login failed")
                _authState.value = _authState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Login failed"
                )
            }
        }
    }

    private fun register() {
        val email = _authState.value.email
        val password = _authState.value.password
        val name = _authState.value.name

        // Валидация
        if (email.isBlank()) {
            _authState.value = _authState.value.copy(
                emailError = "Email is required"
            )
            return
        }

        if (password.isBlank()) {
            _authState.value = _authState.value.copy(
                passwordError = "Password is required"
            )
            return
        }

        if (password.length < 6) {
            _authState.value = _authState.value.copy(
                passwordError = "Password must be at least 6 characters"
            )
            return
        }

        if (name.isBlank()) {
            _authState.value = _authState.value.copy(
                nameError = "Name is required"
            )
            return
        }

        viewModelScope.launch {
            _authState.value = _authState.value.copy(
                isLoading = true,
                error = null
            )

            try {
                authRepository.register(email, password, name)
                _authState.value = _authState.value.copy(
                    isLoading = false,
                    isAuthenticated = true
                )
            } catch (e: Exception) {
                Timber.e(e, "Registration failed")
                _authState.value = _authState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Registration failed"
                )
            }
        }
    }

    fun checkAuthStatus() {
        viewModelScope.launch {
            try {
                val isAuthenticated = authRepository.isAuthenticated()
                _authState.value = _authState.value.copy(
                    isAuthenticated = isAuthenticated
                )
            } catch (e: Exception) {
                Timber.e(e, "Failed to check auth status")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                authRepository.logout()
                _authState.value = AuthState() // Сброс состояния
            } catch (e: Exception) {
                Timber.e(e, "Logout failed")
                _authState.value = _authState.value.copy(
                    error = e.message ?: "Logout failed"
                )
            }
        }
    }
}

// Модели состояний и событий
data class AuthState(
    val email: String = "",
    val password: String = "",
    val name: String = "",
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val nameError: String? = null,
    val error: String? = null
)

sealed class AuthEvent {
    data class EmailChanged(val email: String) : AuthEvent()
    data class PasswordChanged(val password: String) : AuthEvent()
    data class NameChanged(val name: String) : AuthEvent()
    object Login : AuthEvent()
    object Register : AuthEvent()
    object ClearErrors : AuthEvent()
}