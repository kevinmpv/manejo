package com.kevinmpv.manejo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kevinmpv.manejo.ui.ManejoViewModel
import com.kevinmpv.manejo.ui.screens.CheckInScreen
import com.kevinmpv.manejo.ui.screens.DashboardScreen
import com.kevinmpv.manejo.ui.screens.HistoryScreen
import com.kevinmpv.manejo.ui.screens.ProfileScreen
import com.kevinmpv.manejo.ui.theme.ManejoTheme

private enum class AppDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", "Análisis", Icons.Default.Analytics),
    CHECK_IN("checkin", "Preguntas", Icons.Default.QuestionAnswer),
    HISTORY("history", "Historial", Icons.Default.History),
    PROFILE("profile", "Metas", Icons.Default.Tune)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ManejoApp

        setContent {
            ManejoTheme(darkTheme = true) {
                val vm: ManejoViewModel = viewModel(factory = ManejoViewModel.Factory(app.repository))
                ManejoRoot(viewModel = vm)
            }
        }
    }
}

@Composable
private fun ManejoRoot(viewModel: ManejoViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: AppDestination.DASHBOARD.route
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var pendingFlow by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(state.toastMessage) {
        val message = state.toastMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearToast()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                AppDestination.entries.forEach { dest ->
                    NavigationBarItem(
                        selected = currentRoute == dest.route,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(AppDestination.DASHBOARD.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.DASHBOARD.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppDestination.DASHBOARD.route) {
                DashboardScreen(
                    state = state,
                    onSelectExercise = viewModel::selectExercise,
                    onGoToCheckIn = { targetFlow ->
                        pendingFlow = targetFlow
                        navController.navigate(AppDestination.CHECK_IN.route) {
                            launchSingleTop = true
                        }
                    },
                    onLoadSampleData = viewModel::loadSampleData
                )
            }
            composable(AppDestination.CHECK_IN.route) {
                CheckInScreen(
                    onSaveWorkout = viewModel::saveWorkout,
                    onSaveBodyMetric = viewModel::saveBodyMetric,
                    onSaveMeal = viewModel::saveMeal,
                    onFinishedToDashboard = {
                        navController.navigate(AppDestination.DASHBOARD.route) {
                            popUpTo(AppDestination.DASHBOARD.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    hasData = state.workouts.isNotEmpty() || state.bodyMetrics.isNotEmpty() || state.meals.isNotEmpty(),
                    onLoadSampleData = viewModel::loadSampleData,
                    initialFlowKey = pendingFlow,
                    onConsumeInitialFlow = { pendingFlow = null }
                )
            }
            composable(AppDestination.HISTORY.route) {
                HistoryScreen(
                    state = state,
                    onDeleteWorkout = viewModel::deleteWorkout,
                    onDeleteBodyMetric = viewModel::deleteBodyMetric,
                    onDeleteMeal = viewModel::deleteMeal
                )
            }
            composable(AppDestination.PROFILE.route) {
                ProfileScreen(
                    profile = state.profile,
                    onSaveProfile = viewModel::saveProfile,
                    onExportCsv = {
                        val csv = viewModel.buildExportCsv()
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, csv)
                            putExtra(Intent.EXTRA_SUBJECT, "manejo_historial.csv")
                            type = "text/csv"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Exportar datos de Manejo"))
                    },
                    onLoadSampleData = viewModel::loadSampleData,
                    onClearAllData = viewModel::clearAllData
                )
            }
        }
    }
}
