package com.trafoflow.ui.screens.lotes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.trafoflow.domain.model.*
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LotesScreen(
    viewModel: LotesViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banner de estado / notificaciones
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
            LotesViewMode.LISTA_LOTES -> ListaLotesView(
                uiState = uiState,
                onSearchChange = viewModel::updateSearchQuery,
                onRefresh = viewModel::cargarDatosIniciales,
                onNuevoLote = viewModel::nuevoLote,
                onAbrirLote = viewModel::abrirLote
            )
            LotesViewMode.EDITOR_LOTE -> EditorLoteDeTrafosView(
                uiState = uiState,
                onBack = viewModel::volverALista,
                onUpdateForm = viewModel::updateForm,
                onSelectCliente = viewModel::onSelectCliente,
                onSearchChange = viewModel::updateSearchQuery,
                onToggleOrdenar = viewModel::toggleOrdenarPorCapacidad,
                onAgregarFila = viewModel::agregarFilaTransformador,
                onGenerarEnSerie = viewModel::generarEnSerie,
                onPegarExcel = viewModel::pegarDesdeExcelPortapapeles,
                onDeshacer = viewModel::deshacerCambioTabla,
                onUpdateRow = viewModel::actualizarFilaTransformador,
                onDeleteRow = viewModel::eliminarFilaTransformador,
                onGuardarLote = viewModel::guardarLoteActual,
                onExportarExcel = viewModel::exportarAExcel,
                onGenerarPdf = viewModel::generarPdfOrdenProduccion,
                onAgregarDiferencia = viewModel::agregarDiferenciaAlLote,
                onEliminarDiferencia = viewModel::eliminarDiferenciaDelLote
            )
        }
    }
}

