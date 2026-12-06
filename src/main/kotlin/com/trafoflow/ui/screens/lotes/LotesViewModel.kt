package com.trafoflow.ui.screens.lotes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trafoflow.core.reports.TrafoFlowPdfReportEngine
import com.trafoflow.core.utils.ExcelExporter
import com.trafoflow.data.repository.CatalogRepository
import com.trafoflow.data.repository.LotesRepository
import com.trafoflow.domain.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class LotesViewMode {
    LISTA_LOTES,
    EDITOR_LOTE
}

data class LoteFormState(
    val idEntrada: Int? = null,
    val selectedCliente: Cliente? = null,
    val selectedCiudad: Ciudad? = null,
    val selectedConductor: Conductor? = null,
    val loteNumero: String = "",
    val contrato: String = "",
    val op: String = "",
    val centroDeCostos: String = "",
    val idEntradaAlmacen: String = "",
    val placaVehiculo: String = "",
    val representante: String = "",
    val fechaRecepcion: String = LocalDate.now().toString(),
    val observacion: String = "",
    val esNuevo: Boolean = false,
    val estadoVerificado: Boolean = false
)

data class LotesUiState(
    val viewMode: LotesViewMode = LotesViewMode.LISTA_LOTES,
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val ordenarPorCapacidad: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val lotes: List<LoteResumen> = emptyList(),
    val clientes: List<Cliente> = emptyList(),
    val ciudadesCliente: List<Ciudad> = emptyList(),
    val conductores: List<Conductor> = emptyList(),
    val marcasCatalogo: List<String> = emptyList(),
    val tensionesCatalogo: List<String> = emptyList(),
    val form: LoteFormState = LoteFormState(),
    val transformadores: List<TransformadorRow> = emptyList(),
    val diferenciasLote: List<DiferenciaLoteItem> = emptyList(),
    val undoStack: List<List<TransformadorRow>> = emptyList()
)

