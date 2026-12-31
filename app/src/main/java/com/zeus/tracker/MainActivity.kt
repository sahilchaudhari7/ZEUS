package com.zeus.tracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zeus.tracker.data.Screen
import com.zeus.tracker.data.ZeusViewModel
import com.zeus.tracker.ui.FoodScreen
import com.zeus.tracker.ui.HabitsScreen
import com.zeus.tracker.ui.HomeScreen
import com.zeus.tracker.ui.JournalScreen
import com.zeus.tracker.ui.NotesScreen
import com.zeus.tracker.ui.ProgressScreen
import com.zeus.tracker.ui.WaterScreen
import com.zeus.tracker.ui.ZeusColors
import com.zeus.tracker.ui.ZeusTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = false
        insetsController.isAppearanceLightNavigationBars = false

        setContent {
            ZeusTheme {
                ZeusRoot()
            }
        }
    }
}

@Composable
private fun ZeusRoot() {
    val viewModel: ZeusViewModel = viewModel()
    val data by viewModel.data.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    val goHome: () -> Unit = { screen = Screen.Home }
    val openScreen: (Screen) -> Unit = { screen = it }

    BackHandler(enabled = screen != Screen.Home) { screen = Screen.Home }

    LaunchedEffect(Unit) {
        viewModel.error.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ZeusColors.Gold, strokeWidth = 3.dp)
            }
        } else {
            when (screen) {
                Screen.Home -> HomeScreen(data, openScreen)
                Screen.Habits -> HabitsScreen(viewModel, data, goHome)
                Screen.Food -> FoodScreen(viewModel, data, goHome)
                Screen.Water -> WaterScreen(viewModel, data, goHome)
                Screen.Journal -> JournalScreen(viewModel, data, goHome)
                Screen.Notes -> NotesScreen(viewModel, data, goHome)
                Screen.Progress -> ProgressScreen(data, goHome)
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}
