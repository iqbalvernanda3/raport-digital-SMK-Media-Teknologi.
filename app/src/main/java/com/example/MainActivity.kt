package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.navigation.AppRoutes
import com.example.presentation.AuthSessionState
import com.example.presentation.MainViewModel
import com.example.ui.screens.*
import com.example.ui.theme.RaportDigitalTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RaportDigitalTheme {
                RaportDigitalApp()
            }
        }
    }
}

@Composable
fun RaportDigitalApp(viewModel: MainViewModel = viewModel()) {
    val navController = rememberNavController()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val appData by viewModel.appData.collectAsStateWithLifecycle()
    val isSeedReady by viewModel.isSeedReady.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val selectedSesiId by viewModel.selectedSesiId.collectAsStateWithLifecycle()
    val resetTargetUser by viewModel.resetTargetUser.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.feedbackMessage.collectLatest { (_, message) ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.SPLASH

    NavHost(
        navController = navController,
        startDestination = AppRoutes.SPLASH
    ) {
        composable(AppRoutes.SPLASH) {
            SplashScreen(
                authState = authState,
                isSeedReady = isSeedReady,
                onNavigateToLogin = {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.SPLASH) { inclusive = true }
                    }
                },
                onNavigateToDashboard = {
                    navController.navigate(AppRoutes.DASHBOARD) {
                        popUpTo(AppRoutes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(AppRoutes.LOGIN) {
            LoginScreen(
                isBusy = isBusy,
                onLogin = { id, pass ->
                    viewModel.login(id, pass) {
                        navController.navigate(AppRoutes.DASHBOARD) {
                            popUpTo(AppRoutes.LOGIN) { inclusive = true }
                        }
                    }
                },
                onForgotPasswordClick = {
                    navController.navigate(AppRoutes.FORGOT_PASSWORD)
                }
            )
        }

        composable(AppRoutes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                isBusy = isBusy,
                onBack = { navController.popBackStack() },
                onVerifyAccount = { id ->
                    viewModel.verifyResetAccount(id) {
                        navController.navigate(AppRoutes.RESET_PASSWORD)
                    }
                }
            )
        }

        composable(AppRoutes.RESET_PASSWORD) {
            ResetPasswordScreen(
                targetUser = resetTargetUser,
                isBusy = isBusy,
                onBack = { navController.popBackStack() },
                onSubmitReset = { newPass, confirmPass ->
                    viewModel.completePasswordReset(newPass, confirmPass) {
                        navController.navigate(AppRoutes.LOGIN) {
                            popUpTo(AppRoutes.LOGIN) { inclusive = true }
                        }
                    }
                }
            )
        }

        val authenticatedRoutes = listOf(
            AppRoutes.DASHBOARD to "Raport Digital",
            AppRoutes.USERS to "Kelola Pengguna",
            AppRoutes.SISWA to "Data Siswa",
            AppRoutes.KELAS to "Kelas & Jurusan",
            AppRoutes.MAPEL to "Mata Pelajaran",
            AppRoutes.NILAI to "Nilai Akademik",
            AppRoutes.CLUSTERING_PROCESS to "Proses Clustering",
            AppRoutes.CLUSTERING_RESULT to "Hasil Clustering",
            AppRoutes.CLUSTERING_HISTORY to "Riwayat Clustering",
            AppRoutes.ACHIEVEMENT to "Pencapaian Akademik",
            AppRoutes.REPORTS to "Laporan Akademik",
            AppRoutes.PROFILE to "Profil Saya",
            AppRoutes.ACCOUNT_SETTINGS to "Pengaturan Akun"
        )

        authenticatedRoutes.forEach { (route, screenTitle) ->
            composable(route) {
                val user = (authState as? AuthSessionState.Authenticated)?.user
                if (user == null) {
                    LaunchedEffect(authState) {
                        if (authState is AuthSessionState.Unauthenticated) {
                            navController.navigate(AppRoutes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    RoleAdaptiveScaffold(
                        user = user,
                        currentRoute = currentRoute,
                        title = screenTitle,
                        subtitle = "SMK Media Teknologi",
                        onNavigate = { target ->
                            if (target != currentRoute) {
                                navController.navigate(target) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onLogoutClick = {
                            viewModel.logout {
                                navController.navigate(AppRoutes.LOGIN) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        },
                        snackbarHostState = snackbarHostState
                    ) { innerPadding ->
                        val contentMod = Modifier.padding(innerPadding)
                        when (route) {
                            AppRoutes.DASHBOARD -> DashboardScreenContent(
                                user = user,
                                data = appData,
                                onNavigate = { navController.navigate(it) { launchSingleTop = true } },
                                modifier = contentMod
                            )
                            AppRoutes.USERS -> UserManagementScreen(user, appData, viewModel, contentMod)
                            AppRoutes.SISWA -> SiswaManagementScreen(user, appData, viewModel, contentMod)
                            AppRoutes.KELAS -> KelasJurusanScreen(appData, viewModel, contentMod)
                            AppRoutes.MAPEL -> MapelManagementScreen(appData, viewModel, contentMod)
                            AppRoutes.NILAI -> NilaiManagementScreen(user, appData, viewModel, contentMod)
                            AppRoutes.CLUSTERING_PROCESS -> ClusteringProcessScreen(
                                currentUser = user,
                                data = appData,
                                isBusy = isBusy,
                                viewModel = viewModel,
                                onCompletedNavigateToResult = {
                                    navController.navigate(AppRoutes.CLUSTERING_RESULT) { launchSingleTop = true }
                                },
                                modifier = contentMod
                            )
                            AppRoutes.CLUSTERING_RESULT -> ClusteringResultScreen(
                                currentUser = user,
                                data = appData,
                                selectedSesiId = selectedSesiId,
                                onNavigateToProcess = { navController.navigate(AppRoutes.CLUSTERING_PROCESS) },
                                onNavigateToHistory = { navController.navigate(AppRoutes.CLUSTERING_HISTORY) },
                                modifier = contentMod
                            )
                            AppRoutes.CLUSTERING_HISTORY -> ClusteringHistoryScreen(
                                data = appData,
                                onSelectSession = { sesiId ->
                                    viewModel.selectClusteringSession(sesiId)
                                    navController.navigate(AppRoutes.CLUSTERING_RESULT)
                                },
                                modifier = contentMod
                            )
                            AppRoutes.ACHIEVEMENT -> AcademicAchievementScreen(user, appData, contentMod)
                            AppRoutes.REPORTS -> AcademicReportScreen(user, appData, viewModel, contentMod)
                            AppRoutes.PROFILE -> ProfileScreen(
                                user = user,
                                data = appData,
                                onOpenSettings = { navController.navigate(AppRoutes.ACCOUNT_SETTINGS) },
                                modifier = contentMod
                            )
                            AppRoutes.ACCOUNT_SETTINGS -> AccountSettingsScreen(
                                user = user,
                                viewModel = viewModel,
                                onLogout = {
                                    viewModel.logout {
                                        navController.navigate(AppRoutes.LOGIN) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                },
                                modifier = contentMod
                            )
                        }
                    }
                }
            }
        }
    }
}
