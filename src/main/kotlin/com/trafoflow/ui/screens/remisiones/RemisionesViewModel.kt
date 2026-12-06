package com.trafoflow.ui.screens.remisiones

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trafoflow.core.reports.TrafoFlowPdfReportEngine
import com.trafoflow.data.repository.CatalogRepository
import com.trafoflow.data.repository.LogisticaRepository
import com.trafoflow.domain.model.Cliente
import com.trafoflow.domain.model.RemisionItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RemisionesUiState(
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val tipoFiltro: String = "TODAS",    // "TODAS", "CON RETORNO", "SIN RETORNO"
    val empresaFiltro: String = "TODAS", // "TODAS", "TRAFOFLOW", "CONSORCIO", "MEDIDORES"
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val remisiones: List<RemisionItem> = emptyList(),
    val clientes: List<Cliente> = emptyList()
)

class RemisionesViewModel(
    private val logisticaRepository: LogisticaRepository,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RemisionesUiState())
    val uiState: StateFlow<RemisionesUiState> = _uiState.asStateFlow()

    init {
        cargarRemisiones()
    }

    fun cargarRemisiones() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null, isError = false) }
            val remRes = logisticaRepository.getRemisiones(state.tipoFiltro, state.empresaFiltro)
            val cliRes = catalogRepository.getClientes()
            val err = remRes.exceptionOrNull()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    remisiones = remRes.getOrDefault(emptyList()),
                    clientes = cliRes.getOrDefault(emptyList()),
                    statusMessage = err?.let { e -> "Error al cargar remisiones: ${e.message}" },
                    isError = err != null
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setTipoFiltro(tipo: String) {
        _uiState.update { it.copy(tipoFiltro = tipo) }
        cargarRemisiones()
    }

    fun setEmpresaFiltro(empresa: String) {
        _uiState.update { it.copy(empresaFiltro = empresa) }
        cargarRemisiones()
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null, isError = false) }
    }

    fun crearNuevaRemision(
        idCliente: Int,
        numeroRemision: String,
        ciudad: String,
        destino: String,
        conductor: String,
        cedula: String,
        placa: String,
        telefono: String,
        contrato: String,
        centroDeCostos: String,
        tipoRemision: String,
        empresaRemision: String,
        servicioRemision: String,
        facturaNumero: String
    ) {
        if (numeroRemision.isBlank()) return
        viewModelScope.launch {
            logisticaRepository.crearRemision(
                idCliente = idCliente,
                numeroRemision = numeroRemision,
                ciudad = ciudad,
                destino = destino,
                conductor = conductor,
                cedula = cedula,
                placa = placa,
                telefono = telefono,
                contrato = contrato,
                centroDeCostos = centroDeCostos,
                tipoRemision = tipoRemision,
                empresaRemision = empresaRemision,
                servicioRemision = servicioRemision,
                facturaNumero = facturaNumero
            ).onSuccess { id ->
                _uiState.update {
                    it.copy(
                        statusMessage = "Remisión '$numeroRemision' (#$id) registrada exitosamente.",
                        isError = false
                    )
                }
                cargarRemisiones()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        statusMessage = "Error al crear remisión: ${err.message}",
                        isError = true
                    )
                }
            }
        }
    }

    fun anularRemision(remision: RemisionItem) {
        viewModelScope.launch {
            logisticaRepository.anularRemision(remision.idRemision)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            statusMessage = "Remisión ${remision.numeroRemision} anulada.",
                            isError = false
                        )
                    }
                    cargarRemisiones()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            statusMessage = "Error al anular remisión: ${err.message}",
                            isError = true
                        )
                    }
                }
        }
    }

    fun generarPdfDeRemision(remision: RemisionItem) {
        viewModelScope.launch {
            TrafoFlowPdfReportEngine.generarPdfRemision(remision)
                .onSuccess { file ->
                    _uiState.update {
                        it.copy(
                            statusMessage = "PDF Oficial de Remisión '${remision.numeroRemision}' generado y abierto: ${file.absolutePath}",
                            isError = false
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            statusMessage = "Error al generar PDF de remisión: ${err.message}",
                            isError = true
                        )
                    }
                }
        }
    }
}
