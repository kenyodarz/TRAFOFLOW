package com.trafoflow.ui.screens.remisiones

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
fun RemisionesScreen(
    viewModel: RemisionesViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showNuevaDialog by remember { mutableStateOf(false) }

    val filtered = remember(uiState.remisiones, uiState.searchQuery) {
        if (uiState.searchQuery.isBlank()) uiState.remisiones
        else uiState.remisiones.filter { r ->
            r.numeroRemision.contains(uiState.searchQuery, ignoreCase = true) ||
                r.nombreCliente.contains(uiState.searchQuery, ignoreCase = true) ||
                r.noDespacho.contains(uiState.searchQuery, ignoreCase = true) ||
                r.conductor.contains(uiState.searchQuery, ignoreCase = true) ||
                r.placa.contains(uiState.searchQuery, ignoreCase = true) ||
                r.contrato.contains(uiState.searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Remisiones Emitidas TRAFOFLOW y Consorcio (${filtered.size})",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Control de remisiones Con Retorno y Sin Retorno para TRAFOFLOW, Consorcio y Medidores",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            placeholder = { Text("Buscar por N° remisión, cliente, placa...") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.width(300.dp)
                        )
                        FilledTonalIconButton(onClick = viewModel::cargarRemisiones) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Recargar")
                        }
                        Button(onClick = { showNuevaDialog = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Nueva Remisión")
                        }
                    }
                }

                // Filtros rápidos por Tipo y Empresa
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tipo:", style = MaterialTheme.typography.labelLarge)
                    listOf("TODAS", "CON RETORNO", "SIN RETORNO").forEach { tipo ->
                        FilterChip(
                            selected = uiState.tipoFiltro == tipo,
                            onClick = { viewModel.setTipoFiltro(tipo) },
                            label = { Text(tipo) }
                        )
                    }

                    Spacer(Modifier.width(16.dp))
                    Text("Empresa:", style = MaterialTheme.typography.labelLarge)
                    listOf("TODAS", "TRAFOFLOW", "CONSORCIO", "MEDIDORES").forEach { emp ->
                        FilterChip(
                            selected = uiState.empresaFiltro == emp,
                            onClick = { viewModel.setEmpresaFiltro(emp) },
                            label = { Text(emp) }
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
                        Text("REMISIÓN", fontWeight = FontWeight.Bold, modifier = Modifier.width(110.dp))
                        Text("DESPACHO", fontWeight = FontWeight.Bold, modifier = Modifier.width(105.dp))
                        Text("FECHA", fontWeight = FontWeight.Bold, modifier = Modifier.width(105.dp))
                        Text("CLIENTE", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f))
                        Text("CIUDAD / DESTINO", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
                        Text("CONDUCTOR / PLACA", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
                        Text("EMPRESA / TIPO", fontWeight = FontWeight.Bold, modifier = Modifier.width(165.dp))
                        Text("FACTURA", fontWeight = FontWeight.Bold, modifier = Modifier.width(95.dp))
                        Text("ACCIÓN", fontWeight = FontWeight.Bold, modifier = Modifier.width(80.dp))
                    }
                }

                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(filtered, key = { it.idRemision }) { r ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = r.numeroRemision.ifBlank { "#${r.idRemision}" },
                                    fontWeight = FontWeight.Bold,
                                    color = if (r.estadoActiva) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.width(110.dp)
                                )
                                Text(r.noDespacho.ifBlank { "-" }, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(105.dp))
                                Text(r.fechaRemision?.toString() ?: "-", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(105.dp))
                                Text(r.nombreCliente, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.4f))
                                Text("${r.ciudad} (${r.destino})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.1f))
                                Text("${r.conductor} • ${r.placa}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.1f))
                                Column(modifier = Modifier.width(165.dp)) {
                                    Text(r.empresaRemision, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                                    Text(r.tipoRemision, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(r.facturaNumero.ifBlank { "-" }, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(95.dp))
                                Row(
                                    modifier = Modifier.width(80.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { viewModel.generarPdfDeRemision(r) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.PictureAsPdf,
                                            contentDescription = "Imprimir PDF Remisión",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (r.estadoActiva) {
                                        IconButton(onClick = { viewModel.anularRemision(r) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Cancel,
                                                contentDescription = "Anular remisión",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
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

    if (showNuevaDialog) {
        NuevaRemisionDialog(
            clientes = uiState.clientes,
            onDismiss = { showNuevaDialog = false },
            onConfirm = { cliId, num, ciu, dest, cond, ced, placa, tel, cont, cc, tipo, emp, serv, fact ->
                viewModel.crearNuevaRemision(cliId, num, ciu, dest, cond, ced, placa, tel, cont, cc, tipo, emp, serv, fact)
                showNuevaDialog = false
            }
        )
    }
}

@Composable
private fun NuevaRemisionDialog(
    clientes: List<Cliente>,
    onDismiss: () -> Unit,
    onConfirm: (
        idCliente: Int, numero: String, ciudad: String, destino: String,
        conductor: String, cedula: String, placa: String, telefono: String,
        contrato: String, centroCostos: String, tipo: String, empresa: String,
        servicio: String, factura: String
    ) -> Unit
) {
    var selectedCliente by remember { mutableStateOf(clientes.firstOrNull()) }
    var expandedCli by remember { mutableStateOf(false) }
    var numero by remember { mutableStateOf("") }
    var empresa by remember { mutableStateOf("TRAFOFLOW") }
    var tipo by remember { mutableStateOf("CON RETORNO") }
    var ciudad by remember { mutableStateOf("") }
    var destino by remember { mutableStateOf("") }
    var conductor by remember { mutableStateOf("") }
    var cedula by remember { mutableStateOf("") }
    var placa by remember { mutableStateOf("") }
    var contrato by remember { mutableStateOf("") }
    var servicio by remember { mutableStateOf("REPARACION") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Emitir Nueva Remisión") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("TRAFOFLOW", "CONSORCIO", "MEDIDORES").forEach { emp ->
                        FilterChip(
                            selected = empresa == emp,
                            onClick = { empresa = emp },
                            label = { Text(emp) }
                        )
                    }
                    listOf("CON RETORNO", "SIN RETORNO").forEach { t ->
                        FilterChip(
                            selected = tipo == t,
                            onClick = { tipo = t },
                            label = { Text(t) }
                        )
                    }
                }

                Box {
                    OutlinedTextField(
                        value = selectedCliente?.nombreCliente ?: "Seleccione cliente...",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Cliente") },
                        trailingIcon = {
                            IconButton(onClick = { expandedCli = true }) {
                                Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedCli = true }
                    )
                    DropdownMenu(
                        expanded = expandedCli,
                        onDismissRequest = { expandedCli = false },
                        modifier = Modifier.heightIn(max = 260.dp)
                    ) {
                        clientes.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.nombreCliente) },
                                onClick = {
                                    selectedCliente = c
                                    expandedCli = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = numero,
                        onValueChange = { numero = it },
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
                onClick = {
                    val cli = selectedCliente ?: return@Button
                    onConfirm(cli.idCliente, numero, ciudad, destino, conductor, cedula, placa, "", contrato, "", tipo, empresa, servicio, "")
                },
                enabled = selectedCliente != null && numero.isNotBlank()
            ) {
                Text("Guardar Remisión")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
