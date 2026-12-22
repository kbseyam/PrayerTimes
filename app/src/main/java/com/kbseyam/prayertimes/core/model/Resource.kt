package com.kbseyam.prayertimes.core.model

sealed interface Resource<out T> {
    data class Success<out T>(val data: T) : Resource<T>
    data class Error<out T>(
        val exception: Throwable? = null,
        val message: String? = null,
        val data: T? = null,
        val locationError: LocationError? = null,
    ) : Resource<T>
    data class Loading<out T>(val data: T? = null) : Resource<T>
}
