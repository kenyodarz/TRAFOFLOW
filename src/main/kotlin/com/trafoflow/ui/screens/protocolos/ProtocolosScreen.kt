package com.trafoflow.ui.screens.protocolos

import androidx.compose.foundation.background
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
import com.trafoflow.core.utils.ElectricalFormulas
import com.trafoflow.domain.model.*
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProtocolosScreen(
    viewModel: ProtocolosViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Barra superior con selector de pestañas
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
                            imageVector = Icons.Outlined.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Protocolos de Pruebas y Laboratorio Eléctrico",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Motor Matemático IEEE 754R BigDecimal (DECIMAL128 - 34 dígitos de precisión)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = uiState.serieBusquedaLab,
                            onValueChange = viewModel::updateSerieBusquedaLab,
                            placeholder = { Text("Cargar placa por N° Serie...") },
                            singleLine = true,
                            modifier = Modifier.width(240.dp)
                        )
                        FilledTonalButton(onClick = viewModel::buscarTrafoPorSerieEnBd) {
                            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cargar Serie")
                        }
                        Button(onClick = viewModel::guardarProtocoloActualEnBd) {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Guardar en BD")
                        }
                        FilledTonalButton(onClick = viewModel::generarPdfProtocoloActual) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Imprimir PDF")
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                PrimaryTabRow(selectedTabIndex = uiState.selectedTab.ordinal) {
                    ProtocolosTab.entries.forEach { tab ->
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

        when (uiState.selectedTab) {
            ProtocolosTab.LABORATORIO -> LaboratorioCalculadoraView(
                uiState = uiState,
                onUpdateInput = viewModel::updateInput,
                onUpdateAno = viewModel::updateAnoPlaca,
                onUpdateTap = viewModel::updateMedicionConmutador
            )
            ProtocolosTab.HISTORIAL -> HistorialProtocolosView(
                uiState = uiState,
                onSearchChange = viewModel::updateSearchQuery,
                onRefresh = viewModel::cargarHistorial
            )
        }
    }
}

