package com.trafoflow.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trafoflow.core.database.ConnectionStatus
import com.trafoflow.core.database.DatabaseManager
import com.trafoflow.core.database.DbCredentials
import com.trafoflow.data.repository.AuthRepository
import com.trafoflow.data.repository.SessionManager
import com.trafoflow.domain.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainShellUiState(
    val currentDestination: NavigationDestination = NavigationDestination.LOTES,
    val darkTheme: Boolean = false,
    val connectionStatus: ConnectionStatus = ConnectionStatus.Idle,
    val dbCredentials: DbCredentials = DbCredentials(),
    val currentUser: Usuario? = null,
    val rememberedUsername: String = "ALMACEN TRAFOFLOW",
    val rememberedPassword: String = "trafoflow",
    val authError: String? = null
)

class MainShellViewModel(
    private val databaseManager: DatabaseManager,
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MainShellUiState(dbCredentials = databaseManager.currentCredentials())
    )
    val uiState: StateFlow<MainShellUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            sessionManager.currentUser.collect { user ->
                _uiState.update { it.copy(currentUser = user) }
            }
        }
        testDatabaseConnection()
    }

    fun selectDestination(destination: NavigationDestination) {
        _uiState.update { it.copy(currentDestination = destination) }
    }

    fun toggleDarkTheme() {
        _uiState.update { it.copy(darkTheme = !it.darkTheme) }
    }

    fun updateCredentialsAndReconnect(newCredentials: DbCredentials) {
        val cleaned = newCredentials.copy(
            host = newCredentials.host.trim(),
            databaseName = newCredentials.databaseName.trim(),
            user = newCredentials.user.trim()
        )
        _uiState.update { it.copy(dbCredentials = cleaned) }
        testDatabaseConnection(cleaned)
    }

    fun testDatabaseConnection(credentials: DbCredentials = _uiState.value.dbCredentials) {
        viewModelScope.launch {
            _uiState.update { it.copy(connectionStatus = ConnectionStatus.Connecting) }
            val status = databaseManager.connect(credentials)
            _uiState.update { it.copy(connectionStatus = status) }

            if (status is ConnectionStatus.Connected) {
                authRepository.getRememberedCredentials()
                    .onSuccess { pair ->
                        if (pair != null) {
                            _uiState.update {
                                it.copy(
                                    rememberedUsername = pair.first,
                                    rememberedPassword = pair.second
                                )
                            }
                        }
                    }
            }
        }
    }

    fun login(username: String, pass: String, recordar: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(authError = null) }
            authRepository.login(username, pass, recordar)
                .onFailure { err ->
                    _uiState.update { it.copy(authError = err.message ?: "Error al iniciar sesión") }
                }
        }
    }

    fun registerNewUser(username: String, pass: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authError = null) }
            authRepository.registrarUsuario(username, pass)
                .onFailure { err ->
                    _uiState.update { it.copy(authError = err.message ?: "Error al registrar usuario") }
                }
        }
    }

    fun logout() {
        authRepository.logout()
    }
}
