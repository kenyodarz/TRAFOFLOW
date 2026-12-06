package com.trafoflow.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trafoflow.core.database.ConnectionStatus
import com.trafoflow.core.database.DbCredentials
import com.trafoflow.ui.screens.auth.LoginScreen
import com.trafoflow.ui.screens.catalogos.CatalogosScreen
import com.trafoflow.ui.screens.control.ControlTotalScreen
import com.trafoflow.ui.screens.despachos.DespachosScreen
import com.trafoflow.ui.screens.lotes.LotesScreen
import com.trafoflow.ui.screens.protocolos.ProtocolosScreen
import com.trafoflow.ui.screens.remisiones.RemisionesScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(
    uiState: MainShellUiState,
    onSelectDestination: (NavigationDestination) -> Unit,
    onToggleTheme: () -> Unit,
    onReconnectDb: (DbCredentials) -> Unit,
    onLogin: (String, String, Boolean) -> Unit,
    onRegisterUser: (String, String) -> Unit,
    onLogout: () -> Unit
) {
    var showDbDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = "TRAFOFLOW",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "TRAFOFLOW — Gestión de Transformadores",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Kotlin 2.4.21 • Compose 1.12.2 • Java 25 • Gradle 9.9.2",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    uiState.currentUser?.let { user ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = user.nombreUsuario,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                IconButton(
                                    onClick = onLogout,
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                                        contentDescription = "Cerrar Sesión",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    DatabaseStatusBadge(
                        status = uiState.connectionStatus,
                        onClick = { showDbDialog = true }
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (uiState.darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = "Cambiar tema"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavigationRail(
                modifier = Modifier.fillMaxHeight(),
                containerColor = MaterialTheme.colorScheme.surface,
                header = {
                    Spacer(Modifier.height(8.dp))
                }
            ) {
                NavigationDestination.entries.forEach { destination ->
                    val selected = uiState.currentDestination == destination
                    NavigationRailItem(
                        selected = selected,
                        onClick = { onSelectDestination(destination) },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.title
                            )
                        },
                        label = {
                            Text(
                                text = destination.title,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        alwaysShowLabel = true,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }

            VerticalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

            // Contenedor principal del módulo activo (espera a que la conexión inicial termine para evitar carrera con ViewModels)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp)
            ) {
                if (uiState.connectionStatus is ConnectionStatus.Idle || uiState.connectionStatus is ConnectionStatus.Connecting) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Inicializando pool HikariCP y verificando esquema PostgreSQL...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (uiState.currentUser == null) {
                    LoginScreen(
                        initialUsername = uiState.rememberedUsername,
                        initialPassword = uiState.rememberedPassword,
                        errorMessage = uiState.authError,
                        onLogin = onLogin,
                        onRegisterNewUser = onRegisterUser
                    )
                } else {
                    when (uiState.currentDestination) {
                        NavigationDestination.LOTES -> LotesScreen()
                        NavigationDestination.DESPACHOS -> DespachosScreen()
                        NavigationDestination.REMISIONES -> RemisionesScreen()
                        NavigationDestination.PROTOCOLOS -> ProtocolosScreen()
                        NavigationDestination.CONTROL_TOTAL -> ControlTotalScreen()
                        NavigationDestination.CATALOGOS -> CatalogosScreen()
                    }
                }
            }
        }
    }

    if (showDbDialog) {
        DatabaseConfigDialog(
            credentials = uiState.dbCredentials,
            onDismiss = { showDbDialog = false },
            onSave = { updated ->
                onReconnectDb(updated)
                showDbDialog = false
            }
        )
    }
}

@Composable
private fun DatabaseStatusBadge(
    status: ConnectionStatus,
    onClick: () -> Unit
) {
    val (dotColor, label) = when (status) {
        is ConnectionStatus.Idle -> Color.Gray to "BD Inactiva"
        is ConnectionStatus.Connecting -> Color(0xFFF59E0B) to "Conectando a PostgreSQL..."
        is ConnectionStatus.Connected -> Color(0xFF16A34A) to "PostgreSQL: ${status.url}"
        is ConnectionStatus.Error -> Color(0xFFDC2626) to "PostgreSQL desconectado (Configurar)"
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun ModuleWorkspaceCard(
    destination: NavigationDestination,
    connectionStatus: ConnectionStatus,
    onConfigureDb: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ElevatedCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = destination.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = destination.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedButton(onClick = onConfigureDb) {
                    Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Conexión BD")
                }
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Arquitectura Base Lista — Módulo: ${destination.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Este módulo está listo para migrar sus pantallas y tablas desde LEGACY_SWING_APP usando MVVM + JetBrains Exposed + HikariCP.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                when (connectionStatus) {
                    is ConnectionStatus.Connected -> {
                        Text(
                            text = "✔ Pool HikariCP activo contra PostgreSQL (${connectionStatus.url}).",
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    is ConnectionStatus.Error -> {
                        Text(
                            text = "⚠ Estado de PostgreSQL: ${connectionStatus.message}",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    else -> {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DatabaseConfigDialog(
    credentials: DbCredentials,
    onDismiss: () -> Unit,
    onSave: (DbCredentials) -> Unit
) {
    var host by remember { mutableStateOf(credentials.host) }
    var portText by remember { mutableStateOf(credentials.port.toString()) }
    var dbName by remember { mutableStateOf(credentials.databaseName) }
    var user by remember { mutableStateOf(credentials.user) }
    var password by remember { mutableStateOf(credentials.password) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurar Servidor PostgreSQL Local") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Al conectar, si la base de datos '${dbName}' está vacía, se crearán automáticamente todas las tablas del esquema TRAFOFLOW.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("Host") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = portText,
                        onValueChange = { portText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Puerto") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                OutlinedTextField(
                    value = dbName,
                    onValueChange = { dbName = it },
                    label = { Text("Base de Datos (ej. trafoflow)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = user,
                        onValueChange = { user = it },
                        label = { Text("Usuario") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Contraseña") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        DbCredentials(
                            host = host,
                            port = portText.toIntOrNull() ?: 5432,
                            databaseName = dbName,
                            user = user,
                            password = password
                        )
                    )
                }
            ) {
                Text("Conectar y Crear Tablas")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
