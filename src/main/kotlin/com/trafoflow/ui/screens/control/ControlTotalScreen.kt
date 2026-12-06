package com.trafoflow.ui.screens.control

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trafoflow.domain.model.ControlTotalItem
import org.koin.compose.viewmodel.koinViewModel

enum class ControlTab(val title: String) {
    SABANA_TRAZABILIDAD("Sabana General de Trazabilidad"),
    INFORMES_PRODUCCION("Informes y KPIs de Producción")
}

@Composable
fun ControlTotalScreen(
    viewModel: ControlTotalViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableStateOf(ControlTab.SABANA_TRAZABILIDAD) }

    val filtered = remember(uiState.items, uiState.searchQuery, uiState.estadoFiltro) {
        uiState.items.filter { item ->
            val matchesEstado = when (uiState.estadoFiltro) {
                "EN PLANTA" -> item.numeroRemision.isBlank()
                "ENTREGADOS" -> item.numeroRemision.isNotBlank()
                else -> true
            }
            val q = uiState.searchQuery
            val matchesQuery = q.isBlank() ||
                item.numeroSerie.contains(q, ignoreCase = true) ||
                item.numeroEmpresa.contains(q, ignoreCase = true) ||
                item.nombreCliente.contains(q, ignoreCase = true) ||
                item.lote.contains(q, ignoreCase = true) ||
                item.marca.contains(q, ignoreCase = true) ||
                item.numeroRemision.contains(q, ignoreCase = true) ||
                item.noDespacho.contains(q, ignoreCase = true) ||
                item.contrato.contains(q, ignoreCase = true) ||
                item.nombreCiudad.contains(q, ignoreCase = true)
            matchesEstado && matchesQuery
        }
    }

    val totalKva = remember(filtered) { filtered.sumOf { it.kvaSalida } }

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
                            imageVector = Icons.Outlined.Assessment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Control Total e Informes de Producción (${filtered.size} transformadores)",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Potencia Acumulada: $totalKva kVA  •  Trazabilidad completa e indicadores gráficos de planta",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            placeholder = { Text("Buscar serie, cliente, lote, remisión, O.P...") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.width(320.dp)
                        )
                        FilledTonalIconButton(onClick = viewModel::cargarTrazabilidad) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Recargar")
                        }
                        Button(
                            onClick = { viewModel.exportarSabanaAExcel(filtered) },
                            enabled = filtered.isNotEmpty()
                        ) {
                            Icon(Icons.Outlined.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exportar a Excel")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Estado en Planta:", style = MaterialTheme.typography.labelLarge)
                        listOf("TODOS", "EN PLANTA", "ENTREGADOS").forEach { est ->
                            FilterChip(
                                selected = uiState.estadoFiltro == est,
                                onClick = { viewModel.setEstadoFiltro(est) },
                                label = { Text(est) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ControlTab.entries.forEach { tab ->
                            FilterChip(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                label = { Text(tab.title, fontWeight = FontWeight.SemiBold) }
                            )
                        }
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

        when (selectedTab) {
            ControlTab.SABANA_TRAZABILIDAD -> SabanaTrazabilidadTable(
                isLoading = uiState.isLoading,
                filtered = filtered
            )
            ControlTab.INFORMES_PRODUCCION -> InformesDeProduccionDashboard(
                items = filtered
            )
        }
    }
}

@Composable
private fun SabanaTrazabilidadTable(
    isLoading: Boolean,
    filtered: List<ControlTotalItem>
) {
    ElevatedCard(modifier = Modifier.fillMaxSize()) {
        val horizontalScroll = rememberScrollState()
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(horizontalScroll)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ID LOTE", fontWeight = FontWeight.Bold, modifier = Modifier.width(75.dp))
                    Text("CLIENTE", fontWeight = FontWeight.Bold, modifier = Modifier.width(210.dp))
                    Text("LOTE", fontWeight = FontWeight.Bold, modifier = Modifier.width(95.dp))
                    Text("N° SERIE", fontWeight = FontWeight.Bold, modifier = Modifier.width(130.dp))
                    Text("N° EMPRESA", fontWeight = FontWeight.Bold, modifier = Modifier.width(110.dp))
                    Text("FASE", fontWeight = FontWeight.Bold, modifier = Modifier.width(55.dp))
                    Text("MARCA", fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp))
                    Text("KVA ENT/SAL", fontWeight = FontWeight.Bold, modifier = Modifier.width(110.dp))
                    Text("TENSIÓN SAL", fontWeight = FontWeight.Bold, modifier = Modifier.width(130.dp))
                    Text("SERVICIO SAL", fontWeight = FontWeight.Bold, modifier = Modifier.width(130.dp))
                    Text("ESTADO", fontWeight = FontWeight.Bold, modifier = Modifier.width(115.dp))
                    Text("REMISIÓN", fontWeight = FontWeight.Bold, modifier = Modifier.width(105.dp))
                    Text("DESPACHO", fontWeight = FontWeight.Bold, modifier = Modifier.width(105.dp))
                    Text("RECEPCIÓN", fontWeight = FontWeight.Bold, modifier = Modifier.width(110.dp))
                    Text("CIUDAD", fontWeight = FontWeight.Bold, modifier = Modifier.width(130.dp))
                    Text("CONTRATO / O.P.", fontWeight = FontWeight.Bold, modifier = Modifier.width(160.dp))
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(horizontalScroll)
                ) {
                    items(filtered, key = { it.idTransformador }) { item ->
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("#${item.idEntrada}", fontWeight = FontWeight.Bold, modifier = Modifier.width(75.dp))
                            Text(item.nombreCliente, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(210.dp), maxLines = 1)
                            Text(item.lote, fontWeight = FontWeight.Medium, modifier = Modifier.width(95.dp))
                            Text(item.numeroSerie, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(130.dp))
                            Text(item.numeroEmpresa.ifBlank { "-" }, modifier = Modifier.width(110.dp))
                            Text(item.fase.toString(), modifier = Modifier.width(55.dp))
                            Text(item.marca, modifier = Modifier.width(120.dp))
                            Text("${item.kvaEntrada} / ${item.kvaSalida}", modifier = Modifier.width(110.dp))
                            Text(item.tensionSalida, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(130.dp))
                            Text(item.servicioSalida, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(130.dp))
                            Text(item.estado, fontWeight = FontWeight.Medium, modifier = Modifier.width(115.dp))
                            Text(item.numeroRemision.ifBlank { "-" }, modifier = Modifier.width(105.dp))
                            Text(item.noDespacho.ifBlank { "-" }, modifier = Modifier.width(105.dp))
                            Text(item.fechaRecepcion?.toString() ?: "-", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(110.dp))
                            Text(item.nombreCiudad, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(130.dp))
                            Text("${item.contrato} (${item.op})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(160.dp))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

/**
 * Equivalente moderno de InformesDeProduccion.java:
 * Analiza las Unidades y KVA agrupados por Servicio, por Fase (Monofásicos vs Trifásicos) y por Cliente.
 */
@Composable
private fun InformesDeProduccionDashboard(
    items: List<ControlTotalItem>
) {
    val totalUnidades = items.size.coerceAtLeast(1)
    val totalKva = items.sumOf { it.kvaSalida }.coerceAtLeast(1.0)

    val porServicio = remember(items) {
        items.groupBy { it.servicioSalida.ifBlank { "SIN SERVICIO" } }
            .mapValues { (_, list) -> list.size to list.sumOf { it.kvaSalida } }
            .entries.sortedByDescending { it.value.first }
    }

    val porFase = remember(items) {
        items.groupBy { if (it.fase == 3) "Trifásicos (3F)" else "Monofásicos (1F)" }
            .mapValues { (_, list) -> list.size to list.sumOf { it.kvaSalida } }
            .entries.sortedByDescending { it.value.first }
    }

    val porCliente = remember(items) {
        items.groupBy { it.nombreCliente }
            .mapValues { (_, list) -> list.size to list.sumOf { it.kvaSalida } }
            .entries.sortedByDescending { it.value.second }
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Columna 1: Distribución por Tipo de Servicio y por Fase
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Producción por Tipo de Servicio (Unidades y kVA)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    porServicio.forEach { (servicio, pair) ->
                        val (unidades, kva) = pair
                        val progress = (unidades.toFloat() / totalUnidades.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(servicio, fontWeight = FontWeight.SemiBold)
                                Text("$unidades trafos  •  $kva kVA", style = MaterialTheme.typography.bodySmall)
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                        }
                    }
                }
            }

            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Distribución por Fases (Monofásico vs Trifásico)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    porFase.forEach { (faseLabel, pair) ->
                        val (unidades, kva) = pair
                        val progress = (unidades.toFloat() / totalUnidades.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(faseLabel, fontWeight = FontWeight.SemiBold)
                                Text("$unidades trafos  •  $kva kVA", style = MaterialTheme.typography.bodySmall)
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Columna 2: Ranking de Producción por Cliente (Potencia kVA y Unidades)
        ElevatedCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Potencia Procesada por Cliente (kVA y Unidades)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                porCliente.forEach { (cliente, pair) ->
                    val (unidades, kva) = pair
                    val progress = (kva / totalKva).toFloat().coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cliente, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("$kva kVA ($unidades uds)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                    }
                }
            }
        }
    }
}
