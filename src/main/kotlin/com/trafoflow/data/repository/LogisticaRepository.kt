package com.trafoflow.data.repository

import com.trafoflow.core.database.*
import com.trafoflow.domain.model.CausasFalla
import com.trafoflow.domain.model.ControlTotalItem
import com.trafoflow.domain.model.DespachoItem
import com.trafoflow.domain.model.DespachoTrafoItem
import com.trafoflow.domain.model.RemisionItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Repositorio para los módulos de Despachos, Remisiones y Control Total de Planta.
 */
class LogisticaRepository(
    private val sessionManager: SessionManager
) {

    // ===================== DESPACHOS =====================

    suspend fun getDespachos(limit: Int = 300): Result<List<DespachoItem>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                (DespachoTable innerJoin ClienteTable leftJoin UsuarioTable)
                    .selectAll()
                    .orderBy(DespachoTable.fechaDespacho to SortOrder.DESC, DespachoTable.idDespacho to SortOrder.DESC)
                    .limit(limit)
                    .map { row ->
                        DespachoItem(
                            idDespacho = row[DespachoTable.idDespacho],
                            noDespacho = row[DespachoTable.noDespacho].orEmpty(),
                            fechaDespacho = row[DespachoTable.fechaDespacho],
                            idCliente = row[DespachoTable.idCliente],
                            nombreCliente = row[ClienteTable.nombreCliente],
                            estadoTerminado = row[DespachoTable.estadoDespacho],
                            descripcion = row[DespachoTable.descripcionDespacho].orEmpty(),
                            nombreUsuario = row.getOrNull(UsuarioTable.nombreUsuario).orEmpty()
                        )
                    }
            }
        }
    }

    suspend fun crearDespacho(
        idCliente: Int,
        noDespacho: String,
        descripcion: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                DespachoTable.insert {
                    it[DespachoTable.idCliente] = idCliente
                    it[DespachoTable.noDespacho] = noDespacho.trim().uppercase()
                    it[DespachoTable.descripcionDespacho] = descripcion.trim()
                    it[DespachoTable.fechaDespacho] = LocalDateTime.now()
                    it[DespachoTable.estadoDespacho] = false
                    it[DespachoTable.idUsuario] = sessionManager.currentUserId
                }[DespachoTable.idDespacho]
            }
        }
    }

    suspend fun marcarDespachoTerminado(idDespacho: Int): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                DespachoTable.update({ DespachoTable.idDespacho eq idDespacho }) {
                    it[estadoDespacho] = true
                    it[fechaDespacho] = LocalDateTime.now()
                }
            }
        }
    }

    /**
     * Elimina un despacho y devuelve atómicamente todos sus transformadores asociados al estado 'EN PLANTA'.
     */
    suspend fun eliminarDespachoYDevolverTrafos(idDespacho: Int): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                TransformadorTable.update({ TransformadorTable.idDespacho eq idDespacho }) {
                    it[estado] = "EN PLANTA"
                    it[TransformadorTable.idDespacho] = null
                    it[TransformadorTable.idRemision] = null
                }
                DespachoTable.deleteWhere { DespachoTable.idDespacho eq idDespacho }
            }
        }
    }

    /**
     * Obtiene los transformadores de un cliente que están disponibles en planta (sin despacho)
     * o que ya están asignados a este despacho (`PrepararDespacho` + `DespachoARemision2`).
     */
    suspend fun getTransformadoresParaDespacho(
        idDespacho: Int,
        idCliente: Int
    ): Result<List<DespachoTrafoItem>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                (TransformadorTable innerJoin EntradaTable leftJoin RemisionTable)
                    .selectAll()
                    .where {
                        (EntradaTable.idCliente eq idCliente) and
                            ((TransformadorTable.idDespacho eq idDespacho) or TransformadorTable.idDespacho.isNull())
                    }
                    .orderBy(
                        EntradaTable.idEntrada to SortOrder.DESC,
                        TransformadorTable.item to SortOrder.ASC
                    )
                    .map { row ->
                        val tps = row[TransformadorTable.tps]
                        val tss = row[TransformadorTable.tss]
                        val tts = row[TransformadorTable.tts]

                        DespachoTrafoItem(
                            idTransformador = row[TransformadorTable.idTransformador],
                            idEntrada = row[EntradaTable.idEntrada],
                            item = row[TransformadorTable.item],
                            lote = row[EntradaTable.lote],
                            numeroSerie = row[TransformadorTable.numeroSerie],
                            numeroEmpresa = row[TransformadorTable.numeroEmpresa].orEmpty(),
                            marca = row[TransformadorTable.marca].orEmpty(),
                            fase = row[TransformadorTable.fase],
                            kvaEntrada = row[TransformadorTable.kvaEntrada],
                            kvaSalida = row[TransformadorTable.kvaSalida],
                            tensionSalida = "$tps/$tss/$tts",
                            servicioSalida = row[TransformadorTable.servicioSalida].orEmpty().ifBlank { "REPARACION" },
                            tipoTrafoSalida = row[TransformadorTable.tipoTrafoSalida].orEmpty().ifBlank { "CONVENCIONAL" },
                            peso = row[TransformadorTable.peso],
                            estado = row[TransformadorTable.estado],
                            causaDeFalla = row[TransformadorTable.causaDeFalla].orEmpty().ifBlank { CausasFalla.LISTA.first() },
                            idDespachoAsignado = row[TransformadorTable.idDespacho],
                            idRemisionAsignada = row[TransformadorTable.idRemision],
                            numeroRemision = row.getOrNull(RemisionTable.numeroRemision).orEmpty()
                        )
                    }
            }
        }
    }

    /**
     * Asigna o desasigna un transformador al despacho indicado, actualizando su servicio de salida y causa de falla.
     */
    suspend fun actualizarAsignacionTrafoEnDespacho(
        idTransformador: Int,
        idDespacho: Int?,
        servicioSalida: String,
        causaDeFalla: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                TransformadorTable.update({ TransformadorTable.idTransformador eq idTransformador }) {
                    it[TransformadorTable.idDespacho] = idDespacho
                    it[TransformadorTable.servicioSalida] = servicioSalida
                    it[TransformadorTable.causaDeFalla] = causaDeFalla
                    it[TransformadorTable.estado] = if (idDespacho != null) "EN DESPACHO" else "EN PLANTA"
                    if (idDespacho == null) {
                        it[TransformadorTable.idRemision] = null
                    }
                }
            }
        }
    }

    /**
     * Emite una Remisión directamente para los transformadores seleccionados de un Despacho (DespachoARemision2).
     */
    suspend fun emitirRemisionDesdeDespacho(
        idDespacho: Int,
        idCliente: Int,
        idsTransformadores: List<Int>,
        numeroRemision: String,
        ciudad: String,
        destino: String,
        conductor: String,
        cedula: String,
        placa: String,
        contrato: String,
        tipoRemision: String,
        empresaRemision: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                val idRemisionNueva = RemisionTable.insert {
                    it[RemisionTable.idDespacho] = idDespacho
                    it[RemisionTable.idCliente] = idCliente
                    it[RemisionTable.numeroRemision] = numeroRemision.trim().uppercase()
                    it[RemisionTable.fechaRemision] = LocalDate.now()
                    it[RemisionTable.fechaCreacion] = LocalDateTime.now()
                    it[RemisionTable.ciudadRemision] = ciudad.trim().uppercase()
                    it[RemisionTable.destinoRemision] = destino.trim().uppercase()
                    it[RemisionTable.conductorRemision] = conductor.trim().uppercase()
                    it[RemisionTable.cedulaRemision] = cedula.trim()
                    it[RemisionTable.placaRemision] = placa.trim().uppercase()
                    it[RemisionTable.contratoRemision] = contrato.trim().uppercase()
                    it[RemisionTable.tipoRemision] = tipoRemision
                    it[RemisionTable.empresaRemision] = empresaRemision
                    it[RemisionTable.servicioRemision] = "DESPACHO PLANTA"
                    it[RemisionTable.estado] = true
                }[RemisionTable.idRemision]

                if (idsTransformadores.isNotEmpty()) {
                    TransformadorTable.update({ TransformadorTable.idTransformador inList idsTransformadores }) {
                        it[TransformadorTable.idDespacho] = idDespacho
                        it[TransformadorTable.idRemision] = idRemisionNueva
                        it[TransformadorTable.estado] = "ENTREGADO"
                    }
                }

                idRemisionNueva
            }
        }
    }

    // ===================== REMISIONES =====================

    suspend fun getRemisiones(
        tipoFiltro: String = "TODAS",
        empresaFiltro: String = "TODAS",
        limit: Int = 400
    ): Result<List<RemisionItem>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                val baseJoin = RemisionTable
                    .innerJoin(ClienteTable)
                    .leftJoin(DespachoTable)

                val query = baseJoin.selectAll().where {
                    var cond: Op<Boolean> = RemisionTable.idRemision greater 0
                    if (tipoFiltro != "TODAS") {
                        cond = cond and (RemisionTable.tipoRemision eq tipoFiltro)
                    }
                    if (empresaFiltro != "TODAS") {
                        cond = cond and (RemisionTable.empresaRemision eq empresaFiltro)
                    }
                    cond
                }

                query
                    .orderBy(RemisionTable.fechaCreacion to SortOrder.DESC, RemisionTable.idRemision to SortOrder.DESC)
                    .limit(limit)
                    .map { row ->
                        RemisionItem(
                            idRemision = row[RemisionTable.idRemision],
                            idDespacho = row[RemisionTable.idDespacho],
                            noDespacho = row.getOrNull(DespachoTable.noDespacho).orEmpty(),
                            numeroRemision = row[RemisionTable.numeroRemision].orEmpty(),
                            fechaRemision = row[RemisionTable.fechaRemision],
                            idCliente = row[RemisionTable.idCliente],
                            nombreCliente = row[ClienteTable.nombreCliente],
                            ciudad = row[RemisionTable.ciudadRemision].orEmpty(),
                            destino = row[RemisionTable.destinoRemision].orEmpty(),
                            conductor = row[RemisionTable.conductorRemision].orEmpty(),
                            cedula = row[RemisionTable.cedulaRemision].orEmpty(),
                            placa = row[RemisionTable.placaRemision].orEmpty(),
                            telefono = row[RemisionTable.telefonoRemision].orEmpty(),
                            contrato = row[RemisionTable.contratoRemision].orEmpty(),
                            centroDeCostos = row[RemisionTable.centroDeCostosRemision].orEmpty(),
                            tipoRemision = row[RemisionTable.tipoRemision].orEmpty(),
                            empresaRemision = row[RemisionTable.empresaRemision].orEmpty(),
                            servicioRemision = row[RemisionTable.servicioRemision].orEmpty(),
                            facturaNumero = row[RemisionTable.facturaNumero].orEmpty(),
                            estadoActiva = row[RemisionTable.estado]
                        )
                    }
            }
        }
    }

    suspend fun crearRemision(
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
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                RemisionTable.insert {
                    it[RemisionTable.idCliente] = idCliente
                    it[RemisionTable.numeroRemision] = numeroRemision.trim().uppercase()
                    it[RemisionTable.fechaRemision] = LocalDate.now()
                    it[RemisionTable.fechaCreacion] = LocalDateTime.now()
                    it[RemisionTable.ciudadRemision] = ciudad.trim().uppercase()
                    it[RemisionTable.destinoRemision] = destino.trim().uppercase()
                    it[RemisionTable.conductorRemision] = conductor.trim().uppercase()
                    it[RemisionTable.cedulaRemision] = cedula.trim()
                    it[RemisionTable.placaRemision] = placa.trim().uppercase()
                    it[RemisionTable.telefonoRemision] = telefono.trim()
                    it[RemisionTable.contratoRemision] = contrato.trim().uppercase()
                    it[RemisionTable.centroDeCostosRemision] = centroDeCostos.trim().uppercase()
                    it[RemisionTable.tipoRemision] = tipoRemision
                    it[RemisionTable.empresaRemision] = empresaRemision
                    it[RemisionTable.servicioRemision] = servicioRemision
                    it[RemisionTable.facturaNumero] = facturaNumero.trim()
                    it[RemisionTable.estado] = true
                }[RemisionTable.idRemision]
            }
        }
    }

    suspend fun anularRemision(idRemision: Int): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                RemisionTable.update({ RemisionTable.idRemision eq idRemision }) {
                    it[estado] = false
                }
            }
        }
    }

    suspend fun eliminarRemision(idRemision: Int): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                TransformadorTable.update({ TransformadorTable.idRemision eq idRemision }) {
                    it[TransformadorTable.idRemision] = null
                }
                RemisionTable.deleteWhere { RemisionTable.idRemision eq idRemision }
            }
        }
    }

    // ===================== CONTROL TOTAL (TRAZABILIDAD DE PLANTA) =====================

    suspend fun getControlTotalTrafos(limit: Int = 1000): Result<List<ControlTotalItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                transaction {
                    (EntradaTable innerJoin TransformadorTable innerJoin ClienteTable innerJoin CiudadTable leftJoin DespachoTable leftJoin RemisionTable)
                        .selectAll()
                        .orderBy(
                            EntradaTable.fechaRecepcion to SortOrder.DESC,
                            TransformadorTable.idTransformador to SortOrder.DESC
                        )
                        .limit(limit)
                        .map { row ->
                            val tpe = row[TransformadorTable.tpe]
                            val tse = row[TransformadorTable.tse]
                            val tte = row[TransformadorTable.tte]
                            val tps = row[TransformadorTable.tps]
                            val tss = row[TransformadorTable.tss]
                            val tts = row[TransformadorTable.tts]

                            ControlTotalItem(
                                idTransformador = row[TransformadorTable.idTransformador],
                                idEntrada = row[EntradaTable.idEntrada],
                                nombreCliente = row[ClienteTable.nombreCliente],
                                lote = row[EntradaTable.lote],
                                numeroSerie = row[TransformadorTable.numeroSerie],
                                numeroEmpresa = row[TransformadorTable.numeroEmpresa].orEmpty(),
                                fase = row[TransformadorTable.fase],
                                marca = row[TransformadorTable.marca].orEmpty(),
                                kvaEntrada = row[TransformadorTable.kvaEntrada],
                                kvaSalida = row[TransformadorTable.kvaSalida],
                                tensionEntrada = "$tpe-$tse-$tte",
                                tensionSalida = "$tps-$tss-$tts",
                                servicioEntrada = row[TransformadorTable.servicioEntrada].orEmpty(),
                                servicioSalida = row[TransformadorTable.servicioSalida].orEmpty(),
                                estado = row[TransformadorTable.estado],
                                numeroRemision = row.getOrNull(RemisionTable.numeroRemision).orEmpty(),
                                noDespacho = row.getOrNull(DespachoTable.noDespacho).orEmpty(),
                                fechaRecepcion = row[EntradaTable.fechaRecepcion],
                                nombreCiudad = row[CiudadTable.nombreCiudad],
                                contrato = row[EntradaTable.contrato].orEmpty(),
                                op = row[EntradaTable.op].orEmpty(),
                                centroDeCostos = row[EntradaTable.centroDeCostos].orEmpty()
                            )
                        }
                }
            }
        }
}
