package com.mehfil.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mehfil.app.data.local.SessionStore
import com.mehfil.app.data.repository.MehfilRepository
import com.mehfil.app.domain.model.SessionUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthState(
    val loading: Boolean = true,
    val user: SessionUser? = null,
    val error: String? = null,
    val needsProfile: Boolean = false,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repo: MehfilRepository,
    private val sessionStore: SessionStore,
) : ViewModel() {
    private val _state = MutableStateFlow(AuthState())
    val state: StateFlow<AuthState> = _state

    init { restore() }

    fun restore() {
        viewModelScope.launch {
            val token = sessionStore.token.first()
            if (token.isNullOrBlank()) {
                _state.value = AuthState(loading = false)
                return@launch
            }
            runCatching { repo.api.me() }
                .onSuccess { _state.value = AuthState(loading = false, user = it, needsProfile = it.bio.isBlank() && it.username.isBlank()) }
                .onFailure {
                    sessionStore.clear()
                    _state.value = AuthState(loading = false)
                }
        }
    }

    fun loginDev(uid: String, email: String, name: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            runCatching { repo.loginDevGoogle(uid, email, name) }
                .onSuccess {
                    val me = repo.api.me()
                    _state.value = AuthState(loading = false, user = me, needsProfile = it.created)
                }
                .onFailure {
                    val url = sessionStore.apiUrl.first()
                    _state.value = AuthState(
                        loading = false,
                        error = "Could not reach $url. Start the backend on your Mac, keep both devices on the same Wi-Fi, and open $url/health in the phone browser.",
                    )
                }
        }
    }

    fun loginGoogleToken(idToken: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            runCatching { repo.loginGoogle(idToken) }
                .onSuccess {
                    val me = repo.api.me()
                    _state.value = AuthState(loading = false, user = me, needsProfile = it.created)
                }
                .onFailure { _state.value = AuthState(loading = false, error = it.message ?: "Google credential failed") }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            runCatching { repo.api.me() }.onSuccess { _state.value = _state.value.copy(user = it, needsProfile = false) }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.logout()
            _state.value = AuthState(loading = false)
        }
    }
}
