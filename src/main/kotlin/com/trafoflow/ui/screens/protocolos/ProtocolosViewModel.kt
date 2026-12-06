package com.trafoflow.ui.screens.protocolos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trafoflow.core.reports.TrafoFlowPdfReportEngine
import com.trafoflow.core.utils.ElectricalFormulas
import com.trafoflow.data.repository.ProtocolosRepository
import com.trafoflow.domain.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

enum class ProtocolosTab(val title: String) {
    LABORATORIO("Laboratorio y Cálculo de Alta Precisión"),
    HISTORIAL("Historial de Protocolos Registrados")
}

data class ProtocolosUiState(
    val selectedTab: ProtocolosTab = ProtocolosTab.LABORATORIO,
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val serieBusquedaLab: String = "20261001",
    val idTransformadorCargado: Int? = null,
    val marcaPlaca: String = "ABB",
    val anoPlaca: Int = 2026,
    val lotePlaca: String = "",
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val input: ProtocoloCalculationInput = ProtocoloCalculationInput(),
    val result: ProtocoloCalculationResult = ElectricalFormulas.calcularProtocoloCompleto(ProtocoloCalculationInput()),
    val tablaNormativaDetectada: String = "monofasicodespuesde1996",
    val protocolosHistorial: List<ProtocoloResumen> = emptyList()
)

class ProtocolosViewModel(
    private val repository: ProtocolosRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProtocolosUiState())
    val uiState: StateFlow<ProtocolosUiState> = _uiState.asStateFlow()

    init {
        recalcular(ProtocoloCalculationInput())
        cargarHistorial()
    }

    fun selectTab(tab: ProtocolosTab) {
        _uiState.update { it.copy(selectedTab = tab, statusMessage = null) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateSerieBusquedaLab(serie: String) {
        _uiState.update { it.copy(serieBusquedaLab = serie) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null, isError = false) }
    }

    fun cargarHistorial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getProtocolosHistorial()
                .onSuccess { list ->
                    _uiState.update { it.copy(isLoading = false, protocolosHistorial = list) }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoading = false) }
                }
        }
    }

    fun buscarTrafoPorSerieEnBd() {
        val serie = _uiState.value.serieBusquedaLab.trim()
        if (serie.isBlank()) return

        viewModelScope.launch {
            repository.buscarTransformadorPorSerie(serie)
                .onSuccess { data ->
                    if (data == null) {
                        _uiState.update {
                            it.copy(
                                statusMessage = "No se encontró un transformador con serie '$serie' en PostgreSQL.",
                                isError = true
                            )
                        }
                    } else {
                        val kva = BigDecimal((data["kva"] as? Double ?: 15.0).toString())
                        val fase = (data["fase"] as? Int ?: 1).let { f -> if (f == 3) 3 else 1 }
                        val vp = (data["vp"] as? Int ?: 13200).takeIf { it > 0 } ?: 13200
                        val vs = (data["vs"] as? Int ?: 240).takeIf { it > 0 } ?: 240
                        val ano = (data["ano"] as? Int ?: 2026).takeIf { it > 1900 } ?: 2026
                        val servicio = (data["servicio"] as? String).orEmpty().ifBlank { "REPARACION" }
                        val cliente = (data["nombreCliente"] as? String).orEmpty()
                        val marca = (data["marca"] as? String).orEmpty()
                        val lote = (data["lote"] as? String).orEmpty()

                        val nuevoInput = _uiState.value.input.copy(
                            kva = kva,
                            fase = fase,
                            voltajePrimario = vp,
                            voltajeSecundario = vs,
                            servicio = servicio,
                            nombreCliente = cliente
                        )
                        val idTrafo = data["idTransformador"] as? Int
                        _uiState.update {
                            it.copy(
                                idTransformadorCargado = idTrafo,
                                marcaPlaca = marca,
                                anoPlaca = ano,
                                lotePlaca = lote,
                                statusMessage = "Datos de placa cargados: Serie $serie • Cliente $cliente • Lote $lote",
                                isError = false
                            )
                        }
                        recalcular(nuevoInput, ano)
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            statusMessage = "Error al consultar serie '$serie': ${err.message}",
                            isError = true
                        )
                    }
                }
        }
    }

    fun guardarProtocoloActualEnBd() {
        val state = _uiState.value
        viewModelScope.launch {
            repository.guardarProtocoloCalculado(
                idTransformador = state.idTransformadorCargado,
                numeroSerieManual = state.serieBusquedaLab,
                input = state.input,
                result = state.result
            ).onSuccess { codigo ->
                _uiState.update {
                    it.copy(
                        statusMessage = "Protocolo '$codigo' registrado exitosamente en PostgreSQL.",
                        isError = false
                    )
                }
                cargarHistorial()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        statusMessage = "No se pudo guardar el protocolo: ${err.message}",
                        isError = true
                    )
                }
            }
        }
    }

    fun generarPdfProtocoloActual() {
        val state = _uiState.value
        val codigo = "A-${(state.protocolosHistorial.size + 1).toString().padStart(4, '0')}-26"
        viewModelScope.launch {
            TrafoFlowPdfReportEngine.generarPdfProtocolo(
                codigoProtocolo = codigo,
                numeroSerie = state.serieBusquedaLab,
                marca = state.marcaPlaca,
                ano = state.anoPlaca,
                input = state.input,
                result = state.result
            ).onSuccess { file ->
                _uiState.update {
                    it.copy(
                        statusMessage = "Certificado PDF de Protocolo generado y abierto: ${file.absolutePath}",
                        isError = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        statusMessage = "Error al generar PDF del protocolo: ${err.message}",
                        isError = true
                    )
                }
            }
        }
    }

    fun updateInput(transform: (ProtocoloCalculationInput) -> ProtocoloCalculationInput) {
        val updated = transform(_uiState.value.input)
        recalcular(updated, _uiState.value.anoPlaca)
    }

    fun updateAnoPlaca(nuevoAno: Int) {
        _uiState.update { it.copy(anoPlaca = nuevoAno) }
        recalcular(_uiState.value.input, nuevoAno)
    }

    fun updateMedicionConmutador(posIndex: Int, uText: String?, vText: String?, wText: String?) {
        val currentList = _uiState.value.input.medicionesConmutador.toMutableList()
        if (posIndex !in currentList.indices) return
        val actual = currentList[posIndex]
        val nuevoU = uText?.let { ElectricalFormulas.parseDecimal(it, actual.first) } ?: actual.first
        val nuevoV = vText?.let { ElectricalFormulas.parseDecimal(it, actual.second) } ?: actual.second
        val nuevoW = wText?.let { ElectricalFormulas.parseDecimal(it, actual.third) } ?: actual.third
        currentList[posIndex] = Triple(nuevoU, nuevoV, nuevoW)
        updateInput { it.copy(medicionesConmutador = currentList) }
    }

    private fun recalcular(nuevoInput: ProtocoloCalculationInput, ano: Int = _uiState.value.anoPlaca) {
        val resultado = ElectricalFormulas.calcularProtocoloCompleto(nuevoInput)
        val tablaNorma = ElectricalFormulas.resolverTablaNormativa(
            servicio = nuevoInput.servicio,
            fase = nuevoInput.fase,
            vp = nuevoInput.voltajePrimario,
            ano = ano,
            esSeco = nuevoInput.refrigeracion.esSeco,
            nombreCliente = nuevoInput.nombreCliente
        )
        _uiState.update {
            it.copy(
                input = nuevoInput,
                result = resultado,
                tablaNormativaDetectada = tablaNorma
            )
        }
    }
}
