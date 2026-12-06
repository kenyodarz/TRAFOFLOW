package com.trafoflow.data.repository

import com.trafoflow.core.database.*
import com.trafoflow.domain.model.TrafoFlowConstants
import com.trafoflow.domain.model.DiferenciaLoteItem
import com.trafoflow.domain.model.LoteResumen
import com.trafoflow.domain.model.TransformadorRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.net.Inet4Address
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Repositorio para la gestión de Lotes (tabla `entrada`) y Transformadores (`transformador`).
 */
class LotesRepository(
    private val sessionManager: SessionManager
) {

    /**
     * Obtiene el listado de lotes con sus conteos de transformadores entregados y pendientes.
     */
    suspend fun getLotesResumen(limit: Int = 300): Result<List<LoteResumen>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                val totalTrafosExpr = TransformadorTable.idTransformador.count()
                val entregadosExpr = TransformadorTable.idRemision.count()

                (EntradaTable innerJoin ClienteTable innerJoin CiudadTable innerJoin ConductorTable leftJoin TransformadorTable)
                    .select(
                        EntradaTable.idEntrada,
                        EntradaTable.idCliente,
                        ClienteTable.nombreCliente,
                        EntradaTable.idCiudad,
                        CiudadTable.nombreCiudad,
                        EntradaTable.idConductor,
                        ConductorTable.nombreConductor,
                        EntradaTable.lote,
                        EntradaTable.contrato,
                        EntradaTable.op,
                        EntradaTable.centroDeCostos,
                        EntradaTable.representante,
                        EntradaTable.idEntradaAlmacen,
                        EntradaTable.placaVehiculo,
                        EntradaTable.observacion,
                        EntradaTable.estado,
                        EntradaTable.nuevo,
                        EntradaTable.fechaRecepcion,
                        EntradaTable.fechaRegistrado,
                        totalTrafosExpr,
                        entregadosExpr
                    )
                    .groupBy(
                        EntradaTable.idEntrada,
                        ClienteTable.idCliente,
                        CiudadTable.idCiudad,
                        ConductorTable.idConductor
                    )
                    .orderBy(
                        EntradaTable.fechaRecepcion to SortOrder.DESC,
                        EntradaTable.idEntrada to SortOrder.DESC
                    )
                    .limit(limit)
                    .map { row ->
                        val total = row[totalTrafosExpr].toInt()
                        val entregados = row[entregadosExpr].toInt()
                        val pendientes = (total - entregados).coerceAtLeast(0)

                        LoteResumen(
                            idEntrada = row[EntradaTable.idEntrada],
                            idCliente = row[EntradaTable.idCliente],
                            nombreCliente = row[ClienteTable.nombreCliente],
                            idCiudad = row[EntradaTable.idCiudad],
                            nombreCiudad = row[CiudadTable.nombreCiudad],
                            idConductor = row[EntradaTable.idConductor],
                            nombreConductor = row[ConductorTable.nombreConductor],
                            lote = row[EntradaTable.lote],
                            contrato = row[EntradaTable.contrato].orEmpty(),
                            op = row[EntradaTable.op].orEmpty(),
                            centroDeCostos = row[EntradaTable.centroDeCostos].orEmpty(),
                            representante = row[EntradaTable.representante].orEmpty(),
                            idEntradaAlmacen = row[EntradaTable.idEntradaAlmacen].orEmpty(),
                            placaVehiculo = row[EntradaTable.placaVehiculo].orEmpty(),
                            observacion = row[EntradaTable.observacion].orEmpty(),
                            estadoVerificado = row[EntradaTable.estado],
                            esNuevo = row[EntradaTable.nuevo],
                            fechaRecepcion = row[EntradaTable.fechaRecepcion],
                            fechaRegistrado = row[EntradaTable.fechaRegistrado],
                            entregados = entregados,
                            pendientes = pendientes
                        )
                    }
            }
        }
    }

    /**
     * Carga todos los transformadores de un lote (`identrada`), ordenados por item o por fase/KVA/serie.
     */
    suspend fun getTransformadoresByLote(
        idEntrada: Int,
        ordenarPorCapacidad: Boolean = false
    ): Result<List<TransformadorRow>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                val query = (TransformadorTable leftJoin RemisionTable)
                    .selectAll()
                    .where { TransformadorTable.idEntrada eq idEntrada }

                val orderedQuery = if (ordenarPorCapacidad) {
                    query.orderBy(
                        TransformadorTable.fase to SortOrder.ASC,
                        TransformadorTable.kvaEntrada to SortOrder.ASC,
                        TransformadorTable.numeroSerie to SortOrder.ASC
                    )
                } else {
                    query.orderBy(TransformadorTable.item to SortOrder.ASC)
                }

                orderedQuery.map { row ->
                    val tpe = row[TransformadorTable.tpe]
                    val tse = row[TransformadorTable.tse]
                    val tte = row[TransformadorTable.tte]

                    TransformadorRow(
                        idTransformador = row[TransformadorTable.idTransformador],
                        item = row[TransformadorTable.item],
                        numeroRemision = row.getOrNull(RemisionTable.numeroRemision).orEmpty(),
                        numeroEmpresa = row[TransformadorTable.numeroEmpresa].orEmpty(),
                        numeroSerie = row[TransformadorTable.numeroSerie],
                        marca = row[TransformadorTable.marca].orEmpty(),
                        kvaEntrada = row[TransformadorTable.kvaEntrada],
                        fase = row[TransformadorTable.fase],
                        tension = "$tpe/$tse/$tte",
                        aat = row[TransformadorTable.aat].orEmpty(),
                        abt = row[TransformadorTable.abt].orEmpty(),
                        hat = row[TransformadorTable.hat].orEmpty(),
                        hbt = row[TransformadorTable.hbt].orEmpty(),
                        ci = row[TransformadorTable.ci],
                        ce = row[TransformadorTable.ce],
                        herraje = row[TransformadorTable.herraje].orEmpty(),
                        ano = row[TransformadorTable.ano],
                        peso = row[TransformadorTable.peso],
                        aceite = row[TransformadorTable.aceite],
                        observacionEntrada = row[TransformadorTable.observacionEntrada].orEmpty(),
                        servicio = row[TransformadorTable.servicioSalida]
                            ?: row[TransformadorTable.servicioEntrada]
                            ?: TrafoFlowConstants.SERVICIOS.first(),
                        tipoTrafo = row[TransformadorTable.tipoTrafoEntrada]
                            ?: TrafoFlowConstants.TIPOS_TRAFO.first(),
                        estado = row[TransformadorTable.estado]
                    )
                }
            }
        }
    }

    /**
     * Carga el catálogo de tensiones frecuentes ("Primario/Secundario/Terciario") para autocompletado.
     */
    suspend fun getTensionesCatalogo(): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                TensionesTable
                    .selectAll()
                    .orderBy(TensionesTable.id to SortOrder.ASC)
                    .map { row ->
                        "${row[TensionesTable.primario]}/${row[TensionesTable.secundario]}/${row[TensionesTable.terciario]}"
                    }
            }
        }
    }

    /**
     * Guarda o actualiza un Lote completo junto con todas sus filas de transformadores en una sola transacción atómica.
     */
    suspend fun guardarLoteYTransformadores(
        idEntradaActual: Int?,
        idCliente: Int,
        idCiudad: Int,
        idConductor: Int,
        lote: String,
        contrato: String,
        op: String,
        centroDeCostos: String,
        idEntradaAlmacen: String,
        placaVehiculo: String,
        representante: String,
        observacion: String,
        fechaRecepcion: LocalDate,
        esNuevo: Boolean,
        estadoVerificado: Boolean,
        transformadores: List<TransformadorRow>
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val hostName = runCatching { Inet4Address.getLocalHost().hostName }.getOrDefault("TRAFOFLOW-DESKTOP")
            val now = LocalDateTime.now()

            transaction {
                val idEntradaFinal = if (idEntradaActual == null || idEntradaActual <= 0) {
                    EntradaTable.insert {
                        it[EntradaTable.idCliente] = idCliente
                        it[EntradaTable.idCiudad] = idCiudad
                        it[EntradaTable.idConductor] = idConductor
                        it[EntradaTable.idUsuario] = sessionManager.currentUserId
                        it[EntradaTable.idEntradaAlmacen] = idEntradaAlmacen.trim()
                        it[EntradaTable.nombrePc] = hostName
                        it[EntradaTable.lote] = lote.trim().uppercase()
                        it[EntradaTable.contrato] = contrato.trim().uppercase()
                        it[EntradaTable.op] = op.trim()
                        it[EntradaTable.centroDeCostos] = centroDeCostos.trim().uppercase()
                        it[EntradaTable.fechaRecepcion] = fechaRecepcion
                        it[EntradaTable.fechaRegistrado] = now
                        it[EntradaTable.estado] = estadoVerificado
                        it[EntradaTable.observacion] = observacion.trim()
                        it[EntradaTable.placaVehiculo] = placaVehiculo.trim().uppercase()
                        it[EntradaTable.nuevo] = esNuevo
                        it[EntradaTable.representante] = representante.trim().uppercase()
                    }[EntradaTable.idEntrada]
                } else {
                    EntradaTable.update({ EntradaTable.idEntrada eq idEntradaActual }) {
                        it[EntradaTable.idCliente] = idCliente
                        it[EntradaTable.idCiudad] = idCiudad
                        it[EntradaTable.idConductor] = idConductor
                        it[EntradaTable.idUsuario] = sessionManager.currentUserId
                        it[EntradaTable.idEntradaAlmacen] = idEntradaAlmacen.trim()
                        it[EntradaTable.lote] = lote.trim().uppercase()
                        it[EntradaTable.contrato] = contrato.trim().uppercase()
                        it[EntradaTable.op] = op.trim()
                        it[EntradaTable.centroDeCostos] = centroDeCostos.trim().uppercase()
                        it[EntradaTable.fechaRecepcion] = fechaRecepcion
                        it[EntradaTable.fechaActualizado] = now
                        it[EntradaTable.estado] = estadoVerificado
                        it[EntradaTable.observacion] = observacion.trim()
                        it[EntradaTable.placaVehiculo] = placaVehiculo.trim().uppercase()
                        it[EntradaTable.nuevo] = esNuevo
                        it[EntradaTable.representante] = representante.trim().uppercase()
                    }
                    idEntradaActual
                }

                // Actualizar los transformadores existentes e insertar los nuevos
                transformadores.forEachIndexed { idx, row ->
                    val (tp, ts, tt) = row.parseTensionTriplet()
                    val serieNormalizada = row.numeroSerie.trim().ifEmpty { "SIN PLACA ${idx + 1}" }

                    if (row.idTransformador != null && row.idTransformador > 0) {
                        TransformadorTable.update({
                            (TransformadorTable.idTransformador eq row.idTransformador) and
                                (TransformadorTable.idEntrada eq idEntradaFinal)
                        }) {
                            it[item] = row.item
                            it[numeroEmpresa] = row.numeroEmpresa.trim()
                            it[numeroSerie] = serieNormalizada
                            it[marca] = row.marca.trim().uppercase()
                            it[kvaEntrada] = row.kvaEntrada
                            it[kvaSalida] = row.kvaEntrada
                            it[fase] = row.fase
                            it[tpe] = tp
                            it[tse] = ts
                            it[tte] = tt
                            it[tps] = tp
                            it[tss] = ts
                            it[tts] = tt
                            it[aat] = row.aat.trim()
                            it[abt] = row.abt.trim()
                            it[hat] = row.hat.trim()
                            it[hbt] = row.hbt.trim()
                            it[ci] = row.ci
                            it[ce] = row.ce
                            it[herraje] = row.herraje.trim().uppercase()
                            it[ano] = row.ano
                            it[peso] = row.peso
                            it[aceite] = row.aceite
                            it[observacionEntrada] = row.observacionEntrada.trim()
                            it[servicioEntrada] = row.servicio
                            it[servicioSalida] = row.servicio
                            it[tipoTrafoEntrada] = row.tipoTrafo
                            it[tipoTrafoSalida] = row.tipoTrafo
                        }
                    } else {
                        TransformadorTable.insert {
                            it[item] = row.item
                            it[numeroEmpresa] = row.numeroEmpresa.trim()
                            it[numeroSerie] = serieNormalizada
                            it[marca] = row.marca.trim().uppercase()
                            it[kvaEntrada] = row.kvaEntrada
                            it[kvaSalida] = row.kvaEntrada
                            it[fase] = row.fase
                            it[tpe] = tp
                            it[tse] = ts
                            it[tte] = tt
                            it[tps] = tp
                            it[tss] = ts
                            it[tts] = tt
                            it[aat] = row.aat.trim()
                            it[abt] = row.abt.trim()
                            it[hat] = row.hat.trim()
                            it[hbt] = row.hbt.trim()
                            it[ci] = row.ci
                            it[ce] = row.ce
                            it[herraje] = row.herraje.trim().uppercase()
                            it[ano] = row.ano
                            it[peso] = row.peso
                            it[aceite] = row.aceite
                            it[observacionEntrada] = row.observacionEntrada.trim()
                            it[servicioEntrada] = row.servicio
                            it[servicioSalida] = row.servicio
                            it[tipoTrafoEntrada] = row.tipoTrafo
                            it[tipoTrafoSalida] = row.tipoTrafo
                            it[estado] = "EN PLANTA"
                            it[idEntrada] = idEntradaFinal
                        }
                    }
                }

                idEntradaFinal
            }
        }
    }

    /**
     * Elimina un transformador específico de un lote.
     */
    suspend fun eliminarTransformador(idTransformador: Int, idEntrada: Int): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                transaction {
                    TransformadorTable.deleteWhere {
                        (TransformadorTable.idTransformador eq idTransformador) and
                            (TransformadorTable.idEntrada eq idEntrada)
                    }
                }
            }
        }

    // ===================== DIFERENCIAS DE ENTRADA (ALMACÉN) =====================

    suspend fun getDiferenciasByLote(idEntrada: Int): Result<List<DiferenciaLoteItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                transaction {
                    DiferenciasEntradaTable
                        .selectAll()
                        .where { DiferenciasEntradaTable.idEntrada eq idEntrada }
                        .orderBy(DiferenciasEntradaTable.idDiferencia to SortOrder.ASC)
                        .map { row ->
                            DiferenciaLoteItem(
                                idDiferencia = row[DiferenciasEntradaTable.idDiferencia],
                                idEntrada = row[DiferenciasEntradaTable.idEntrada],
                                descripcion = row[DiferenciasEntradaTable.descripcion]
                            )
                        }
                }
            }
        }

    suspend fun agregarDiferenciaLote(idEntrada: Int, descripcion: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                transaction {
                    DiferenciasEntradaTable.insert {
                        it[DiferenciasEntradaTable.idEntrada] = idEntrada
                        it[DiferenciasEntradaTable.descripcion] = descripcion.trim().uppercase()
                    }[DiferenciasEntradaTable.idDiferencia]
                }
            }
        }

    suspend fun eliminarDiferenciaLote(idDiferencia: Int): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                transaction {
                    DiferenciasEntradaTable.deleteWhere { DiferenciasEntradaTable.idDiferencia eq idDiferencia }
                }
            }
        }
}
