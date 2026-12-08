package com.attendpro.data.remote

import com.attendpro.data.local.SessionPreferences
import com.attendpro.data.remote.dto.AuthResponseDto
import com.attendpro.data.remote.dto.RefreshRequestDto
import com.attendpro.data.repository.toDomain
import com.google.gson.Gson
import okhttp3.Authenticator
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route

class DynamicBaseUrlInterceptor(private val prefs: SessionPreferences) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val targetBase = prefs.cachedBaseUrl.toHttpUrlOrNull()
        if (targetBase != null) {
            val newUrl = original.url.newBuilder()
                .scheme(targetBase.scheme)
                .host(targetBase.host)
                .port(targetBase.port)
                .build()
            return chain.proceed(original.newBuilder().url(newUrl).build())
        }
        return chain.proceed(original)
    }
}

class AuthInterceptor(private val prefs: SessionPreferences) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath
        if (path.endsWith("/api/v1/auth/login") || path.endsWith("/api/v1/auth/refresh")) {
            return chain.proceed(original)
        }
        val token = prefs.getAccessToken()
        val request = if (!token.isNullOrBlank()) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }
        return chain.proceed(request)
    }
}

class TokenAuthenticator(
    private val prefs: SessionPreferences,
    private val refreshClient: OkHttpClient
) : Authenticator {
    private val gson = Gson()
    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.request.url.encodedPath.endsWith("/api/v1/auth/refresh") ||
            response.request.url.encodedPath.endsWith("/api/v1/auth/login")
        ) {
            return null
        }

        if (responseCount(response) >= 2) {
            prefs.clearSession(expired = true)
            return null
        }

        synchronized(lock) {
            val currentAccess = prefs.getAccessToken()
            val reqAuth = response.request.header("Authorization")
            if (!currentAccess.isNullOrBlank() && reqAuth != "Bearer $currentAccess") {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentAccess")
                    .build()
            }

            val refreshToken = prefs.getRefreshToken() ?: run {
                prefs.clearSession(expired = true)
                return null
            }

            val refreshUrl = "${prefs.cachedBaseUrl.trimEnd('/')}/api/v1/auth/refresh"
            val body = gson.toJson(RefreshRequestDto(refreshToken))
                .toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url(refreshUrl).post(body).build()

            return runCatching {
                refreshClient.newCall(req).execute().use { res ->
                    if (res.isSuccessful) {
                        val dto = gson.fromJson(res.body?.string(), AuthResponseDto::class.java)
                        prefs.saveSession(dto.accessToken, dto.refreshToken, dto.user.toDomain())
                        response.request.newBuilder()
                            .header("Authorization", "Bearer ${dto.accessToken}")
                            .build()
                    } else {
                        prefs.clearSession(expired = true)
                        null
                    }
                }
            }.getOrElse {
                null
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var r: Response? = response
        var count = 1
        while (r?.priorResponse != null) {
            count++
            r = r.priorResponse
        }
        return count
    }
}
