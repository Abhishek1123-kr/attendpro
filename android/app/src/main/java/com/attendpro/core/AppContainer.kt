package com.attendpro.core

import android.content.Context
import androidx.room.Room
import com.attendpro.BuildConfig
import com.attendpro.data.local.AttendProDatabase
import com.attendpro.data.local.SessionPreferences
import com.attendpro.data.remote.AttendProApi
import com.attendpro.data.remote.AuthInterceptor
import com.attendpro.data.remote.DynamicBaseUrlInterceptor
import com.attendpro.data.remote.TokenAuthenticator
import com.attendpro.data.repository.*
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AppContainer(context: Context) {

    val preferences = SessionPreferences(context)

    val database: AttendProDatabase = Room.databaseBuilder(
        context,
        AttendProDatabase::class.java,
        "attendpro_offline.db"
    ).build()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val refreshClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(DynamicBaseUrlInterceptor(preferences))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(DynamicBaseUrlInterceptor(preferences))
        .addInterceptor(AuthInterceptor(preferences))
        .addInterceptor(loggingInterceptor)
        .authenticator(TokenAuthenticator(preferences, refreshClient))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.DEFAULT_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val api: AttendProApi = retrofit.create(AttendProApi::class.java)

    val authRepository = AuthRepository(api, preferences)
    val studentRepository = StudentRepository(api)
    val attendanceRepository = AttendanceRepository(api, database.pendingScanDao())
    val eventRepository = EventRepository(api)
    val adminAnalyticsRepository = AdminAnalyticsRepository(api)
}
