package com.trafoflow

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.trafoflow.di.appModule
import com.trafoflow.ui.navigation.MainShell
import com.trafoflow.ui.navigation.MainShellViewModel
import com.trafoflow.ui.theme.TrafoFlowTheme
import org.koin.compose.KoinApplication
import org.koin.compose.viewmodel.koinViewModel
import org.koin.dsl.koinConfiguration

fun main() = application {
    val windowState = rememberWindowState(
        placement = WindowPlacement.Maximized,
        size = DpSize(1366.dp, 820.dp)
    )

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "TRAFOFLOW — Gestión de Planta de Transformadores"
    ) {
        KoinApplication(
            configuration = koinConfiguration {
                modules(appModule)
            }
        ) {
            val viewModel: MainShellViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsState()

            TrafoFlowTheme(darkTheme = uiState.darkTheme) {
                MainShell(
                    uiState = uiState,
                    onSelectDestination = viewModel::selectDestination,
                    onToggleTheme = viewModel::toggleDarkTheme,
                    onReconnectDb = viewModel::updateCredentialsAndReconnect,
                    onLogin = viewModel::login,
                    onRegisterUser = viewModel::registerNewUser,
                    onLogout = viewModel::logout
                )
            }
        }
    }
}
