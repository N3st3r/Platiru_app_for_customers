package com.example.platiappforcustomers.presentation.auth

data class AuthUiState(
    val sellerIdInput: String = "",
    val apiKeyInput: String = "",
    val isApiKeyVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val grantedPermission: List<String>? = null
)