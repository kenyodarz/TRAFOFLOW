package com.trafoflow.ui.screens.catalogos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trafoflow.core.database.DatabaseManager
import com.trafoflow.core.utils.PostgresBackupManager
import com.trafoflow.data.repository.CatalogRepository
import com.trafoflow.domain.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CatalogTab(val title: String) {
    CLIENTES("Clientes y Ciudades"),
    CONDUCTORES("Conductores"),
    MARCAS("Marcas"),
    HERRAMIENTAS("Herramientas Consorcio"),
    TENSIONES_ACEITES("Tensiones y Aceites"),
    PERSONAL_BACKUP("Firmas y Backup BD")
}

data class CatalogosUiState(
    val selectedTab: CatalogTab = CatalogTab.CLIENTES,
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val clientes: List<Cliente> = emptyList(),
    val selectedCliente: Cliente? = null,
    val ciudadesDelCliente: List<Ciudad> = emptyList(),
    val conductores: List<Conductor> = emptyList(),
    val marcas: List<Marca> = emptyList(),
    val herramientas: List<HerramientaConsorcio> = emptyList(),
    val tensiones: List<TensionCatalogo> = emptyList(),
    val liquidosAislantes: List<LiquidoAislante> = emptyList(),
    val referenciasAceite: List<ReferenciaAceite> = emptyList(),
    val personalFirmas: List<PersonalFirma> = emptyList(),
    val pgDumpPath: String = PostgresBackupManager.findPgDumpExecutable()?.absolutePath ?: "No detectado"
)

