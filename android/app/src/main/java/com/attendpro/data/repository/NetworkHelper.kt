package com.attendpro.data.repository

import com.attendpro.core.ApiResult
import com.attendpro.data.remote.dto.ApiErrorDto
import com.google.gson.Gson
import java.io.IOException
import retrofit2.Response

private val errorGson = Gson()

suspend fun <T, R> safeApiCall(
    call: suspend () -> Response<T>,
    mapper: (T) -> R
): ApiResult<R> {
    return try {
        val response = call()
        if (response.isSuccessful) {
            val body = response.body()
            if (body != null) {
                ApiResult.Success(mapper(body))
            } else {
                @Suppress("UNCHECKED_CAST")
                ApiResult.Success(Unit as R)
            }
        } else {
            val rawError = response.errorBody()?.string()
            val parsed = runCatching { errorGson.fromJson(rawError, ApiErrorDto::class.java) }.getOrNull()
            ApiResult.Error(
                message = parsed?.message ?: "Request failed (${response.code()})",
                code = parsed?.code ?: "HTTP_${response.code()}",
                isNetworkError = false
            )
        }
    } catch (e: IOException) {
        ApiResult.Error(
            message = "Network unavailable. Check server connection.",
            code = "NETWORK_ERROR",
            isNetworkError = true
        )
    } catch (e: Exception) {
        ApiResult.Error(
            message = e.localizedMessage ?: "Unexpected error",
            code = "CLIENT_ERROR",
            isNetworkError = false
        )
    }
}
