package com.noteflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.noteflow.app.ui.ConfigScreen
import com.noteflow.app.ui.NoteFlowViewModel
import com.noteflow.app.ui.PracticeScreen
import com.noteflow.app.ui.theme.NoteFlowTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NoteFlowTheme {
                NoteFlowApp()
            }
        }
    }
}

@Composable
private fun NoteFlowApp() {
    val navController = rememberNavController()
    val sharedViewModel: NoteFlowViewModel = hiltViewModel()

    NavHost(
        navController = navController,
        startDestination = "config"
    ) {
        composable("config") {
            ConfigScreen(
                viewModel = sharedViewModel,
                onStartPractice = { navController.navigate("practice") }
            )
        }
        composable("practice") {
            PracticeScreen(
                viewModel = sharedViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
