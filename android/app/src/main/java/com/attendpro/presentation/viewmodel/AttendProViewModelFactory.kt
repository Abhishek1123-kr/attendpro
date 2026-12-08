package com.attendpro.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.attendpro.core.AppContainer

class AttendProViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MainViewModel::class.java) ->
                MainViewModel(container.authRepository, container.adminAnalyticsRepository, container.preferences) as T
            modelClass.isAssignableFrom(AttendanceViewModel::class.java) ->
                AttendanceViewModel(container.attendanceRepository) as T
            modelClass.isAssignableFrom(ManagementViewModel::class.java) ->
                ManagementViewModel(container.studentRepository, container.eventRepository, container.adminAnalyticsRepository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
