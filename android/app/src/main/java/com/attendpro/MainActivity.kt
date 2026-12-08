package com.attendpro

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.attendpro.domain.model.ThemeMode
import com.attendpro.navigation.AttendProNavGraph
import com.attendpro.presentation.theme.AttendProTheme
import com.attendpro.presentation.viewmodel.AttendProViewModelFactory
import com.attendpro.presentation.viewmodel.AttendanceViewModel
import com.attendpro.presentation.viewmodel.MainViewModel
import com.attendpro.presentation.viewmodel.ManagementViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val container = (application as AttendProApp).container
        val factory = AttendProViewModelFactory(container)

        setContent {
            val mainViewModel: MainViewModel = viewModel(factory = factory)
            val attendanceViewModel: AttendanceViewModel = viewModel(factory = factory)
            val managementViewModel: ManagementViewModel = viewModel(factory = factory)

            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            val isDark = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
            }

            AttendProTheme(themeMode = themeMode) {
                AttendProNavGraph(
                    mainViewModel = mainViewModel,
                    attendanceViewModel = attendanceViewModel,
                    managementViewModel = managementViewModel
                )
            }
        }
    }
}
