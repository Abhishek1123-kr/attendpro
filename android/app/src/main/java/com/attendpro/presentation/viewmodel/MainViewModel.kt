package com.attendpro.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendpro.core.ApiResult
import com.attendpro.data.local.SessionPreferences
import com.attendpro.data.repository.AdminAnalyticsRepository
import com.attendpro.data.repository.AuthRepository
import com.attendpro.domain.model.NotificationItem
import com.attendpro.domain.model.ThemeMode
import com.attendpro.domain.model.UserProfile
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null
)

class MainViewModel(
    private val authRepository: AuthRepository,
    private val adminRepo: AdminAnalyticsRepository,
    private val prefs: SessionPreferences
) : ViewModel() {

    val currentUser: StateFlow<UserProfile?> = authRepository.currentUser
    val sessionExpired: StateFlow<Boolean> = authRepository.sessionExpired

    val themeMode: StateFlow<ThemeMode> = prefs.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.DARK)

    val onboardingDone: StateFlow<Boolean> = prefs.onboardingDoneFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val baseUrl: StateFlow<String> = prefs.baseUrlFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, prefs.cachedBaseUrl)

    val barcodePattern: StateFlow<String> = prefs.barcodePatternFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "^AP-ID-[A-Z0-9-]{4,32}$")

    private val _authUiState = MutableStateFlow(AuthUiState())
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    val unreadNotificationsCount: StateFlow<Int> = _notifications
        .map { list -> list.count { !it.read } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun login(usernameOrEmail: String, password: String, onSuccess: (UserProfile) -> Unit) {
        if (usernameOrEmail.isBlank() || password.isBlank()) {
            _authUiState.value = AuthUiState(error = "Username/email and password are required")
            return
        }
        viewModelScope.launch {
            _authUiState.value = AuthUiState(isLoading = true)
            when (val res = authRepository.login(usernameOrEmail.trim(), password)) {
                is ApiResult.Success -> {
                    _authUiState.value = AuthUiState(isLoading = false)
                    loadNotifications()
                    onSuccess(res.data)
                }
                is ApiResult.Error -> {
                    _authUiState.value = AuthUiState(isLoading = false, error = res.message)
                }
            }
        }
    }

    fun clearAuthError() {
        _authUiState.value = _authUiState.value.copy(error = null)
    }

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            _notifications.value = emptyList()
            onComplete()
        }
    }

    fun acknowledgeSessionExpired() = authRepository.acknowledgeSessionExpired()

    fun completeOnboarding() {
        viewModelScope.launch { prefs.setOnboardingDone(true) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun saveBaseUrl(url: String) {
        viewModelScope.launch { prefs.setBaseUrl(url.trim()) }
    }

    fun saveBarcodePattern(pattern: String) {
        viewModelScope.launch { prefs.setBarcodePattern(pattern.trim()) }
    }

    fun refreshProfile() {
        viewModelScope.launch { authRepository.refreshProfile() }
    }

    fun loadNotifications() {
        viewModelScope.launch {
            when (val res = adminRepo.getNotifications()) {
                is ApiResult.Success -> _notifications.value = res.data
                is ApiResult.Error -> Unit
            }
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch {
            when (val res = adminRepo.markNotificationRead(id)) {
                is ApiResult.Success -> {
                    _notifications.value = _notifications.value.map {
                        if (it.id == id) res.data else it
                    }
                }
                is ApiResult.Error -> Unit
            }
        }
    }
}