class LotesViewModel(
    private val lotesRepository: LotesRepository,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LotesUiState())
    val uiState: StateFlow<LotesUiState> = _uiState.asStateFlow()

    init {
        cargarDatosIniciales()
    }

    fun cargarDatosIniciales() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null, isError = false) }

            val lotesRes = lotesRepository.getLotesResumen()
            val clientesRes = catalogRepository.getClientes()
            val conductoresRes = catalogRepository.getConductores()
            val marcasRes = catalogRepository.getMarcas()
            val tensionesRes = lotesRepository.getTensionesCatalogo()

            val err = lotesRes.exceptionOrNull()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    lotes = lotesRes.getOrDefault(emptyList()),
                    clientes = clientesRes.getOrDefault(emptyList()),
                    conductores = conductoresRes.getOrDefault(emptyList()),
                    marcasCatalogo = marcasRes.getOrDefault(emptyList()).map { m -> m.nombreMarca },
                    tensionesCatalogo = tensionesRes.getOrDefault(listOf("13200/240/120", "13200/220/127", "34500/440/254")),
                    statusMessage = err?.let { e -> "No se pudo cargar la lista de lotes: ${e.message}" },
                    isError = err != null
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null, isError = false) }
    }

    fun nuevoLote() {
        val defaultCliente = _uiState.value.clientes.firstOrNull()
        val defaultConductor = _uiState.value.conductores.firstOrNull()

        _uiState.update {
            it.copy(
                viewMode = LotesViewMode.EDITOR_LOTE,
                searchQuery = "",
                form = LoteFormState(
                    selectedCliente = defaultCliente,
                    selectedConductor = defaultConductor
                ),
                transformadores = listOf(TransformadorRow(item = 1)),
                undoStack = emptyList(),
                statusMessage = null,
                isError = false
            )
        }

        if (defaultCliente != null) {
            cargarCiudadesParaCliente(defaultCliente.idCliente, preselectId = null)
        }
    }

    fun abrirLote(resumen: LoteResumen) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null, isError = false) }

            val cliente = _uiState.value.clientes.find { it.idCliente == resumen.idCliente }
                ?: Cliente(resumen.idCliente, resumen.nombreCliente, "")
            val conductor = _uiState.value.conductores.find { it.idConductor == resumen.idConductor }
                ?: Conductor(resumen.idConductor, "", resumen.nombreConductor)

            val ciudades = catalogRepository.getCiudadesByCliente(resumen.idCliente).getOrDefault(emptyList())
            val ciudad = ciudades.find { it.idCiudad == resumen.idCiudad }
                ?: Ciudad(resumen.idCiudad, resumen.nombreCiudad, "", "")

            val trafosRes = lotesRepository.getTransformadoresByLote(
                idEntrada = resumen.idEntrada,
                ordenarPorCapacidad = _uiState.value.ordenarPorCapacidad
            )
            val diferenciasRes = lotesRepository.getDiferenciasByLote(resumen.idEntrada)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    viewMode = LotesViewMode.EDITOR_LOTE,
                    searchQuery = "",
                    ciudadesCliente = ciudades,
                    form = LoteFormState(
                        idEntrada = resumen.idEntrada,
                        selectedCliente = cliente,
                        selectedCiudad = ciudad,
                        selectedConductor = conductor,
                        loteNumero = resumen.lote,
                        contrato = resumen.contrato,
                        op = resumen.op,
                        centroDeCostos = resumen.centroDeCostos,
                        idEntradaAlmacen = resumen.idEntradaAlmacen,
                        placaVehiculo = resumen.placaVehiculo,
                        representante = resumen.representante,
                        fechaRecepcion = (resumen.fechaRecepcion ?: LocalDate.now()).toString(),
                        observacion = resumen.observacion,
                        esNuevo = resumen.esNuevo,
                        estadoVerificado = resumen.estadoVerificado
                    ),
                    transformadores = trafosRes.getOrDefault(emptyList()).ifEmpty {
                        listOf(TransformadorRow(item = 1))
                    },
                    diferenciasLote = diferenciasRes.getOrDefault(emptyList()),
                    undoStack = emptyList()
                )
            }
        }
    }

    fun volverALista() {
        _uiState.update { it.copy(viewMode = LotesViewMode.LISTA_LOTES, searchQuery = "", statusMessage = null) }
        cargarDatosIniciales()
    }

    fun updateForm(transform: (LoteFormState) -> LoteFormState) {
        _uiState.update { it.copy(form = transform(it.form)) }
    }

    fun onSelectCliente(cliente: Cliente) {
        _uiState.update {
            it.copy(form = it.form.copy(selectedCliente = cliente, selectedCiudad = null))
        }
        cargarCiudadesParaCliente(cliente.idCliente, preselectId = null)
    }

    private fun cargarCiudadesParaCliente(idCliente: Int, preselectId: Int?) {
        viewModelScope.launch {
            val ciudades = catalogRepository.getCiudadesByCliente(idCliente).getOrDefault(emptyList())
            val selected = ciudades.find { it.idCiudad == preselectId } ?: ciudades.firstOrNull()
            _uiState.update {
                it.copy(
                    ciudadesCliente = ciudades,
                    form = it.form.copy(selectedCiudad = selected)
                )
            }
        }
    }

    fun toggleOrdenarPorCapacidad() {
        val nuevoOrden = !_uiState.value.ordenarPorCapacidad
        _uiState.update { it.copy(ordenarPorCapacidad = nuevoOrden) }

        val idEntrada = _uiState.value.form.idEntrada
        if (idEntrada != null && idEntrada > 0) {
            viewModelScope.launch {
                lotesRepository.getTransformadoresByLote(idEntrada, nuevoOrden)
                    .onSuccess { rows ->
                        _uiState.update { it.copy(transformadores = rows) }
                    }
            }
        } else {
            val sorted = if (nuevoOrden) {
                _uiState.value.transformadores.sortedWith(
                    compareBy<TransformadorRow> { it.fase }
                        .thenBy { it.kvaEntrada }
                        .thenBy { it.numeroSerie }
                )
            } else {
                _uiState.value.transformadores.sortedBy { it.item }
            }
            _uiState.update { it.copy(transformadores = sorted) }
        }
    }

    // ===================== OPERACIONES DE TABLA TIPO EXCEL (CON UNDO) =====================

    private fun pushUndoSnapshot(current: List<TransformadorRow>): List<List<TransformadorRow>> {
        return (_uiState.value.undoStack + listOf(current)).takeLast(25)
    }

    fun deshacerCambioTabla() {
        val stack = _uiState.value.undoStack
        if (stack.isEmpty()) return
        val previous = stack.last()
        _uiState.update {
            it.copy(
                transformadores = previous,
                undoStack = stack.dropLast(1),
                statusMessage = "Cambio deshecho (Ctrl+Z)",
                isError = false
            )
        }
    }

    fun agregarFilaTransformador() {
        val current = _uiState.value.transformadores
        val nextItem = (current.maxOfOrNull { it.item } ?: 0) + 1
        val lastRow = current.lastOrNull()
        val nuevaFila = lastRow?.copy(
            idTransformador = null,
            item = nextItem,
            numeroSerie = "",
            numeroEmpresa = "",
            numeroRemision = ""
        ) ?: TransformadorRow(item = nextItem)

        _uiState.update {
            it.copy(
                undoStack = pushUndoSnapshot(current),
                transformadores = current + nuevaFila
            )
        }
    }

    /**
     * Equivalente moderno del botón "Insertar en Serie" de EntradaDeTrafos.java:
     * Clona la primera fila `cantidad` veces incrementando automáticamente el N° de Serie e Item.
     */
    fun generarEnSerie(cantidadAdicional: Int) {
        if (cantidadAdicional <= 0) return
        val current = _uiState.value.transformadores
        val plantilla = current.lastOrNull() ?: TransformadorRow(item = 1)
        val baseSerie = plantilla.numeroSerie.trim().toLongOrNull()
        val startItem = (current.maxOfOrNull { it.item } ?: 0) + 1

        val generados = (0 until cantidadAdicional).map { offset ->
            val nextSerie = if (baseSerie != null) (baseSerie + offset + 1).toString() else ""
            plantilla.copy(
                idTransformador = null,
                item = startItem + offset,
                numeroRemision = "",
                numeroEmpresa = "",
                numeroSerie = nextSerie
            )
        }

        _uiState.update {
            it.copy(
                undoStack = pushUndoSnapshot(current),
                transformadores = current + generados,
                statusMessage = "Se generaron $cantidadAdicional transformadores en serie.",
                isError = false
            )
        }
    }

    fun pegarDesdeExcelPortapapeles() {
        val current = _uiState.value.transformadores
        val startItem = (current.maxOfOrNull { it.item } ?: 0) + 1
        val pegados = ExcelExporter.parseClipboardRows(startItem)

        if (pegados.isEmpty()) {
            _uiState.update {
                it.copy(
                    statusMessage = "El portapapeles no contiene filas válidas copiadas desde Excel.",
                    isError = true
                )
            }
            return
        }

        // Si solo había 1 fila vacía inicial, la reemplazamos por lo pegado
        val baseList = if (current.size == 1 && current.first().idTransformador == null && current.first().numeroSerie.isBlank()) {
            emptyList()
        } else {
            current
        }

        _uiState.update {
            it.copy(
                undoStack = pushUndoSnapshot(current),
                transformadores = baseList + pegados,
                statusMessage = "Se pegaron ${pegados.size} transformadores desde el portapapeles (Excel).",
                isError = false
            )
        }
    }

    fun actualizarFilaTransformador(index: Int, updated: TransformadorRow) {
        val current = _uiState.value.transformadores
        if (index !in current.indices) return
        val mutable = current.toMutableList()
        mutable[index] = updated
        _uiState.update { it.copy(transformadores = mutable) }
    }

    fun eliminarFilaTransformador(index: Int) {
        val current = _uiState.value.transformadores
        if (index !in current.indices) return
        val target = current[index]
        val idEntrada = _uiState.value.form.idEntrada

        viewModelScope.launch {
            if (target.idTransformador != null && idEntrada != null) {
                lotesRepository.eliminarTransformador(target.idTransformador, idEntrada)
            }
            val restantes = current.toMutableList().apply { removeAt(index) }
            _uiState.update {
                it.copy(
                    undoStack = pushUndoSnapshot(current),
                    transformadores = restantes
                )
            }
        }
    }

    fun guardarLoteActual() {
        val state = _uiState.value
        val form = state.form
        val cliente = form.selectedCliente
        val ciudad = form.selectedCiudad
        val conductor = form.selectedConductor

        if (cliente == null || ciudad == null || conductor == null) {
            _uiState.update {
                it.copy(
                    statusMessage = "Seleccione Cliente, Ciudad/Destino y Conductor antes de guardar el lote.",
                    isError = true
                )
            }
            return
        }
        if (form.loteNumero.isBlank()) {
            _uiState.update {
                it.copy(
                    statusMessage = "El número o nombre del Lote no puede estar vacío.",
                    isError = true
                )
            }
            return
        }

        val fechaRecepcion = runCatching { LocalDate.parse(form.fechaRecepcion.trim()) }
            .getOrDefault(LocalDate.now())

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null, isError = false) }

            lotesRepository.guardarLoteYTransformadores(
                idEntradaActual = form.idEntrada,
                idCliente = cliente.idCliente,
                idCiudad = ciudad.idCiudad,
                idConductor = conductor.idConductor,
                lote = form.loteNumero,
                contrato = form.contrato,
                op = form.op,
                centroDeCostos = form.centroDeCostos,
                idEntradaAlmacen = form.idEntradaAlmacen,
                placaVehiculo = form.placaVehiculo,
                representante = form.representante,
                observacion = form.observacion,
                fechaRecepcion = fechaRecepcion,
                esNuevo = form.esNuevo,
                estadoVerificado = form.estadoVerificado,
                transformadores = state.transformadores
            ).onSuccess { idGuardado ->
                val trafosRecargados = lotesRepository
                    .getTransformadoresByLote(idGuardado, state.ordenarPorCapacidad)
                    .getOrDefault(state.transformadores)

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        form = it.form.copy(idEntrada = idGuardado),
                        transformadores = trafosRecargados,
                        statusMessage = "Lote '${form.loteNumero}' (#$idGuardado) y ${trafosRecargados.size} transformadores guardados exitosamente.",
                        isError = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = "Error al guardar el lote en PostgreSQL: ${err.message}",
                        isError = true
                    )
                }
            }
        }
    }

    fun exportarAExcel() {
        val state = _uiState.value
        val clienteNombre = state.form.selectedCliente?.nombreCliente ?: "SIN CLIENTE"
        val loteNombre = state.form.loteNumero.ifBlank { "SIN_LOTE" }

        viewModelScope.launch {
            ExcelExporter.exportTransformadoresToExcel(
                nombreLote = loteNombre,
                nombreCliente = clienteNombre,
                rows = state.transformadores
            ).onSuccess { file ->
                _uiState.update {
                    it.copy(
                        statusMessage = "Exportado a Excel correctamente: ${file.absolutePath}",
                        isError = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        statusMessage = "Error al exportar a Excel: ${err.message}",
                        isError = true
                    )
                }
            }
        }
    }

    fun agregarDiferenciaAlLote(descripcion: String) {
        val idEntrada = _uiState.value.form.idEntrada
        if (idEntrada == null || descripcion.isBlank()) {
            _uiState.update {
                it.copy(statusMessage = "Guarde el lote primero antes de registrar diferencias de almacén.", isError = true)
            }
            return
        }
        viewModelScope.launch {
            lotesRepository.agregarDiferenciaLote(idEntrada, descripcion)
                .onSuccess {
                    val nuevas = lotesRepository.getDiferenciasByLote(idEntrada).getOrDefault(emptyList())
                    _uiState.update {
                        it.copy(
                            diferenciasLote = nuevas,
                            statusMessage = "Diferencia de almacén registrada en el lote.",
                            isError = false
                        )
                    }
                }
        }
    }

    fun eliminarDiferenciaDelLote(idDiferencia: Int) {
        val idEntrada = _uiState.value.form.idEntrada ?: return
        viewModelScope.launch {
            lotesRepository.eliminarDiferenciaLote(idDiferencia)
                .onSuccess {
                    val nuevas = lotesRepository.getDiferenciasByLote(idEntrada).getOrDefault(emptyList())
                    _uiState.update { it.copy(diferenciasLote = nuevas) }
                }
        }
    }

    fun generarPdfOrdenProduccion() {
        val state = _uiState.value
        val form = state.form
        viewModelScope.launch {
            val firmas = catalogRepository.getPersonalFirmas().getOrDefault(emptyList())
            TrafoFlowPdfReportEngine.generarPdfOrdenProduccionYLote(
                idEntrada = form.idEntrada ?: 0,
                loteNumero = form.loteNumero.ifBlank { "SIN_LOTE" },
                nombreCliente = form.selectedCliente?.nombreCliente ?: "SIN CLIENTE",
                nombreCiudad = form.selectedCiudad?.nombreCiudad ?: "N/A",
                nombreConductor = form.selectedConductor?.nombreConductor ?: "N/A",
                contrato = form.contrato,
                op = form.op,
                centroDeCostos = form.centroDeCostos,
                placaVehiculo = form.placaVehiculo,
                fechaRecepcion = form.fechaRecepcion,
                transformadores = state.transformadores,
                diferencias = state.diferenciasLote,
                firmasPersonal = firmas
            ).onSuccess { file ->
                _uiState.update {
                    it.copy(
                        statusMessage = "PDF Oficial de Orden de Producción generado y abierto: ${file.absolutePath}",
                        isError = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        statusMessage = "Error al generar PDF: ${err.message}",
                        isError = true
                    )
                }
            }
        }
    }
}