@Composable
private fun LaboratorioCalculadoraView(
    uiState: ProtocolosUiState,
    onUpdateInput: ((ProtocoloCalculationInput) -> ProtocoloCalculationInput) -> Unit,
    onUpdateAno: (Int) -> Unit,
    onUpdateTap: (posIndex: Int, u: String?, v: String?, w: String?) -> Unit
) {
    val input = uiState.input
    val res = uiState.result
    val scrollState = rememberScrollState()

    var kvaText by remember(input.kva) { mutableStateOf(input.kva.toPlainString()) }
    var vpText by remember(input.voltajePrimario) { mutableStateOf(input.voltajePrimario.toString()) }
    var vsText by remember(input.voltajeSecundario) { mutableStateOf(input.voltajeSecundario.toString()) }
    var tempText by remember(input.temperaturaEnsayoC) { mutableStateOf(input.temperaturaEnsayoC.toPlainString()) }
    var frecText by remember(input.frecuenciaHz) { mutableStateOf(input.frecuenciaHz.toPlainString()) }

    var resUvText by remember(input.resUV) { mutableStateOf(input.resUV.toPlainString()) }
    var resVwText by remember(input.resVW) { mutableStateOf(input.resVW.toPlainString()) }
    var resWuText by remember(input.resWU) { mutableStateOf(input.resWU.toPlainString()) }

    var resXyText by remember(input.resXY) { mutableStateOf(input.resXY.toPlainString()) }
    var resYzText by remember(input.resYZ) { mutableStateOf(input.resYZ.toPlainString()) }
    var resZxText by remember(input.resZX) { mutableStateOf(input.resZX.toPlainString()) }

    var iuText by remember(input.iU) { mutableStateOf(input.iU.toPlainString()) }
    var ivText by remember(input.iV) { mutableStateOf(input.iV.toPlainString()) }
    var iwText by remember(input.iW) { mutableStateOf(input.iW.toPlainString()) }

    var poText by remember(input.poMedidoW) { mutableStateOf(input.poMedidoW.toPlainString()) }
    var pcuText by remember(input.pcuMedidoW) { mutableStateOf(input.pcuMedidoW.toPlainString()) }
    var vccText by remember(input.vccMedidoV) { mutableStateOf(input.vccMedidoV.toPlainString()) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Columna Izquierda: Entrada de Datos de Placa y Mediciones de Laboratorio
        Column(
            modifier = Modifier
                .weight(1.25f)
                .fillMaxHeight()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Datos Nominales de Placa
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
                        Text(
                            text = "1. Datos Nominales del Transformador",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Tabla Norma: ${uiState.tablaNormativaDetectada}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = kvaText,
                            onValueChange = { v ->
                                kvaText = v
                                onUpdateInput { it.copy(kva = ElectricalFormulas.parseDecimal(v, it.kva)) }
                            },
                            label = { Text("Potencia (kVA)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = vpText,
                            onValueChange = { v ->
                                vpText = v
                                onUpdateInput { it.copy(voltajePrimario = v.toIntOrNull() ?: it.voltajePrimario) }
                            },
                            label = { Text("Voltaje Primario Vp (V)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = vsText,
                            onValueChange = { v ->
                                vsText = v
                                onUpdateInput { it.copy(voltajeSecundario = v.toIntOrNull() ?: it.voltajeSecundario) }
                            },
                            label = { Text("Voltaje Secundario Vs (V)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = uiState.anoPlaca.toString(),
                            onValueChange = { v -> onUpdateAno(v.toIntOrNull() ?: uiState.anoPlaca) },
                            label = { Text("Año") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Fases:", style = MaterialTheme.typography.labelLarge)
                        FilterChip(
                            selected = input.fase == 1,
                            onClick = { onUpdateInput { it.copy(fase = 1) } },
                            label = { Text("Monofásico (1F)") }
                        )
                        FilterChip(
                            selected = input.fase == 3,
                            onClick = { onUpdateInput { it.copy(fase = 3) } },
                            label = { Text("Trifásico (3F)") }
                        )

                        Spacer(Modifier.width(8.dp))
                        Text("Conmutador Pos:", style = MaterialTheme.typography.labelLarge)
                        (1..5).forEach { pos ->
                            FilterChip(
                                selected = input.posicionConmutadorNominal == pos,
                                onClick = { onUpdateInput { it.copy(posicionConmutadorNominal = pos) } },
                                label = { Text("$pos") }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = tempText,
                            onValueChange = { v ->
                                tempText = v
                                onUpdateInput { it.copy(temperaturaEnsayoC = ElectricalFormulas.parseDecimal(v, it.temperaturaEnsayoC)) }
                            },
                            label = { Text("Temp. Ensayo (°C)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = frecText,
                            onValueChange = { v ->
                                frecText = v
                                onUpdateInput { it.copy(frecuenciaHz = ElectricalFormulas.parseDecimal(v, it.frecuenciaHz)) }
                            },
                            label = { Text("Frec. Inducida (Hz)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = input.materialAlta == MaterialConductor.COBRE,
                            onClick = {
                                val next = if (input.materialAlta == MaterialConductor.COBRE) MaterialConductor.ALUMINIO else MaterialConductor.COBRE
                                onUpdateInput { it.copy(materialAlta = next) }
                            },
                            label = { Text("AT: ${input.materialAlta.label}") }
                        )
                        FilterChip(
                            selected = input.materialBaja == MaterialConductor.COBRE,
                            onClick = {
                                val next = if (input.materialBaja == MaterialConductor.COBRE) MaterialConductor.ALUMINIO else MaterialConductor.COBRE
                                onUpdateInput { it.copy(materialBaja = next) }
                            },
                            label = { Text("BT: ${input.materialBaja.label}") }
                        )
                    }
                }
            }

            // 2. Resistencias de Devanados y Ensayos de Vacío / Cortocircuito
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "2. Mediciones de Resistencia Óhmica, Vacío y Cortocircuito",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = resUvText,
                            onValueChange = { v ->
                                resUvText = v
                                onUpdateInput { it.copy(resUV = ElectricalFormulas.parseDecimal(v, it.resUV)) }
                            },
                            label = { Text("R Alta U-V (Ω)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = resVwText,
                            onValueChange = { v ->
                                resVwText = v
                                onUpdateInput { it.copy(resVW = ElectricalFormulas.parseDecimal(v, it.resVW)) }
                            },
                            label = { Text("R Alta V-W (Ω)") },
                            enabled = input.fase == 3,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = resWuText,
                            onValueChange = { v ->
                                resWuText = v
                                onUpdateInput { it.copy(resWU = ElectricalFormulas.parseDecimal(v, it.resWU)) }
                            },
                            label = { Text("R Alta W-U (Ω)") },
                            enabled = input.fase == 3,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = resXyText,
                            onValueChange = { v ->
                                resXyText = v
                                onUpdateInput { it.copy(resXY = ElectricalFormulas.parseDecimal(v, it.resXY)) }
                            },
                            label = { Text("R Baja X-Y (mΩ)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = resYzText,
                            onValueChange = { v ->
                                resYzText = v
                                onUpdateInput { it.copy(resYZ = ElectricalFormulas.parseDecimal(v, it.resYZ)) }
                            },
                            label = { Text("R Baja Y-Z (mΩ)") },
                            enabled = input.fase == 3,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = resZxText,
                            onValueChange = { v ->
                                resZxText = v
                                onUpdateInput { it.copy(resZX = ElectricalFormulas.parseDecimal(v, it.resZX)) }
                            },
                            label = { Text("R Baja Z-X (mΩ)") },
                            enabled = input.fase == 3,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = iuText,
                            onValueChange = { v ->
                                iuText = v
                                onUpdateInput { it.copy(iU = ElectricalFormulas.parseDecimal(v, it.iU)) }
                            },
                            label = { Text("I Vacío Fase U (A)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ivText,
                            onValueChange = { v ->
                                ivText = v
                                onUpdateInput { it.copy(iV = ElectricalFormulas.parseDecimal(v, it.iV)) }
                            },
                            label = { Text("I Vacío Fase V (A)") },
                            enabled = input.fase == 3,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = iwText,
                            onValueChange = { v ->
                                iwText = v
                                onUpdateInput { it.copy(iW = ElectricalFormulas.parseDecimal(v, it.iW)) }
                            },
                            label = { Text("I Vacío Fase W (A)") },
                            enabled = input.fase == 3,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = poText,
                            onValueChange = { v ->
                                poText = v
                                onUpdateInput { it.copy(poMedidoW = ElectricalFormulas.parseDecimal(v, it.poMedidoW)) }
                            },
                            label = { Text("Po Medido Vacío (W)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pcuText,
                            onValueChange = { v ->
                                pcuText = v
                                onUpdateInput { it.copy(pcuMedidoW = ElectricalFormulas.parseDecimal(v, it.pcuMedidoW)) }
                            },
                            label = { Text("Pcu Medido Corto (W)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = vccText,
                            onValueChange = { v ->
                                vccText = v
                                onUpdateInput { it.copy(vccMedidoV = ElectricalFormulas.parseDecimal(v, it.vccMedidoV)) }
                            },
                            label = { Text("Vcc Cortocircuito (V)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Tabla de 5 Posiciones del Conmutador y Tolerancia ±0.5%
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "3. Relación de Transformación por Posición del Conmutador (±0.5%)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("POS", fontWeight = FontWeight.Bold, modifier = Modifier.width(45.dp))
                            Text("TENSIÓN (V)", fontWeight = FontWeight.Bold, modifier = Modifier.width(95.dp))
                            Text("Rn TEÓRICA", fontWeight = FontWeight.Bold, modifier = Modifier.width(95.dp))
                            Text("MÍN (-0.5%)", fontWeight = FontWeight.Bold, modifier = Modifier.width(95.dp))
                            Text("MÁX (+0.5%)", fontWeight = FontWeight.Bold, modifier = Modifier.width(95.dp))
                            Text("ESTADO", fontWeight = FontWeight.Bold, modifier = Modifier.width(90.dp))
                        }
                    }

                    res.posicionesConmutador.forEach { tap ->
                        val isNominal = tap.posicion == input.posicionConmutadorNominal
                        val cumpleTodo = tap.cumpleU && tap.cumpleV && tap.cumpleW
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isNominal) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.surface
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pos ${tap.posicion}",
                                fontWeight = if (isNominal) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.width(45.dp)
                            )
                            Text(
                                text = "${tap.tensionNominalPrimaria.toPlainString()} V",
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(95.dp)
                            )
                            Text(
                                text = tap.rnTeorica.toPlainString(),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(95.dp)
                            )
                            Text(
                                text = tap.rnMinima.toPlainString(),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.width(95.dp)
                            )
                            Text(
                                text = tap.rnMaxima.toPlainString(),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.width(95.dp)
                            )
                            Surface(
                                color = if (cumpleTodo) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.width(90.dp)
                            ) {
                                Text(
                                    text = if (cumpleTodo) "✔ CUMPLE" else "✖ FUERA",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }

        // Columna Derecha: Panel de Resultados Calculados con Alta Precisión BigDecimal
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
                    text = "Resultados Calculados (Precisión BigDecimal)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                HorizontalDivider()

                ResultMetricRow("Tensión de Serie / NBA (BIL)", "${res.tensionSerie} kV  •  BIL ${res.nbaBil} kV")
                ResultMetricRow("Grupo de Conexión y Polaridad", "${res.grupoConexion}  •  ${res.polaridad}")
                ResultMetricRow("Prueba Inducida (Tensión BT / Tiempo)", "${res.tensionPruebaBtKv} V  •  ${res.tiempoPruebaSegundos} s")

                HorizontalDivider()

                ResultMetricRow("Corriente Primaria Nominal (I1)", "${res.i1PrimariaAmp.toPlainString()} A", highlight = true)
                ResultMetricRow("Corriente Secundaria Nominal (I2)", "${res.i2SecundariaAmp.toPlainString()} A", highlight = true)
                ResultMetricRow("Corriente de Excitación Promedio (Io %)", "${res.promedioCorrienteVacioPorc.toPlainString()} %")

                HorizontalDivider()

                ResultMetricRow("Resistencia Promedio AT (R1)", "${res.promedioResistenciaAltaOhm.toPlainString()} Ω")
                ResultMetricRow("Resistencia Promedio BT (R2)", "${res.promedioResistenciaBajaMOhm.toPlainString()} mΩ")
                ResultMetricRow("Constante Material Kc / Factor K", "Kc = ${res.constanteKc.toPlainString()}  •  K = ${res.factorCorreccionTempK.toPlainString()}")

                HorizontalDivider()

                ResultMetricRow("Pérdidas I²R a Temp. Ensayo", "${res.perdidasI2rAmbienteW.toPlainString()} W")
                ResultMetricRow("Pérdidas I²R corregidas a 85°C", "${res.perdidasI2r85W.toPlainString()} W", highlight = true)
                ResultMetricRow("Pérdidas de Cortocircuito Pcu a 85°C", "${res.perdidasPcu85W.toPlainString()} W", highlight = true)

                HorizontalDivider()

                ResultMetricRow("Resistencia % (R% / R85%)", "${res.resistenciaPorcR.toPlainString()} %  /  ${res.resistenciaPorcR85.toPlainString()} %")
                ResultMetricRow("Reactancia de Dispersión (X%)", "${res.reactanciaPorcX.toPlainString()} %")
                ResultMetricRow("Impedancia Medida (Z%)", "${res.impedanciaPorcZ.toPlainString()} %")
                ResultMetricRow("Impedancia Corregida a 85°C (Z85%)", "${res.impedanciaPorcZ85.toPlainString()} %", highlight = true)

                HorizontalDivider()

                ResultMetricRow("Regulación a FP 0.8 (REG %)", "${res.regulacionPorcReg.toPlainString()} %", highlight = true)
                ResultMetricRow("Eficiencia Energética (EF %)", "${res.eficienciaPorcEf.toPlainString()} %", highlight = true)

                HorizontalDivider()

                val gar = res.valoresGarantizados
                Text(
                    text = "Comparativa Medido vs Garantizado Norma NTC (${gar.tablaNorma})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                ResultMetricRow(
                    label = "Io Vacío (Medido <= Garantizado)",
                    value = "${res.promedioCorrienteVacioPorc}%  <=  ${gar.ioGarantizado}%  (${if (res.cumpleIo) "✔ CUMPLE" else "✖ ALTO"})"
                )
                ResultMetricRow(
                    label = "Po Vacío (Medido <= Garantizado)",
                    value = "${input.poMedidoW} W  <=  ${gar.poGarantizado} W  (${if (input.poMedidoW <= gar.poGarantizado) "✔ CUMPLE" else "✖ ALTO"})"
                )
                ResultMetricRow(
                    label = "Pcu 85°C (Medido <= Garantizado)",
                    value = "${res.perdidasPcu85W} W  <=  ${gar.pcuGarantizado} W  (${if (res.cumplePcu85) "✔ CUMPLE" else "✖ ALTO"})"
                )
                ResultMetricRow(
                    label = "Uz 85°C Nominal Norma",
                    value = "Medido: ${res.impedanciaPorcZ85}%  •  Norma: ${gar.uzGarantizado}%"
                )

                HorizontalDivider()

                val dim = res.dimensionesSugeridas
                Text(
                    text = "Dimensiones Físicas Sugeridas del Tanque",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tanque: ${dim.anchoMm} x ${dim.largoMm} x ${dim.altoMm} mm  •  Radiadores: ${dim.elementosRadiador} elem (${dim.largoElementoMm}x${dim.altoElementoMm} mm)",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Acabado: Color ${dim.color}  •  Espesor pintura: ${dim.espesorMicras} μm",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ResultMetricRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            color = if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun HistorialProtocolosView(
    uiState: ProtocolosUiState,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit
) {
    val filtered = remember(uiState.protocolosHistorial, uiState.searchQuery) {
        if (uiState.searchQuery.isBlank()) uiState.protocolosHistorial
        else uiState.protocolosHistorial.filter { p ->
            p.codigo.contains(uiState.searchQuery, ignoreCase = true) ||
                p.numeroSerie.contains(uiState.searchQuery, ignoreCase = true) ||
                p.nombreCliente.contains(uiState.searchQuery, ignoreCase = true) ||
                p.marca.contains(uiState.searchQuery, ignoreCase = true) ||
                p.lote.contains(uiState.searchQuery, ignoreCase = true)
        }
    }

    ElevatedCard(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Protocolos Emitidos (${filtered.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Filtrar por código A-XXX, serie, cliente, lote...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.width(340.dp)
                    )
                    FilledTonalIconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Recargar")
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ID", fontWeight = FontWeight.Bold, modifier = Modifier.width(65.dp))
                    Text("PROTOCOLO", fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp))
                    Text("CLIENTE", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f))
                    Text("N° SERIE", fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp))
                    Text("MARCA", fontWeight = FontWeight.Bold, modifier = Modifier.width(110.dp))
                    Text("KVA", fontWeight = FontWeight.Bold, modifier = Modifier.width(70.dp))
                    Text("FASE", fontWeight = FontWeight.Bold, modifier = Modifier.width(55.dp))
                    Text("TENSIÓN", fontWeight = FontWeight.Bold, modifier = Modifier.width(130.dp))
                    Text("LOTE", fontWeight = FontWeight.Bold, modifier = Modifier.width(95.dp))
                    Text("SERVICIO", fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp))
                }
            }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.idProtocolo }) { p ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#${p.idProtocolo}", modifier = Modifier.width(65.dp))
                        Text(p.codigo, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(120.dp))
                        Text(p.nombreCliente, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.4f))
                        Text(p.numeroSerie, fontWeight = FontWeight.Medium, modifier = Modifier.width(120.dp))
                        Text(p.marca, modifier = Modifier.width(110.dp))
                        Text(p.kvaSalida.toString(), modifier = Modifier.width(70.dp))
                        Text(p.fase.toString(), modifier = Modifier.width(55.dp))
                        Text(p.tension, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(130.dp))
                        Text(p.lote, modifier = Modifier.width(95.dp))
                        Text(p.servicioSalida, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(120.dp))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}
