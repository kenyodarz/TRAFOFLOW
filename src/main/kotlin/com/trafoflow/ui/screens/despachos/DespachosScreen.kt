package com.trafoflow.ui.screens.despachos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trafoflow.domain.model.*
import org.koin.compose.viewmodel.koinViewModel
import java.time.format.DateTimeFormatter

@Composable
fun DespachosScreen(
    viewModel: DespachosViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        uiState.statusMessage?.let { msg ->
            Surface(
                color = if (uiState.isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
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

        when (uiState.viewMode) {
            DespachosViewMode.LISTA_DESPACHOS -> ListaDespachosView(
                uiState = uiState,
                onSearchChange = viewModel::updateSearchQuery,
                onToggleSoloPendientes = viewModel::toggleSoloPendientes,
                onRefresh = viewModel::cargarDespachos,
                onCrearDespacho = viewModel::crearNuevoDespacho,
                onAbrirDespacho = viewModel::abrirDetalleDespacho,
                onTerminarDespacho = viewModel::terminarDespacho,
                onEliminarDespacho = viewModel::eliminarDespacho
            )
            DespachosViewMode.DETALLE_DESPACHO_A_REMISION -> DetalleDespachoARemisionView(
                uiState = uiState,
                onBack = viewModel::volverALista,
                onSearchChange = viewModel::updateSearchQuery,
                onToggleAsignacion = viewModel::toggleAsignacionTrafo,
                onEmitirRemision = viewModel::emitirRemisionDeDespachoActual
            )
        }
    }
}

@Composable
private fun ListaDespachosView(
    uiState: DespachosUiState,
    onSearchChange: (String) -> Unit,
    onToggleSoloPendientes: () -> Unit,
    onRefresh: () -> Unit,
    onCrearDespacho: (idCliente: Int, noDespacho: String, descripcion: String) -> Unit,
    onAbrirDespacho: (DespachoItem) -> Unit,
    onTerminarDespacho: (DespachoItem) -> Unit,
    onEliminarDespacho: (DespachoItem) -> Unit
) {
    var showNuevoDialog by remember { mutableStateOf(false) }

    val filtered = remember(uiState.despachos, uiState.searchQuery, uiState.soloPendientes) {
        uiState.despachos.filter { d ->
            val matchesPendiente = !uiState.soloPendientes || !d.estadoTerminado
            val matchesQuery = uiState.searchQuery.isBlank() ||
                d.noDespacho.contains(uiState.searchQuery, ignoreCase = true) ||
                d.nombreCliente.contains(uiState.searchQuery, ignoreCase = true) ||
                d.descripcion.contains(uiState.searchQuery, ignoreCase = true) ||
                d.nombreUsuario.contains(uiState.searchQuery, ignoreCase = true)
            matchesPendiente && matchesQuery
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Gestión de Despachos de Transformadores (${filtered.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Haz clic en un despacho para asignar transformadores de planta, registrar causa de falla y emitir su Remisión",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = uiState.soloPendientes,
                        onClick = onToggleSoloPendientes,
                        label = { Text("Solo en Proceso") }
                    )
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Buscar por N° despacho, cliente...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.width(280.dp)
                    )
                    FilledTonalIconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Recargar")
                    }
                    Button(onClick = { showNuevoDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Nuevo Despacho")
                    }
                }
            }
        }

        ElevatedCard(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ID", fontWeight = FontWeight.Bold, modifier = Modifier.width(65.dp))
                        Text("N° DESPACHO", fontWeight = FontWeight.Bold, modifier = Modifier.width(140.dp))
                        Text("FECHA CREACIÓN", fontWeight = FontWeight.Bold, modifier = Modifier.width(155.dp))
                        Text("CLIENTE", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f))
                        Text("DESCRIPCIÓN", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                        Text("PREPARADOR", fontWeight = FontWeight.Bold, modifier = Modifier.width(130.dp))
                        Text("ESTADO", fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp))
                        Text("ACCIONES", fontWeight = FontWeight.Bold, modifier = Modifier.width(175.dp))
                    }
                }

                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    val fmt = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm") }
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(filtered, key = { it.idDespacho }) { d ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onAbrirDespacho(d) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("#${d.idDespacho}", fontWeight = FontWeight.Bold, modifier = Modifier.width(65.dp))
                                Text(d.noDespacho, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(140.dp))
                                Text(d.fechaDespacho?.format(fmt) ?: "-", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(155.dp))
                                Text(d.nombreCliente, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.4f))
                                Text(d.descripcion.ifBlank { "-" }, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.2f))
                                Text(d.nombreUsuario.ifBlank { "-" }, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(130.dp))
                                Box(modifier = Modifier.width(120.dp)) {
                                    Surface(
                                        color = if (d.estadoTerminado) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = if (d.estadoTerminado) "TERMINADO" else "EN PROCESO",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.width(175.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilledTonalButton(
                                        onClick = { onAbrirDespacho(d) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Trafos / Remisión", style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (!d.estadoTerminado) {
                                        IconButton(onClick = { onTerminarDespacho(d) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = "Dar por terminado",
                                                tint = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onEliminarDespacho(d) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Eliminar y devolver trafos a planta",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }

    if (showNuevoDialog) {
        NuevoDespachoDialog(
            clientes = uiState.clientes,
            onDismiss = { showNuevoDialog = false },
            onConfirm = { idCliente, noDespacho, desc ->
                onCrearDespacho(idCliente, noDespacho, desc)
                showNuevoDialog = false
            }
        )
    }
}

/**
 * Vista combinada equivalente a PrepararDespacho.java + DespachoARemision2.java:
 * Permite marcar transformadores del cliente en planta para incluirlos en el despacho,
 * seleccionar su Servicio de Salida y Causa de Falla, y emitir la Remisión en un clic.
 */
@Composable
private fun DetalleDespachoARemisionView(
    uiState: DespachosUiState,
    onBack: () -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleAsignacion: (trafo: DespachoTrafoItem, asignar: Boolean, servicioSalida: String, causaDeFalla: String) -> Unit,
    onEmitirRemision: (
        numeroRemision: String, ciudad: String, destino: String,
        conductor: String, cedula: String, placa: String,
        contrato: String, tipoRemision: String, empresaRemision: String
    ) -> Unit
) {
    val despacho = uiState.selectedDespacho ?: return
    var showEmitirRemisionDialog by remember { mutableStateOf(false) }

    val filtered = remember(uiState.trafosDespacho, uiState.searchQuery) {
        if (uiState.searchQuery.isBlank()) uiState.trafosDespacho
        else uiState.trafosDespacho.filter { t ->
            t.numeroSerie.contains(uiState.searchQuery, ignoreCase = true) ||
                t.lote.contains(uiState.searchQuery, ignoreCase = true) ||
                t.marca.contains(uiState.searchQuery, ignoreCase = true) ||
                t.numeroEmpresa.contains(uiState.searchQuery, ignoreCase = true)
        }
    }

    val asignados = remember(uiState.trafosDespacho) {
        uiState.trafosDespacho.filter { it.idDespachoAsignado == despacho.idDespacho }
    }
    val kvaTotalAsignado = remember(asignados) { asignados.sumOf { it.kvaSalida } }
    val pesoTotalAsignado = remember(asignados) { asignados.sumOf { it.peso } }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalIconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver a Despachos")
                    }
                    Column {
                        Text(
                            text = "Preparar Despacho ${despacho.noDespacho} — ${despacho.nombreCliente}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Asignados a este Despacho: ${asignados.size} trafos  •  Potencia Total: $kvaTotalAsignado kVA  •  Peso Total: $pesoTotalAsignado kg",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Filtrar serie, lote, marca...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.width(260.dp)
                    )
                    Button(
                        onClick = { showEmitirRemisionDialog = true },
                        enabled = asignados.any { it.idRemisionAsignada == null }
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pasar Despacho a Remisión")
                    }
                }
            }
        }

        ElevatedCard(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("INCLUIR", fontWeight = FontWeight.Bold, modifier = Modifier.width(75.dp))
                        Text("LOTE", fontWeight = FontWeight.Bold, modifier = Modifier.width(110.dp))
                        Text("N° SERIE", fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp))
                        Text("N° EMPRESA", fontWeight = FontWeight.Bold, modifier = Modifier.width(105.dp))
                        Text("MARCA", fontWeight = FontWeight.Bold, modifier = Modifier.width(110.dp))
                        Text("KVA / FASE", fontWeight = FontWeight.Bold, modifier = Modifier.width(95.dp))
                        Text("SERVICIO SALIDA", fontWeight = FontWeight.Bold, modifier = Modifier.width(155.dp))
                        Text("CAUSA DE FALLA", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("REMISIÓN", fontWeight = FontWeight.Bold, modifier = Modifier.width(110.dp))
                    }
                }

                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filtered, key = { it.idTransformador }) { trafo ->
                        val estaAsignado = trafo.idDespachoAsignado == despacho.idDespacho
                        var servicioSel by remember(trafo.servicioSalida) { mutableStateOf(trafo.servicioSalida) }
                        var causaSel by remember(trafo.causaDeFalla) { mutableStateOf(trafo.causaDeFalla) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.width(75.dp)) {
                                Checkbox(
                                    checked = estaAsignado,
                                    onCheckedChange = { checked ->
                                        onToggleAsignacion(trafo, checked, servicioSel, causaSel)
                                    },
                                    enabled = trafo.idRemisionAsignada == null
                                )
                            }
                            Text(trafo.lote, fontWeight = FontWeight.Medium, modifier = Modifier.width(110.dp))
                            Text(trafo.numeroSerie, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(120.dp))
                            Text(trafo.numeroEmpresa.ifBlank { "-" }, modifier = Modifier.width(105.dp))
                            Text(trafo.marca, modifier = Modifier.width(110.dp))
                            Text("${trafo.kvaSalida} (${trafo.fase}F)", modifier = Modifier.width(95.dp))

                            // Selector rápido de Servicio de Salida
                            SmallOptionDropdown(
                                selected = servicioSel,
                                options = TrafoFlowConstants.SERVICIOS,
                                onSelect = { nuevoServ ->
                                    servicioSel = nuevoServ
                                    if (estaAsignado) {
                                        onToggleAsignacion(trafo, true, nuevoServ, causaSel)
                                    }
                                },
                                modifier = Modifier.width(150.dp).padding(end = 8.dp)
                            )

                            // Selector rápido de Causa de Falla
                            SmallOptionDropdown(
                                selected = causaSel,
                                options = CausasFalla.LISTA,
                                onSelect = { nuevaCausa ->
                                    causaSel = nuevaCausa
                                    if (estaAsignado) {
                                        onToggleAsignacion(trafo, true, servicioSel, nuevaCausa)
                                    }
                                },
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )

                            Text(
                                text = trafo.numeroRemision.ifBlank { "Sin Remisión" },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (trafo.numeroRemision.isNotBlank()) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(110.dp)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }

    if (showEmitirRemisionDialog) {
        EmitirRemisionDesdeDespachoDialog(
            noDespacho = despacho.noDespacho,
            nombreCliente = despacho.nombreCliente,
            onDismiss = { showEmitirRemisionDialog = false },
            onConfirm = { num, ciu, dest, cond, ced, placa, cont, tipo, emp ->
                onEmitirRemision(num, ciu, dest, cond, ced, placa, cont, tipo, emp)
                showEmitirRemisionDialog = false
            }
        )
    }
}

@Composable
private fun SmallOptionDropdown(
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier.fillMaxWidth().height(38.dp)
        ) {
            Text(selected, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt, style = MaterialTheme.typography.bodySmall) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun EmitirRemisionDesdeDespachoDialog(
    noDespacho: String,
    nombreCliente: String,
    onDismiss: () -> Unit,
    onConfirm: (
        numeroRemision: String, ciudad: String, destino: String,
        conductor: String, cedula: String, placa: String,
        contrato: String, tipoRemision: String, empresaRemision: String
    ) -> Unit
) {
    var numeroRemision by remember { mutableStateOf("REM-$noDespacho") }
    var empresa by remember { mutableStateOf("TRAFOFLOW") }
    var tipo by remember { mutableStateOf("CON RETORNO") }
    var ciudad by remember { mutableStateOf("MEDELLIN") }
    var destino by remember { mutableStateOf("BODEGA CLIENTE") }
    var conductor by remember { mutableStateOf("CARLOS ALBERTO MENDOZA") }
    var cedula by remember { mutableStateOf("72245890") }
    var placa by remember { mutableStateOf("SXT-842") }
    var contrato by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Generar Remisión para Despacho $noDespacho") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cliente: $nombreCliente", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("TRAFOFLOW", "CONSORCIO").forEach { emp ->
                        FilterChip(selected = empresa == emp, onClick = { empresa = emp }, label = { Text(emp) })
                    }
                    listOf("CON RETORNO", "SIN RETORNO").forEach { t ->
                        FilterChip(selected = tipo == t, onClick = { tipo = t }, label = { Text(t) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = numeroRemision,
                        onValueChange = { numeroRemision = it },
                        label = { Text("N° Remisión *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = contrato,
                        onValueChange = { contrato = it },
                        label = { Text("Contrato") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ciudad,
                        onValueChange = { ciudad = it },
                        label = { Text("Ciudad") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = destino,
                        onValueChange = { destino = it },
                        label = { Text("Destino") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = conductor,
                        onValueChange = { conductor = it },
                        label = { Text("Conductor") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = cedula,
                        onValueChange = { cedula = it },
                        label = { Text("Cédula") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedTextField(
                        value = placa,
                        onValueChange = { placa = it },
                        label = { Text("Placa") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(numeroRemision, ciudad, destino, conductor, cedula, placa, contrato, tipo, empresa) },
                enabled = numeroRemision.isNotBlank()
            ) {
                Text("Emitir Remisión y Entregar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun NuevoDespachoDialog(
    clientes: List<Cliente>,
    onDismiss: () -> Unit,
    onConfirm: (idCliente: Int, noDespacho: String, descripcion: String) -> Unit
) {
    var selectedCliente by remember { mutableStateOf(clientes.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    var noDespacho by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Preparar Nuevo Despacho") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box {
                    OutlinedTextField(
                        value = selectedCliente?.nombreCliente ?: "Seleccione un cliente...",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Cliente") },
                        trailingIcon = {
                            IconButton(onClick = { expanded = true }) {
                                Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = true }
                    )
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.heightIn(max = 280.dp)
                    ) {
                        clientes.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.nombreCliente) },
                                onClick = {
                                    selectedCliente = c
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = noDespacho,
                    onValueChange = { noDespacho = it },
                    label = { Text("Número / Código de Despacho") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text("Descripción u Observaciones") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cli = selectedCliente ?: return@Button
                    onConfirm(cli.idCliente, noDespacho, descripcion)
                },
                enabled = selectedCliente != null && noDespacho.isNotBlank()
            ) {
                Text("Crear Despacho")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
