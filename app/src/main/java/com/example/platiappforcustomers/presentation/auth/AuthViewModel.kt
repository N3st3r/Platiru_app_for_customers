package com.example.platiappforcustomers.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.platiappforcustomers.domain.model.SellerCredentials
import com.example.platiappforcustomers.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onSellerIdChanged(value: String) {
        val digitsOnly = value.filter { it.isDigit() }
        _uiState.update { it.copy(sellerIdInput = digitsOnly, errorMessage = null) }
    }

    fun onApiKeyChanged(value: String) {
        _uiState.update { it.copy(apiKeyInput = value.trim(), errorMessage = null) }
    }

    fun toggleApiKeyVisibility() {
        _uiState.update { it.copy(isApiKeyVisible = !it.isApiKeyVisible) }
    }

    fun onConnectClicked(onSuccess: () -> Unit) {
        val state = _uiState.value
        val sellerId = state.sellerIdInput.toLongOrNull()

        if (sellerId == null || sellerId <= 0) {
            _uiState.update { it.copy(errorMessage = "Введите корректный числовой Seller ID") }
            return
        }

        if (state.apiKeyInput.length < 16) {
            _uiState.update { it.copy(errorMessage = "Введите корректный API-ключ Digiseller") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.loginAndCheckPermission(
                SellerCredentials(
                    sellerId = sellerId,
                    apiKey = state.apiKeyInput
                )
            ).onSuccess { permissions ->
                _uiState.update { it.copy(isLoading = false, grantedPermission = permissions) }
                onSuccess()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = error.message ?: "Ошибка подключения к Digiseller API")
                }
            }
        }
    }
}