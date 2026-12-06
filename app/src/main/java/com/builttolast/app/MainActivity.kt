package com.builttolast.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.builttolast.app.ui.AppViewModel
import com.builttolast.app.ui.HistoryScreen
import com.builttolast.app.ui.HomeScreen
import com.builttolast.app.ui.OnboardingScreen
import com.builttolast.app.ui.PlanScreen
import com.builttolast.app.ui.Screen
import com.builttolast.app.ui.WorkoutScreen
import com.builttolast.app.ui.theme.BuiltToLastTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BuiltToLastTheme {
                Surface(Modifier.fillMaxSize()) {
                    val screen = vm.screen
                    BackHandler(enabled = screen == Screen.HISTORY || screen == Screen.PLAN ||
                        (screen == Screen.ONBOARDING && vm.editingProfile)) { vm.go(Screen.HOME) }
                    when (screen) {
                        Screen.LOADING -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        Screen.ONBOARDING -> OnboardingScreen(vm)
                        Screen.HOME -> HomeScreen(vm)
                        Screen.WORKOUT -> WorkoutScreen(vm)
                        Screen.HISTORY -> HistoryScreen(vm)
                        Screen.PLAN -> PlanScreen(vm)
                    }
                }
            }
        }
    }
}