@Composable
private fun ListaLotesView(
    uiState: LotesUiState,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onNuevoLote: () -> Unit,
    onAbrirLote: (LoteResumen) -> Unit
) {
    val filteredLotes = remember(uiState.lotes, uiState.searchQuery) {
        if (uiState.searchQuery.isBlank()) uiState.lotes
        else uiState.lotes.filter { l ->
            l.nombreCliente.contains(uiState.searchQuery, ignoreCase = true) ||
                l.lote.contains(uiState.searchQuery, ignoreCase = true) ||
                l.contrato.contains(uiState.searchQuery, ignoreCase = true) ||
                l.nombreCiudad.contains(uiState.searchQuery, ignoreCase = true) ||
                l.representante.contains(uiState.searchQuery, ignoreCase = true) ||
                l.idEntrada.toString().contains(uiState.searchQuery)
        }
    }

    val totalEntregados = remember(filteredLotes) { filteredLotes.sumOf { it.entregados } }
    val totalPendientes = remember(filteredLotes) { filteredLotes.sumOf { it.pendientes } }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Encabezado con KPIs y acciones
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Lotes Registrados en Planta (${filteredLotes.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Transformadores Entregados: $totalEntregados  •  Pendientes en Planta: $totalPendientes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Buscar por cliente, lote, contrato, ciudad...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.width(340.dp)
                    )
                    FilledTonalIconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Actualizar")
                    }
                    Button(onClick = onNuevoLote) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Nuevo Lote (Ctrl+L)")
                    }
                }
            }
        }

        // Tabla de Lotes (Equivalente moderno de PanelLotes2)
        ElevatedCard(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Cabecera de columnas
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeaderCell("ITEM #", Modifier.width(75.dp))
                        HeaderCell("ENTREGADOS", Modifier.width(105.dp))
                        HeaderCell("PENDIENTES", Modifier.width(105.dp))
                        HeaderCell("CLIENTE", Modifier.weight(1.4f))
                        HeaderCell("LOTE", Modifier.weight(0.9f))
                        HeaderCell("CIUDAD / DESTINO", Modifier.weight(1f))
                        HeaderCell("CONTRATO", Modifier.weight(0.9f))
                        HeaderCell("REPRESENTANTE", Modifier.weight(0.9f))
                        HeaderCell("RECEPCIÓN", Modifier.width(115.dp))
                        HeaderCell("ACCIÓN", Modifier.width(95.dp))
                    }
                }

                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (filteredLotes.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "No hay lotes para mostrar o la base de datos no está conectada.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(onClick = onNuevoLote) {
                                Text("Abrir Hoja de Nuevo Lote")
                            }
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(filteredLotes, key = { it.idEntrada }) { lote ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onAbrirLote(lote) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${lote.idEntrada}",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(75.dp)
                                )
                                BadgeCounter(
                                    count = lote.entregados,
                                    isComplete = lote.pendientes == 0 && lote.entregados > 0,
                                    modifier = Modifier.width(105.dp)
                                )
                                BadgeCounter(
                                    count = lote.pendientes,
                                    isComplete = false,
                                    modifier = Modifier.width(105.dp)
                                )
                                Text(
                                    text = lote.nombreCliente,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1.4f)
                                )
                                Text(
                                    text = lote.lote,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    text = lote.nombreCiudad,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = lote.contrato.ifBlank { "-" },
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    text = lote.representante.ifBlank { "-" },
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    text = lote.fechaRecepcion?.toString() ?: "-",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.width(115.dp)
                                )
                                FilledTonalButton(
                                    onClick = { onAbrirLote(lote) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.width(95.dp)
                                ) {
                                    Text("Abrir", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeCounter(
    count: Int,
    isComplete: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isComplete -> MaterialTheme.colorScheme.tertiaryContainer
        count > 0 -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    Box(modifier = modifier, contentAlignment = Alignment.CenterStart) {
        Surface(
            color = bgColor,
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
private fun EditorLoteDeTrafosView(
    uiState: LotesUiState,
    onBack: () -> Unit,
    onUpdateForm: ((LoteFormState) -> LoteFormState) -> Unit,
    onSelectCliente: (Cliente) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleOrdenar: () -> Unit,
    onAgregarFila: () -> Unit,
    onGenerarEnSerie: (Int) -> Unit,
    onPegarExcel: () -> Unit,
    onDeshacer: () -> Unit,
    onUpdateRow: (Int, TransformadorRow) -> Unit,
    onDeleteRow: (Int) -> Unit,
    onGuardarLote: () -> Unit,
    onExportarExcel: () -> Unit,
    onGenerarPdf: () -> Unit,
    onAgregarDiferencia: (String) -> Unit,
    onEliminarDiferencia: (Int) -> Unit
) {
    var showSerieDialog by remember { mutableStateOf(false) }
    var showDiferenciasDialog by remember { mutableStateOf(false) }
    val form = uiState.form

    val filteredRows = remember(uiState.transformadores, uiState.searchQuery) {
        if (uiState.searchQuery.isBlank()) {
            uiState.transformadores.mapIndexed { index, row -> index to row }
        } else {
            uiState.transformadores.mapIndexedNotNull { index, row ->
                val matches = row.numeroSerie.contains(uiState.searchQuery, ignoreCase = true) ||
                    row.numeroEmpresa.contains(uiState.searchQuery, ignoreCase = true) ||
                    row.marca.contains(uiState.searchQuery, ignoreCase = true) ||
                    row.servicio.contains(uiState.searchQuery, ignoreCase = true)
                if (matches) index to row else null
            }
        }
    }

    val totalKva = remember(uiState.transformadores) {
        uiState.transformadores.sumOf { it.kvaEntrada }
    }
    val totalPeso = remember(uiState.transformadores) {
        uiState.transformadores.sumOf { it.peso }
    }
    val totalAceite = remember(uiState.transformadores) {
        uiState.transformadores.sumOf { it.aceite }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Barra superior del editor de lote (Acciones principales)
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        FilledTonalIconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver a Lotes")
                        }
                        Column {
                            Text(
                                text = if (form.idEntrada != null) "Entrada de Transformadores — Lote #${form.idEntrada} (${form.loteNumero})"
                                else "Nueva Entrada de Transformadores (Nuevo Lote)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Total Trafos: ${uiState.transformadores.size}  •  Total KVA: $totalKva  •  Peso Total: $totalPeso kg  •  Aceite Total: $totalAceite L",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onPegarExcel) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pegar de Excel")
                        }
                        OutlinedButton(onClick = { showSerieDialog = true }) {
                            Icon(Icons.Outlined.AutoAwesomeMotion, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generar en Serie")
                        }
                        OutlinedButton(
                            onClick = onDeshacer,
                            enabled = uiState.undoStack.isNotEmpty()
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Deshacer")
                        }
                        OutlinedButton(onClick = { showDiferenciasDialog = true }) {
                            Icon(Icons.Outlined.ReportProblem, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Diferencias (${uiState.diferenciasLote.size})")
                        }
                        OutlinedButton(onClick = onExportarExcel) {
                            Icon(Icons.Outlined.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Excel")
                        }
                        FilledTonalButton(onClick = onGenerarPdf) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF Orden / Lote")
                        }
                        Button(onClick = onGuardarLote) {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Guardar Lote")
                        }
                    }
                }

                HorizontalDivider()

                // Formulario de Encabezado del Lote (2 filas compactas)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DropdownSelector(
                        label = "Cliente",
                        selectedText = form.selectedCliente?.nombreCliente ?: "Seleccionar...",
                        items = uiState.clientes,
                        itemLabel = { it.nombreCliente },
                        onSelect = onSelectCliente,
                        modifier = Modifier.weight(1.4f)
                    )
                    DropdownSelector(
                        label = "Ciudad / Destino",
                        selectedText = form.selectedCiudad?.nombreCiudad ?: "Seleccionar...",
                        items = uiState.ciudadesCliente,
                        itemLabel = { "${it.nombreCiudad} (${it.direccionCiudad})" },
                        onSelect = { c -> onUpdateForm { it.copy(selectedCiudad = c) } },
                        modifier = Modifier.weight(1.2f)
                    )
                    DropdownSelector(
                        label = "Conductor",
                        selectedText = form.selectedConductor?.nombreConductor ?: "Seleccionar...",
                        items = uiState.conductores,
                        itemLabel = { it.nombreConductor },
                        onSelect = { c -> onUpdateForm { it.copy(selectedConductor = c) } },
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = form.loteNumero,
                        onValueChange = { v -> onUpdateForm { it.copy(loteNumero = v) } },
                        label = { Text("N° Lote") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = form.contrato,
                        onValueChange = { v -> onUpdateForm { it.copy(contrato = v) } },
                        label = { Text("Contrato") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedTextField(
                        value = form.op,
                        onValueChange = { v -> onUpdateForm { it.copy(op = v) } },
                        label = { Text("O.P.") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = form.idEntradaAlmacen,
                        onValueChange = { v -> onUpdateForm { it.copy(idEntradaAlmacen = v) } },
                        label = { Text("N° Entrada Almacén") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedTextField(
                        value = form.centroDeCostos,
                        onValueChange = { v -> onUpdateForm { it.copy(centroDeCostos = v) } },
                        label = { Text("Centro de Costos") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedTextField(
                        value = form.placaVehiculo,
                        onValueChange = { v -> onUpdateForm { it.copy(placaVehiculo = v) } },
                        label = { Text("Placa Vehículo") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = form.representante,
                        onValueChange = { v -> onUpdateForm { it.copy(representante = v) } },
                        label = { Text("Representante") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = form.fechaRecepcion,
                        onValueChange = { v -> onUpdateForm { it.copy(fechaRecepcion = v) } },
                        label = { Text("Fecha Recepción (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = form.esNuevo,
                        onClick = { onUpdateForm { it.copy(esNuevo = !it.esNuevo) } },
                        label = { Text("Trafos Nuevos") }
                    )
                    FilterChip(
                        selected = form.estadoVerificado,
                        onClick = { onUpdateForm { it.copy(estadoVerificado = !it.estadoVerificado) } },
                        label = { Text("Verificado Almacén") }
                    )
                }
            }
        }

        // Grilla editable de Transformadores (Hoja de trabajo con scroll horizontal y vertical)
        ElevatedCard(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Barra de herramientas de la tabla
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(onClick = onAgregarFila) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Agregar Fila")
                        }
                        FilterChip(
                            selected = uiState.ordenarPorCapacidad,
                            onClick = onToggleOrdenar,
                            label = { Text("Ordenar por Fase / KVA / Serie") }
                        )
                    }

                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Filtrar serie, empresa, marca...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.width(280.dp)
                    )
                }

                val horizontalScroll = rememberScrollState()

                // Encabezado fijo de la grilla de transformadores
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(horizontalScroll)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeaderCell("ITEM", Modifier.width(60.dp))
                        HeaderCell("REMISIÓN", Modifier.width(95.dp))
                        HeaderCell("N° EMPRESA", Modifier.width(120.dp))
                        HeaderCell("N° SERIE *", Modifier.width(140.dp))
                        HeaderCell("MARCA", Modifier.width(135.dp))
                        HeaderCell("KVA", Modifier.width(85.dp))
                        HeaderCell("FASE", Modifier.width(65.dp))
                        HeaderCell("TENSIÓN (P/S/T)", Modifier.width(145.dp))
                        HeaderCell("SERVICIO", Modifier.width(150.dp))
                        HeaderCell("TIPO TRAFO", Modifier.width(155.dp))
                        HeaderCell("AÑO", Modifier.width(75.dp))
                        HeaderCell("PESO", Modifier.width(80.dp))
                        HeaderCell("ACEITE(L)", Modifier.width(85.dp))
                        HeaderCell("HERRAJE", Modifier.width(105.dp))
                        HeaderCell("OBSERVACIÓN", Modifier.width(190.dp))
                        HeaderCell("BORRAR", Modifier.width(65.dp))
                    }
                }

                // Filas de transformadores
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(horizontalScroll)
                ) {
                    itemsIndexed(filteredRows, key = { _, pair -> pair.second.idTransformador ?: -(pair.first + 1) }) { _, (realIndex, row) ->
                        TransformadorGridRow(
                            row = row,
                            onUpdate = { updated -> onUpdateRow(realIndex, updated) },
                            onDelete = { onDeleteRow(realIndex) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }

    if (showSerieDialog) {
        GenerarEnSerieDialog(
            onDismiss = { showSerieDialog = false },
            onConfirm = { cantidad ->
                onGenerarEnSerie(cantidad)
                showSerieDialog = false
            }
        )
    }

    if (showDiferenciasDialog) {
        DiferenciasAlmacenDialog(
            diferencias = uiState.diferenciasLote,
            onDismiss = { showDiferenciasDialog = false },
            onAdd = onAgregarDiferencia,
            onDelete = onEliminarDiferencia
        )
    }
}

@Composable
private fun DiferenciasAlmacenDialog(
    diferencias: List<DiferenciaLoteItem>,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
    onDelete: (Int) -> Unit
) {
    var nuevaDif by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Diferencias y Novedades de Almacén del Lote") },
        text = {
            Column(
                modifier = Modifier.width(520.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = nuevaDif,
                        onValueChange = { nuevaDif = it },
                        label = { Text("Descripción de la diferencia o faltante") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onAdd(nuevaDif)
                            nuevaDif = ""
                        },
                        enabled = nuevaDif.isNotBlank()
                    ) {
                        Text("Agregar")
                    }
                }
                HorizontalDivider()
                if (diferencias.isEmpty()) {
                    Text(
                        text = "No hay diferencias reportadas para este lote.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    diferencias.forEach { dif ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "• ${dif.descripcion}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDelete(dif.idDiferencia) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
private fun TransformadorGridRow(
    row: TransformadorRow,
    onUpdate: (TransformadorRow) -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CompactCellField(
            value = row.item.toString(),
            onValueChange = { v -> onUpdate(row.copy(item = v.toIntOrNull() ?: row.item)) },
            width = 56.dp
        )
        Text(
            text = row.numeroRemision.ifBlank { "-" },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(91.dp).padding(horizontal = 4.dp)
        )
        CompactCellField(
            value = row.numeroEmpresa,
            onValueChange = { v -> onUpdate(row.copy(numeroEmpresa = v)) },
            width = 116.dp
        )
        CompactCellField(
            value = row.numeroSerie,
            onValueChange = { v -> onUpdate(row.copy(numeroSerie = v)) },
            width = 136.dp
        )
        CompactCellField(
            value = row.marca,
            onValueChange = { v -> onUpdate(row.copy(marca = v.uppercase())) },
            width = 131.dp
        )
        CompactCellField(
            value = if (row.kvaEntrada == 0.0) "" else row.kvaEntrada.toString(),
            onValueChange = { v -> onUpdate(row.copy(kvaEntrada = v.replace(",", ".").toDoubleOrNull() ?: 0.0)) },
            width = 81.dp
        )
        CompactCellField(
            value = row.fase.toString(),
            onValueChange = { v -> onUpdate(row.copy(fase = v.toIntOrNull()?.coerceIn(1, 3) ?: 1)) },
            width = 61.dp
        )
        CompactCellField(
            value = row.tension,
            onValueChange = { v -> onUpdate(row.copy(tension = v)) },
            width = 141.dp
        )
        CompactDropdownCell(
            selected = row.servicio,
            options = TrafoFlowConstants.SERVICIOS,
            onSelect = { s -> onUpdate(row.copy(servicio = s)) },
            width = 146.dp
        )
        CompactDropdownCell(
            selected = row.tipoTrafo,
            options = TrafoFlowConstants.TIPOS_TRAFO,
            onSelect = { t -> onUpdate(row.copy(tipoTrafo = t)) },
            width = 151.dp
        )
        CompactCellField(
            value = row.ano.toString(),
            onValueChange = { v -> onUpdate(row.copy(ano = v.toIntOrNull() ?: 0)) },
            width = 71.dp
        )
        CompactCellField(
            value = row.peso.toString(),
            onValueChange = { v -> onUpdate(row.copy(peso = v.toIntOrNull() ?: 0)) },
            width = 76.dp
        )
        CompactCellField(
            value = row.aceite.toString(),
            onValueChange = { v -> onUpdate(row.copy(aceite = v.toIntOrNull() ?: 0)) },
            width = 81.dp
        )
        CompactCellField(
            value = row.herraje,
            onValueChange = { v -> onUpdate(row.copy(herraje = v.uppercase())) },
            width = 101.dp
        )
        CompactCellField(
            value = row.observacionEntrada,
            onValueChange = { v -> onUpdate(row.copy(observacionEntrada = v)) },
            width = 186.dp
        )
        IconButton(
            onClick = onDelete,
            modifier = Modifier.width(61.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "Eliminar fila",
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun CompactCellField(
    value: String,
    onValueChange: (String) -> Unit,
    width: Dp
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodySmall,
        modifier = Modifier
            .width(width)
            .height(46.dp)
    )
}

@Composable
private fun CompactDropdownCell(
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    width: Dp
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.width(width)) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
        ) {
            Text(
                text = selected,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, style = MaterialTheme.typography.bodySmall) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun <T> DropdownSelector(
    label: String,
    selectedText: String,
    items: List<T>,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                IconButton(onClick = { expanded = true }) {
                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(itemLabel(item)) },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun GenerarEnSerieDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var cantidadText by remember { mutableStateOf("5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Generar Transformadores en Serie") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Se clonarán los datos del último transformador de la tabla incrementando automáticamente el Item y el N° de Serie consecutivo.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = cantidadText,
                    onValueChange = { cantidadText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Cantidad de filas a insertar") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(cantidadText.toIntOrNull() ?: 0) },
                enabled = (cantidadText.toIntOrNull() ?: 0) in 1..500
            ) {
                Text("Generar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
