package com.trafoflow.data.repository

import com.trafoflow.core.database.*
import com.trafoflow.domain.model.ProtocoloCalculationInput
import com.trafoflow.domain.model.ProtocoloCalculationResult
import com.trafoflow.domain.model.ProtocoloResumen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Repositorio para consultar y registrar Protocolos de Pruebas de Laboratorio (PROTOCOLO.java / PROTOS.java).
 */
class ProtocolosRepository(
    private val sessionManager: SessionManager
) {

    /**
     * Obtiene el historial de protocolos con toda la trazabilidad de Transformador, Lote, Cliente, Remisión y Despacho.
     */
    suspend fun getProtocolosHistorial(limit: Int = 300): Result<List<ProtocoloResumen>> =
        withContext(Dispatchers.IO) {
            runCatching {
                transaction {
                    (ProtocolosTable innerJoin TransformadorTable innerJoin EntradaTable innerJoin ClienteTable leftJoin UsuarioTable leftJoin DespachoTable leftJoin RemisionTable)
                        .selectAll()
                        .orderBy(ProtocolosTable.idProtocolo to SortOrder.DESC)
                        .limit(limit)
                        .map { row ->
                            val tps = row[TransformadorTable.tps]
                            val tss = row[TransformadorTable.tss]
                            val tts = row[TransformadorTable.tts]

                            ProtocoloResumen(
                                idProtocolo = row[ProtocolosTable.idProtocolo],
                                idTransformador = row[ProtocolosTable.idTransformador],
                                codigo = row[ProtocolosTable.codigo],
                                nombreCliente = row[ClienteTable.nombreCliente],
                                numeroSerie = row[TransformadorTable.numeroSerie],
                                numeroEmpresa = row[TransformadorTable.numeroEmpresa].orEmpty(),
                                marca = row[TransformadorTable.marca].orEmpty(),
                                kvaSalida = row[TransformadorTable.kvaSalida],
                                fase = row[TransformadorTable.fase],
                                tension = "$tps/$tss/$tts",
                                lote = row[EntradaTable.lote],
                                numeroRemision = row.getOrNull(RemisionTable.numeroRemision).orEmpty(),
                                noDespacho = row.getOrNull(DespachoTable.noDespacho).orEmpty(),
                                servicioSalida = row[TransformadorTable.servicioSalida].orEmpty(),
                                elaboroUsuario = row.getOrNull(UsuarioTable.nombreUsuario).orEmpty(),
                                op = row[EntradaTable.op].orEmpty(),
                                contrato = row[EntradaTable.contrato].orEmpty(),
                                fechaRegistro = row[ProtocolosTable.fechaDeRegistro]
                            )
                        }
                }
            }
        }

    /**
     * Busca un transformador por su número de serie para cargar automáticamente sus datos de placa en el laboratorio.
     */
    suspend fun buscarTransformadorPorSerie(numeroSerie: String): Result<Map<String, Any?>?> =
        withContext(Dispatchers.IO) {
            runCatching {
                transaction {
                    val row = (TransformadorTable innerJoin EntradaTable innerJoin ClienteTable)
                        .selectAll()
                        .where { TransformadorTable.numeroSerie eq numeroSerie.trim() }
                        .orderBy(TransformadorTable.idTransformador to SortOrder.DESC)
                        .firstOrNull() ?: return@transaction null

                    mapOf(
                        "idTransformador" to row[TransformadorTable.idTransformador],
                        "numeroSerie" to row[TransformadorTable.numeroSerie],
                        "numeroEmpresa" to row[TransformadorTable.numeroEmpresa].orEmpty(),
                        "marca" to row[TransformadorTable.marca].orEmpty(),
                        "kva" to row[TransformadorTable.kvaSalida],
                        "fase" to row[TransformadorTable.fase],
                        "vp" to row[TransformadorTable.tps],
                        "vs" to row[TransformadorTable.tss],
                        "ano" to row[TransformadorTable.ano],
                        "servicio" to row[TransformadorTable.servicioSalida].orEmpty(),
                        "nombreCliente" to row[ClienteTable.nombreCliente],
                        "lote" to row[EntradaTable.lote]
                    )
                }
            }
        }

    /**
     * Guarda un nuevo protocolo calculado en el laboratorio dentro de la tabla `protocolos`,
     * generando automáticamente su código consecutivo `A-XXXX-YY`.
     */
    suspend fun guardarProtocoloCalculado(
        idTransformador: Int?,
        numeroSerieManual: String,
        input: ProtocoloCalculationInput,
        result: ProtocoloCalculationResult
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                val targetTrafoId = idTransformador ?: run {
                    val found = TransformadorTable
                        .selectAll()
                        .where { TransformadorTable.numeroSerie eq numeroSerieManual.trim() }
                        .firstOrNull()
                        ?.get(TransformadorTable.idTransformador)
                    found ?: TransformadorTable.selectAll().firstOrNull()?.get(TransformadorTable.idTransformador)
                        ?: error("No hay ningún transformador registrado en la base de datos para asociar el protocolo.")
                }

                val nextNumber = (ProtocolosTable.selectAll().count() + 1).toString().padStart(4, '0')
                val yearSuffix = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yy"))
                val codigoGenerado = "A-$nextNumber-$yearSuffix"
                val dim = result.dimensionesSugeridas

                ProtocolosTable.insert {
                    it[ProtocolosTable.idTransformador] = targetTrafoId
                    it[ProtocolosTable.codigo] = codigoGenerado
                    it[ProtocolosTable.frecuencia] = input.frecuenciaHz.toPlainString()
                    it[ProtocolosTable.refrigeracion] = input.refrigeracion.label
                    it[ProtocolosTable.tensionSerie] = result.tensionSerie
                    it[ProtocolosTable.nba] = result.nbaBil
                    it[ProtocolosTable.claseAislamiento] = input.claseAislamiento.name
                    it[ProtocolosTable.i1] = result.i1PrimariaAmp.toPlainString()
                    it[ProtocolosTable.i2] = result.i2SecundariaAmp.toPlainString()
                    it[ProtocolosTable.temperaturaDeEnsayo] = input.temperaturaEnsayoC.toPlainString()
                    it[ProtocolosTable.conmutador] = input.posicionConmutadorNominal.toString()
                    it[ProtocolosTable.grupoDeConexion] = result.grupoConexion
                    it[ProtocolosTable.polaridad] = result.polaridad
                    it[ProtocolosTable.resUv] = input.resUV.toPlainString()
                    it[ProtocolosTable.resVw] = input.resVW.toPlainString()
                    it[ProtocolosTable.resWu] = input.resWU.toPlainString()
                    it[ProtocolosTable.proResUno] = result.promedioResistenciaAltaOhm.toPlainString()
                    it[ProtocolosTable.materialConductorAlta] = input.materialAlta.label
                    it[ProtocolosTable.resXy] = input.resXY.toPlainString()
                    it[ProtocolosTable.resYz] = input.resYZ.toPlainString()
                    it[ProtocolosTable.resZx] = input.resZX.toPlainString()
                    it[ProtocolosTable.proResDos] = result.promedioResistenciaBajaMOhm.toPlainString()
                    it[ProtocolosTable.materialConductorBaja] = input.materialBaja.label
                    it[ProtocolosTable.iu] = input.iU.toPlainString()
                    it[ProtocolosTable.iv] = input.iV.toPlainString()
                    it[ProtocolosTable.iw] = input.iW.toPlainString()
                    it[ProtocolosTable.promedioI] = result.promedioCorrienteVacioPorc.toPlainString()
                    it[ProtocolosTable.poMedido] = input.poMedidoW.toPlainString()
                    it[ProtocolosTable.vcc] = input.vccMedidoV.toPlainString()
                    it[ProtocolosTable.pcu] = input.pcuMedidoW.toPlainString()
                    it[ProtocolosTable.pcuA85] = result.perdidasPcu85W.toPlainString()
                    it[ProtocolosTable.i2r] = result.perdidasI2rAmbienteW.toPlainString()
                    it[ProtocolosTable.i2rA85] = result.perdidasI2r85W.toPlainString()
                    it[ProtocolosTable.impedancia] = result.impedanciaPorcZ.toPlainString()
                    it[ProtocolosTable.impedancia85] = result.impedanciaPorcZ85.toPlainString()
                    it[ProtocolosTable.reg] = result.regulacionPorcReg.toPlainString()
                    it[ProtocolosTable.ef] = result.eficienciaPorcEf.toPlainString()
                    it[ProtocolosTable.largoTanque] = dim.largoMm.toString()
                    it[ProtocolosTable.anchoTanque] = dim.anchoMm.toString()
                    it[ProtocolosTable.altoTanque] = dim.altoMm.toString()
                    it[ProtocolosTable.color] = dim.color
                    it[ProtocolosTable.espesor] = dim.espesorMicras.toString()
                    it[ProtocolosTable.radiadores] = dim.elementosRadiador.toString()
                    it[ProtocolosTable.largoRadiador] = dim.largoElementoMm.toString()
                    it[ProtocolosTable.altoRadiador] = dim.altoElementoMm.toString()
                    it[ProtocolosTable.fechaDeRegistro] = LocalDateTime.now()
                    it[ProtocolosTable.estadoServicio] = input.servicio
                    it[ProtocolosTable.idUsuario] = sessionManager.currentUserId
                }

                codigoGenerado
            }
        }
    }
}
