package com.medicare.android.core.network

data class ApiEnvironment(val baseUrl: String = "http://10.0.2.2:8080")

sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>
    data class Failure(val status: Int? = null, val message: String) : ApiResult<Nothing>
}
