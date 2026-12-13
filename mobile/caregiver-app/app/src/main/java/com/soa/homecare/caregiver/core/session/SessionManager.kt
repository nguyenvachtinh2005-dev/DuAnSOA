package com.soa.homecare.caregiver.core.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionManager(private val tokenStorage: TokenStorage) {

    private val _isAuthenticated = MutableStateFlow(
        tokenStorage.getToken()?.startsWith("fake_caregiver_") == false &&
            tokenStorage.getRole() == "CAREGIVER"
    )
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    init {
        if (!_isAuthenticated.value) tokenStorage.clear()
    }

    fun getAccessToken(): String? = tokenStorage.getToken()

    fun getRole(): String? = tokenStorage.getRole()

    fun startSession(token: String, role: String = "CAREGIVER") {
        tokenStorage.saveToken(token)
        tokenStorage.saveRole(role)
        _isAuthenticated.value = tokenStorage.getToken() != null &&
            tokenStorage.getRole() == "CAREGIVER"
    }

    fun clearSession() {
        tokenStorage.clear()
        _isAuthenticated.value = false
    }
}
