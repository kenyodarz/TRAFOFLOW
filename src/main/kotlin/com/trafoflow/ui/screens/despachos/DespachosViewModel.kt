package com.trafoflow.ui.screens.despachos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trafoflow.data.repository.CatalogRepository
import com.trafoflow.data.repository.LogisticaRepository
import com.trafoflow.domain.model.Cliente
import com.trafoflow.domain.model.DespachoItem
import com.trafoflow.domain.model.DespachoTrafoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DespachosViewMode {
    LISTA_DESPACHOS,
    DETALLE_DESPACHO_A_REMISION
}

data class DespachosUiState(
    val viewMode: DespachosViewMode = DespachosViewMode.LISTA_DESPACHOS,
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val soloPendientes: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val despachos: List<DespachoItem> = emptyList(),
    val clientes: List<Cliente> = emptyList(),
    val selectedDespacho: DespachoItem? = null,
    val trafosDespacho: List<DespachoTrafoItem> = emptyList()
)

class DespachosViewModel(
    private val logisticaRepository: LogisticaRepository,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DespachosUiState())
    val uiState: StateFlow<DespachosUiState> = _uiState.asStateFlow()

    init {
        cargarDespachos()
    }

    fun cargarDespachos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null, isError = false) }
            val despachosRes = logisticaRepository.getDespachos()
            val clientesRes = catalogRepository.getClientes()
            val err = despachosRes.exceptionOrNull()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    despachos = despachosRes.getOrDefault(emptyList()),
                    clientes = clientesRes.getOrDefault(emptyList()),
                    statusMessage = err?.let { e -> "No se pudieron cargar los despachos: ${e.message}" },
                    isError = err != null
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleSoloPendientes() {
        _uiState.update { it.copy(soloPendientes = !it.soloPendientes) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null, isError = false) }
    }

    fun abrirDetalleDespacho(despacho: DespachoItem) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    viewMode = DespachosViewMode.DETALLE_DESPACHO_A_REMISION,
                    selectedDespacho = despacho,
                    searchQuery = "",
                    statusMessage = null
                )
            }
            logisticaRepository.getTransformadoresParaDespacho(despacho.idDespacho, despacho.idCliente)
                .onSuccess { trafos ->
                    _uiState.update { it.copy(isLoading = false, trafosDespacho = trafos) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = "Error al cargar transformadores del despacho: ${err.message}",
                            isError = true
                        )
                    }
                }
        }
    }

    fun volverALista() {
        _uiState.update {
            it.copy(
                viewMode = DespachosViewMode.LISTA_DESPACHOS,
                selectedDespacho = null,
                searchQuery = "",
                statusMessage = null
            )
        }
        cargarDespachos()
    }

    fun toggleAsignacionTrafo(trafo: DespachoTrafoItem, asignar: Boolean, servicioSalida: String, causaDeFalla: String) {
        val despacho = _uiState.value.selectedDespacho ?: return
        val targetDespachoId = if (asignar) despacho.idDespacho else null

        viewModelScope.launch {
            logisticaRepository.actualizarAsignacionTrafoEnDespacho(
                idTransformador = trafo.idTransformador,
                idDespacho = targetDespachoId,
                servicioSalida = servicioSalida,
                causaDeFalla = causaDeFalla
            ).onSuccess {
                abrirDetalleDespacho(despacho)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        statusMessage = "Error al actualizar transformador: ${err.message}",
                        isError = true
                    )
                }
            }
        }
    }

    fun emitirRemisionDeDespachoActual(
        numeroRemision: String,
        ciudad: String,
        destino: String,
        conductor: String,
        cedula: String,
        placa: String,
        contrato: String,
        tipoRemision: String,
        empresaRemision: String
    ) {
        val despacho = _uiState.value.selectedDespacho ?: return
        val asignados = _uiState.value.trafosDespacho.filter {
            it.idDespachoAsignado == despacho.idDespacho && it.idRemisionAsignada == null
        }

        if (asignados.isEmpty()) {
            _uiState.update {
                it.copy(
                    statusMessage = "Asigne al menos un transformador sin remisión a este despacho antes de emitir la remisión.",
                    isError = true
                )
            }
            return
        }

        viewModelScope.launch {
            logisticaRepository.emitirRemisionDesdeDespacho(
                idDespacho = despacho.idDespacho,
                idCliente = despacho.idCliente,
                idsTransformadores = asignados.map { it.idTransformador },
                numeroRemision = numeroRemision,
                ciudad = ciudad,
                destino = destino,
                conductor = conductor,
                cedula = cedula,
                placa = placa,
                contrato = contrato,
                tipoRemision = tipoRemision,
                empresaRemision = empresaRemision
            ).onSuccess { idRem ->
                logisticaRepository.marcarDespachoTerminado(despacho.idDespacho)
                _uiState.update {
                    it.copy(
                        statusMessage = "Remisión '$numeroRemision' (#$idRem) generada exitosamente para ${asignados.size} transformadores.",
                        isError = false
                    )
                }
                abrirDetalleDespacho(despacho.copy(estadoTerminado = true))
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        statusMessage = "Error al emitir remisión: ${err.message}",
                        isError = true
                    )
                }
            }
        }
    }

    fun crearNuevoDespacho(idCliente: Int, noDespacho: String, descripcion: String) {
        if (noDespacho.isBlank()) return
        viewModelScope.launch {
            logisticaRepository.crearDespacho(idCliente, noDespacho, descripcion)
                .onSuccess { id ->
                    _uiState.update {
                        it.copy(
                            statusMessage = "Despacho '$noDespacho' (#$id) creado correctamente.",
                            isError = false
                        )
                    }
                    cargarDespachos()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            statusMessage = "Error al crear despacho: ${err.message}",
                            isError = true
                        )
                    }
                }
        }
    }

    fun terminarDespacho(despacho: DespachoItem) {
        if (despacho.estadoTerminado) {
            _uiState.update {
                it.copy(statusMessage = "El despacho ${despacho.noDespacho} ya está terminado.", isError = false)
            }
            return
        }
        viewModelScope.launch {
            logisticaRepository.marcarDespachoTerminado(despacho.idDespacho)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            statusMessage = "Despacho '${despacho.noDespacho}' marcado como TERMINADO.",
                            isError = false
                        )
                    }
                    cargarDespachos()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            statusMessage = "Error al finalizar despacho: ${err.message}",
                            isError = true
                        )
                    }
                }
        }
    }

    fun eliminarDespacho(despacho: DespachoItem) {
        viewModelScope.launch {
            logisticaRepository.eliminarDespachoYDevolverTrafos(despacho.idDespacho)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            statusMessage = "Despacho '${despacho.noDespacho}' eliminado y sus transformadores fueron devueltos a 'EN PLANTA'.",
                            isError = false
                        )
                    }
                    cargarDespachos()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            statusMessage = "Error al eliminar despacho: ${err.message}",
                            isError = true
                        )
                    }
                }
        }
    }
}
