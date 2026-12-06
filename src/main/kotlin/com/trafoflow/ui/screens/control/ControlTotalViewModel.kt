package com.trafoflow.ui.screens.control

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trafoflow.core.utils.ExcelExporter
import com.trafoflow.data.repository.LogisticaRepository
import com.trafoflow.domain.model.ControlTotalItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ControlTotalUiState(
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val estadoFiltro: String = "TODOS", // "TODOS", "EN PLANTA", "ENTREGADO"
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val items: List<ControlTotalItem> = emptyList()
)

class ControlTotalViewModel(
    private val logisticaRepository: LogisticaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ControlTotalUiState())
    val uiState: StateFlow<ControlTotalUiState> = _uiState.asStateFlow()

    init {
        cargarTrazabilidad()
    }

    fun cargarTrazabilidad() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null, isError = false) }
            logisticaRepository.getControlTotalTrafos()
                .onSuccess { list ->
                    _uiState.update { it.copy(isLoading = false, items = list) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = "No se pudo cargar Control Total: ${err.message}",
                            isError = true
                        )
                    }
                }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setEstadoFiltro(estado: String) {
        _uiState.update { it.copy(estadoFiltro = estado) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null, isError = false) }
    }

    fun exportarSabanaAExcel(filteredItems: List<ControlTotalItem>) {
        if (filteredItems.isEmpty()) return
        viewModelScope.launch {
            ExcelExporter.exportControlTotalToExcel(filteredItems)
                .onSuccess { file ->
                    _uiState.update {
                        it.copy(
                            statusMessage = "Sabana de Control Total exportada a Excel: ${file.absolutePath}",
                            isError = false
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            statusMessage = "Error al exportar a Excel: ${err.message}",
                            isError = true
                        )
                    }
                }
        }
    }
}
