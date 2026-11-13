package com.kbseyam.prayertimes.core.model

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<out T>(val data: T) : UiState<T>
    data class Error(val messageResId: Int? = null, val fallbackMessage: String? = null) : UiState<Nothing>
}
