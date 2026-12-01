package com.webapp.skuad.ui.common

import com.webapp.skuad.core.common.AppError

/**
 * 화면 - API 응답 상태
 * */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data object Empty : UiState<Nothing>
    data class Error(val error: AppError) : UiState<Nothing>
}