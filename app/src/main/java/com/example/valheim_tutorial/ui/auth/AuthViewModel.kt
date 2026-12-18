package com.example.valheim_tutorial.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.valheim_tutorial.data.ServiceLocator
import com.example.valheim_tutorial.data.SessionStore
import com.example.valheim_tutorial.data.repository.AuthResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** State of an auth form. [done] becomes true once the user may continue. */
data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val done: Boolean = false,
    val message: String? = null
)

/** Shared by the login, registration and "forgot password" screens. */
class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ServiceLocator.authRepository(app)
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(login: String, password: String) = run { repo.login(login, password) }

    fun register(login: String, password: String, repeat: String, recovery: String) =
        run { repo.register(login, password, repeat, recovery) }

    fun resetPassword(login: String, recovery: String, password: String, repeat: String) =
        run(signIn = false, successMessage = "Пароль изменён. Войдите с новым паролем.") {
            repo.resetPassword(login, recovery, password, repeat)
        }

    fun continueAsGuest() {
        SessionStore.enterAsGuest(getApplication())
        _state.value = AuthUiState(done = true)
    }

    /** Called after the screen has navigated away, so the event is not handled twice. */
    fun consumed() {
        _state.value = AuthUiState()
    }

    private fun run(
        signIn: Boolean = true,
        successMessage: String? = null,
        action: suspend () -> AuthResult
    ) {
        if (_state.value.loading) return
        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            _state.value = when (val r = action()) {
                is AuthResult.Error -> AuthUiState(error = r.message)
                is AuthResult.Success -> {
                    if (signIn) SessionStore.signIn(getApplication(), r.user.id, r.user.login)
                    AuthUiState(done = true, message = successMessage)
                }
            }
        }
    }
}