class CatalogosViewModel(
    private val repository: CatalogRepository,
    private val databaseManager: DatabaseManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(CatalogosUiState())
    val uiState: StateFlow<CatalogosUiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    fun selectTab(tab: CatalogTab) {
        _uiState.update { it.copy(selectedTab = tab, searchQuery = "", statusMessage = null) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null, isError = false) }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null, isError = false) }

            val clientesRes = repository.getClientes()
            val conductoresRes = repository.getConductores()
            val marcasRes = repository.getMarcas()
            val herramientasRes = repository.getHerramientas()
            val tensionesRes = repository.getTensiones()
            val liquidosRes = repository.getLiquidosAislantes()
            val referenciasRes = repository.getReferenciasAceite()
            val personalRes = repository.getPersonalFirmas()

            val firstError = listOf(clientesRes, conductoresRes, marcasRes, herramientasRes)
                .firstOrNull { it.isFailure }
                ?.exceptionOrNull()

            val loadedClientes = clientesRes.getOrDefault(emptyList())
            val currentSelected = _uiState.value.selectedCliente
                ?: loadedClientes.firstOrNull()

            val ciudades = if (currentSelected != null) {
                repository.getCiudadesByCliente(currentSelected.idCliente).getOrDefault(emptyList())
            } else {
                emptyList()
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    clientes = loadedClientes,
                    selectedCliente = currentSelected,
                    ciudadesDelCliente = ciudades,
                    conductores = conductoresRes.getOrDefault(emptyList()),
                    marcas = marcasRes.getOrDefault(emptyList()),
                    herramientas = herramientasRes.getOrDefault(emptyList()),
                    tensiones = tensionesRes.getOrDefault(emptyList()),
                    liquidosAislantes = liquidosRes.getOrDefault(emptyList()),
                    referenciasAceite = referenciasRes.getOrDefault(emptyList()),
                    personalFirmas = personalRes.getOrDefault(emptyList()),
                    statusMessage = firstError?.let { err ->
                        "No se pudieron cargar los catálogos de PostgreSQL: ${err.message}"
                    },
                    isError = firstError != null
                )
            }
        }
    }

    fun selectCliente(cliente: Cliente) {
        viewModelScope.launch {
            _uiState.update { it.copy(selectedCliente = cliente) }
            repository.getCiudadesByCliente(cliente.idCliente)
                .onSuccess { ciudades ->
                    _uiState.update { it.copy(ciudadesDelCliente = ciudades) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            statusMessage = "Error al cargar ciudades: ${err.message}",
                            isError = true
                        )
                    }
                }
        }
    }

    fun addCliente(nombre: String, nit: String) {
        if (nombre.isBlank()) return
        viewModelScope.launch {
            repository.addCliente(nombre, nit)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Cliente '$nombre' registrado con éxito", isError = false) }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusMessage = "Error al registrar cliente: ${err.message}", isError = true) }
                }
        }
    }

    fun addCiudadToSelectedCliente(nombre: String, direccion: String, telefono: String) {
        val cliente = _uiState.value.selectedCliente ?: return
        if (nombre.isBlank()) return
        viewModelScope.launch {
            repository.addCiudadForCliente(cliente.idCliente, nombre, direccion, telefono)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Ciudad '$nombre' asociada a ${cliente.nombreCliente}", isError = false) }
                    selectCliente(cliente)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusMessage = "Error al registrar ciudad: ${err.message}", isError = true) }
                }
        }
    }

    fun addConductor(cedula: String, nombre: String) {
        if (cedula.isBlank() || nombre.isBlank()) return
        viewModelScope.launch {
            repository.addConductor(cedula, nombre)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Conductor '$nombre' registrado", isError = false) }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusMessage = "Error al registrar conductor: ${err.message}", isError = true) }
                }
        }
    }

    fun deleteConductor(idConductor: Int) {
        viewModelScope.launch {
            repository.deleteConductor(idConductor)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Conductor eliminado", isError = false) }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusMessage = "No se pudo eliminar: ${err.message}", isError = true) }
                }
        }
    }

    fun addMarca(nombre: String) {
        if (nombre.isBlank()) return
        viewModelScope.launch {
            repository.addMarca(nombre)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Marca '$nombre' registrada", isError = false) }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusMessage = "Error al registrar marca: ${err.message}", isError = true) }
                }
        }
    }

    fun deleteMarca(idMarca: Int) {
        viewModelScope.launch {
            repository.deleteMarca(idMarca)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Marca eliminada", isError = false) }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusMessage = "No se pudo eliminar marca: ${err.message}", isError = true) }
                }
        }
    }

    fun addHerramienta(nombre: String, tipo: String, codigo: String) {
        if (nombre.isBlank()) return
        viewModelScope.launch {
            repository.addHerramienta(nombre, tipo, codigo)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Herramienta '$nombre' registrada", isError = false) }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusMessage = "Error al registrar herramienta: ${err.message}", isError = true) }
                }
        }
    }

    fun deleteHerramienta(idHerramienta: Int) {
        viewModelScope.launch {
            repository.deleteHerramienta(idHerramienta)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Herramienta eliminada", isError = false) }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusMessage = "No se pudo eliminar herramienta: ${err.message}", isError = true) }
                }
        }
    }

    fun addTension(primario: String, secundario: String, terciario: String) {
        if (primario.isBlank() || secundario.isBlank()) return
        viewModelScope.launch {
            repository.addTension(primario, secundario, terciario)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Tensión $primario/$secundario/$terciario registrada", isError = false) }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusMessage = "Error al registrar tensión: ${err.message}", isError = true) }
                }
        }
    }

    fun deleteTension(id: Int) {
        viewModelScope.launch {
            repository.deleteTension(id)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Tensión eliminada", isError = false) }
                    refreshAll()
                }
        }
    }

    fun addLiquidoAislante(nombre: String) {
        if (nombre.isBlank()) return
        viewModelScope.launch {
            repository.addLiquidoAislante(nombre)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Líquido aislante '$nombre' registrado", isError = false) }
                    refreshAll()
                }
        }
    }

    fun deleteLiquidoAislante(id: Int) {
        viewModelScope.launch {
            repository.deleteLiquidoAislante(id).onSuccess { refreshAll() }
        }
    }

    fun addReferenciaAceite(nombre: String) {
        if (nombre.isBlank()) return
        viewModelScope.launch {
            repository.addReferenciaAceite(nombre)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Referencia de aceite '$nombre' registrada", isError = false) }
                    refreshAll()
                }
        }
    }

    fun deleteReferenciaAceite(id: Int) {
        viewModelScope.launch {
            repository.deleteReferenciaAceite(id).onSuccess { refreshAll() }
        }
    }

    fun guardarPersonalFirma(cargo: String, nombre: String) {
        if (cargo.isBlank() || nombre.isBlank()) return
        viewModelScope.launch {
            repository.addOrUpdatePersonalFirma(cargo, nombre)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Responsable de '$cargo' actualizado a '$nombre'", isError = false) }
                    refreshAll()
                }
        }
    }

    fun deletePersonalFirma(idPersonal: Int) {
        viewModelScope.launch {
            repository.deletePersonalFirma(idPersonal).onSuccess { refreshAll() }
        }
    }

    fun generarCopiaDeSeguridad() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = "Generando backup con pg_dump...", isError = false) }
            PostgresBackupManager.generarBackup(databaseManager.currentCredentials())
                .onSuccess { file ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = "Copia de seguridad PostgreSQL creada exitosamente: ${file.absolutePath}",
                            isError = false
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = "Error al generar backup: ${err.message}",
                            isError = true
                        )
                    }
                }
        }
    }
}
