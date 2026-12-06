package com.trafoflow.ui.screens.catalogos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trafoflow.domain.model.Cliente
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CatalogosScreen(
    viewModel: CatalogosViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Dataset,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Catálogos Maestros y Configuración de Planta",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Clientes, Destinos, Conductores, Marcas, Herramientas, Tensiones, Aceites, Firmas y Backup",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            placeholder = { Text("Filtrar en tiempo real...") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.width(280.dp)
                        )
                        FilledTonalIconButton(onClick = viewModel::refreshAll) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Recargar de BD")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                PrimaryTabRow(selectedTabIndex = uiState.selectedTab.ordinal) {
                    CatalogTab.entries.forEach { tab ->
                        Tab(
                            selected = uiState.selectedTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            text = { Text(tab.title, fontWeight = FontWeight.Medium) }
                        )
                    }
                }
            }
        }

        uiState.statusMessage?.let { msg ->
            Surface(
                color = if (uiState.isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg,
                        color = if (uiState.isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TextButton(onClick = viewModel::clearMessage) {
                        Text("Cerrar")
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when (uiState.selectedTab) {
                CatalogTab.CLIENTES -> ClientesYCiudadesTab(
                    uiState = uiState,
                    onSelectCliente = viewModel::selectCliente,
                    onAddCliente = viewModel::addCliente,
                    onAddCiudad = viewModel::addCiudadToSelectedCliente
                )
                CatalogTab.CONDUCTORES -> ConductoresTab(
                    uiState = uiState,
                    onAddConductor = viewModel::addConductor,
                    onDeleteConductor = viewModel::deleteConductor
                )
                CatalogTab.MARCAS -> MarcasTab(
                    uiState = uiState,
                    onAddMarca = viewModel::addMarca,
                    onDeleteMarca = viewModel::deleteMarca
                )
                CatalogTab.HERRAMIENTAS -> HerramientasTab(
                    uiState = uiState,
                    onAddHerramienta = viewModel::addHerramienta,
                    onDeleteHerramienta = viewModel::deleteHerramienta
                )
                CatalogTab.TENSIONES_ACEITES -> TensionesYAceitesTab(
                    uiState = uiState,
                    onAddTension = viewModel::addTension,
                    onDeleteTension = viewModel::deleteTension,
                    onAddLiquido = viewModel::addLiquidoAislante,
                    onDeleteLiquido = viewModel::deleteLiquidoAislante,
                    onAddReferencia = viewModel::addReferenciaAceite,
                    onDeleteReferencia = viewModel::deleteReferenciaAceite
                )
                CatalogTab.PERSONAL_BACKUP -> PersonalYBackupTab(
                    uiState = uiState,
                    onGuardarPersonal = viewModel::guardarPersonalFirma,
                    onDeletePersonal = viewModel::deletePersonalFirma,
                    onGenerarBackup = viewModel::generarCopiaDeSeguridad
                )
            }
        }
    }
}

@Composable
private fun ClientesYCiudadesTab(
    uiState: CatalogosUiState,
    onSelectCliente: (Cliente) -> Unit,
    onAddCliente: (nombre: String, nit: String) -> Unit,
    onAddCiudad: (nombre: String, direccion: String, telefono: String) -> Unit
) {
    var nuevoClienteNombre by remember { mutableStateOf("") }
    var nuevoClienteNit by remember { mutableStateOf("") }

    var nuevaCiudadNombre by remember { mutableStateOf("") }
    var nuevaCiudadDireccion by remember { mutableStateOf("") }
    var nuevaCiudadTelefono by remember { mutableStateOf("") }

    val filteredClientes = remember(uiState.clientes, uiState.searchQuery) {
        if (uiState.searchQuery.isBlank()) uiState.clientes
        else uiState.clientes.filter {
            it.nombreCliente.contains(uiState.searchQuery, ignoreCase = true) ||
                it.nitCliente.contains(uiState.searchQuery, ignoreCase = true)
        }
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ElevatedCard(
            modifier = Modifier
                .weight(1.1f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Clientes Registrados (${filteredClientes.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = nuevoClienteNombre,
                        onValueChange = { nuevoClienteNombre = it },
                        label = { Text("Nombre del Cliente") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = nuevoClienteNit,
                        onValueChange = { nuevoClienteNit = it },
                        label = { Text("NIT") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    Button(
                        onClick = {
                            onAddCliente(nuevoClienteNombre, nuevoClienteNit)
                            nuevoClienteNombre = ""
                            nuevoClienteNit = ""
                        },
                        enabled = nuevoClienteNombre.isNotBlank()
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Guardar")
                    }
                }

                HorizontalDivider()

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredClientes, key = { it.idCliente }) { cliente ->
                        val isSelected = uiState.selectedCliente?.idCliente == cliente.idCliente
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCliente(cliente) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = cliente.nombreCliente,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "NIT: ${cliente.nitCliente.ifBlank { "Sin NIT" }} • ID #${cliente.idCliente}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = null
                                )
                            }
                        }
                    }
                }
            }
        }

        ElevatedCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val selected = uiState.selectedCliente
                Text(
                    text = if (selected != null) "Ciudades / Destinos de: ${selected.nombreCliente}" else "Seleccione un cliente",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (selected != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = nuevaCiudadNombre,
                            onValueChange = { nuevaCiudadNombre = it },
                            label = { Text("Ciudad") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = nuevaCiudadDireccion,
                            onValueChange = { nuevaCiudadDireccion = it },
                            label = { Text("Dirección / Destino") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = nuevaCiudadTelefono,
                            onValueChange = { nuevaCiudadTelefono = it },
                            label = { Text("Teléfono") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                        Button(
                            onClick = {
                                onAddCiudad(nuevaCiudadNombre, nuevaCiudadDireccion, nuevaCiudadTelefono)
                                nuevaCiudadNombre = ""
                                nuevaCiudadDireccion = ""
                                nuevaCiudadTelefono = ""
                            },
                            enabled = nuevaCiudadNombre.isNotBlank()
                        ) {
                            Icon(Icons.Outlined.AddLocationAlt, contentDescription = null)
                        }
                    }

                    HorizontalDivider()

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(uiState.ciudadesDelCliente, key = { it.idCiudad }) { ciudad ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(ciudad.nombreCiudad, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "Destino: ${ciudad.direccionCiudad.ifBlank { "N/A" }} • Tel: ${ciudad.telefonoCiudad.ifBlank { "N/A" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "#${ciudad.idCiudad}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConductoresTab(
    uiState: CatalogosUiState,
    onAddConductor: (cedula: String, nombre: String) -> Unit,
    onDeleteConductor: (Int) -> Unit
) {
    var cedula by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }

    val filtered = remember(uiState.conductores, uiState.searchQuery) {
        if (uiState.searchQuery.isBlank()) uiState.conductores
        else uiState.conductores.filter {
            it.nombreConductor.contains(uiState.searchQuery, ignoreCase = true) ||
                it.cedulaConductor.contains(uiState.searchQuery, ignoreCase = true)
        }
    }

    ElevatedCard(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = cedula,
                    onValueChange = { cedula = it },
                    label = { Text("Cédula del Conductor") },
                    singleLine = true,
                    modifier = Modifier.width(240.dp)
                )
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre Completo del Conductor") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onAddConductor(cedula, nombre)
                        cedula = ""
                        nombre = ""
                    },
                    enabled = cedula.isNotBlank() && nombre.isNotBlank()
                ) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Registrar Conductor")
                }
            }

            HorizontalDivider()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.idConductor }) { conductor ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(conductor.nombreConductor, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "C.C. ${conductor.cedulaConductor} • ID #${conductor.idConductor}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteConductor(conductor.idConductor) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Eliminar",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarcasTab(
    uiState: CatalogosUiState,
    onAddMarca: (String) -> Unit,
    onDeleteMarca: (Int) -> Unit
) {
    var nombreMarca by remember { mutableStateOf("") }

    val filtered = remember(uiState.marcas, uiState.searchQuery) {
        if (uiState.searchQuery.isBlank()) uiState.marcas
        else uiState.marcas.filter { it.nombreMarca.contains(uiState.searchQuery, ignoreCase = true) }
    }

    ElevatedCard(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = nombreMarca,
                    onValueChange = { nombreMarca = it },
                    label = { Text("Nueva Marca de Transformador (ej. ABB, SIEMENS, MAGNETRON)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onAddMarca(nombreMarca)
                        nombreMarca = ""
                    },
                    enabled = nombreMarca.isNotBlank()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Registrar Marca")
                }
            }

            HorizontalDivider()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.idMarca }) { marca ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${marca.nombreMarca}  (#${marca.idMarca})",
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(onClick = { onDeleteMarca(marca.idMarca) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Eliminar",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HerramientasTab(
    uiState: CatalogosUiState,
    onAddHerramienta: (nombre: String, tipo: String, codigo: String) -> Unit,
    onDeleteHerramienta: (Int) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("") }
    var codigo by remember { mutableStateOf("") }

    val filtered = remember(uiState.herramientas, uiState.searchQuery) {
        if (uiState.searchQuery.isBlank()) uiState.herramientas
        else uiState.herramientas.filter {
            it.nombreHerramienta.contains(uiState.searchQuery, ignoreCase = true) ||
                it.codigoHerramienta.contains(uiState.searchQuery, ignoreCase = true) ||
                it.tipoHerramienta.contains(uiState.searchQuery, ignoreCase = true)
        }
    }

    ElevatedCard(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre de la Herramienta") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = tipo,
                    onValueChange = { tipo = it },
                    label = { Text("Tipo") },
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
                OutlinedTextField(
                    value = codigo,
                    onValueChange = { codigo = it },
                    label = { Text("Código") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                Button(
                    onClick = {
                        onAddHerramienta(nombre, tipo, codigo)
                        nombre = ""
                        tipo = ""
                        codigo = ""
                    },
                    enabled = nombre.isNotBlank()
                ) {
                    Icon(Icons.Outlined.Build, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar")
                }
            }

            HorizontalDivider()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.idHerramienta }) { h ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(h.nombreHerramienta, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Código: ${h.codigoHerramienta.ifBlank { "N/A" }} • Tipo: ${h.tipoHerramienta.ifBlank { "General" }} • ID #${h.idHerramienta}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteHerramienta(h.idHerramienta) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Eliminar",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TensionesYAceitesTab(
    uiState: CatalogosUiState,
    onAddTension: (primario: String, secundario: String, terciario: String) -> Unit,
    onDeleteTension: (Int) -> Unit,
    onAddLiquido: (String) -> Unit,
    onDeleteLiquido: (Int) -> Unit,
    onAddReferencia: (String) -> Unit,
    onDeleteReferencia: (Int) -> Unit
) {
    var pri by remember { mutableStateOf("") }
    var sec by remember { mutableStateOf("") }
    var ter by remember { mutableStateOf("") }

    var nuevoLiquido by remember { mutableStateOf("") }
    var nuevaReferencia by remember { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Panel 1: Tensiones Normalizadas
        ElevatedCard(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Tensiones Normalizadas (${uiState.tensiones.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = pri,
                        onValueChange = { pri = it },
                        label = { Text("Primaria") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sec,
                        onValueChange = { sec = it },
                        label = { Text("Secundaria") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ter,
                        onValueChange = { ter = it },
                        label = { Text("Terciaria") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onAddTension(pri, sec, ter)
                            pri = ""; sec = ""; ter = ""
                        },
                        enabled = pri.isNotBlank() && sec.isNotBlank()
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                    }
                }
                HorizontalDivider()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(uiState.tensiones, key = { it.id }) { t ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${t.formatted} V", fontWeight = FontWeight.SemiBold)
                                IconButton(onClick = { onDeleteTension(t.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Panel 2: Líquidos Aislantes y Referencias de Aceite
        ElevatedCard(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Líquidos Aislantes y Referencias de Aceite",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = nuevoLiquido,
                        onValueChange = { nuevoLiquido = it },
                        label = { Text("Nuevo Líquido Aislante") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onAddLiquido(nuevoLiquido)
                            nuevoLiquido = ""
                        },
                        enabled = nuevoLiquido.isNotBlank()
                    ) {
                        Text("Agregar")
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = nuevaReferencia,
                        onValueChange = { nuevaReferencia = it },
                        label = { Text("Nueva Referencia de Aceite") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onAddReferencia(nuevaReferencia)
                            nuevaReferencia = ""
                        },
                        enabled = nuevaReferencia.isNotBlank()
                    ) {
                        Text("Agregar")
                    }
                }

                HorizontalDivider()

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(uiState.liquidosAislantes, key = { "L-${it.idLiquido}" }) { l ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Líquido: ${l.nombreLiquido}", fontWeight = FontWeight.SemiBold)
                                IconButton(onClick = { onDeleteLiquido(l.idLiquido) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    items(uiState.referenciasAceite, key = { "R-${it.idReferencia}" }) { r ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Ref. Aceite: ${r.nombreReferencia}", fontWeight = FontWeight.Medium)
                                IconButton(onClick = { onDeleteReferencia(r.idReferencia) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalYBackupTab(
    uiState: CatalogosUiState,
    onGuardarPersonal: (cargo: String, nombre: String) -> Unit,
    onDeletePersonal: (Int) -> Unit,
    onGenerarBackup: () -> Unit
) {
    var cargo by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Panel Izquierdo: Personal de Firmas Oficiales (Órdenes de Producción y Protocolos)
        ElevatedCard(modifier = Modifier.weight(1.2f).fillMaxHeight()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Personal Autorizado para Firmas de Documentos (${uiState.personalFirmas.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = cargo,
                        onValueChange = { cargo = it },
                        label = { Text("Cargo (ej. GERENTE TECNICO)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = { Text("Nombre del Responsable") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    Button(
                        onClick = {
                            onGuardarPersonal(cargo, nombre)
                            cargo = ""; nombre = ""
                        },
                        enabled = cargo.isNotBlank() && nombre.isNotBlank()
                    ) {
                        Text("Guardar")
                    }
                }
                HorizontalDivider()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(uiState.personalFirmas, key = { it.idPersonal }) { p ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    cargo = p.cargo
                                    nombre = p.nombre
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(p.cargo, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(p.nombre, style = MaterialTheme.typography.bodyMedium)
                                }
                                IconButton(onClick = { onDeletePersonal(p.idPersonal) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Panel Derecho: Copia de Seguridad de Base de Datos PostgreSQL (pg_dump)
        ElevatedCard(modifier = Modifier.weight(0.9f).fillMaxHeight()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Backup,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Column {
                        Text(
                            text = "Respaldo de Base de Datos (pg_dump)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Genera un archivo .backup comprimido en formato custom de PostgreSQL",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Ejecutable pg_dump detectado en este equipo:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = uiState.pgDumpPath,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Button(
                    onClick = onGenerarBackup,
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Generar Copia de Seguridad (.backup) Ahora")
                }
            }
        }
    }
}
