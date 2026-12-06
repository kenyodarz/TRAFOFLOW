package com.trafoflow.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Causas de falla estándar registradas en DespachoARemision2.java.
 */
object CausasFalla {
    val LISTA = listOf(
        "SIN FALLA / OPERATIVO",
        "CORTOCIRCUITO EN DEVANADO PRIMARIO",
        "CORTOCIRCUITO EN DEVANADO SECUNDARIO",
        "DISEÑO DEFECTUOSO",
        "FALLA DE AISLAMIENTO",
        "FALLA POR MANIPULACION",
        "HUMEDAD",
        "PUNTO CALIENTE EN FASE",
        "SOBRECARGA",
        "SOBRETENSION DE ORIGEN ATMOSFERICO O MANIOBRA"
    )
}

/**
 * Modelo de un Despacho registrado en planta (Despacho.java / PanelDespachos.java).
 */
data class DespachoItem(
    val idDespacho: Int,
    val noDespacho: String,
    val fechaDespacho: LocalDateTime?,
    val idCliente: Int,
    val nombreCliente: String,
    val estadoTerminado: Boolean,
    val descripcion: String,
    val nombreUsuario: String
)

/**
 * Transformador disponible o asignado a un Despacho (PrepararDespacho.java / DespachoARemision2.java).
 */
data class DespachoTrafoItem(
    val idTransformador: Int,
    val idEntrada: Int,
    val item: Int,
    val lote: String,
    val numeroSerie: String,
    val numeroEmpresa: String,
    val marca: String,
    val fase: Int,
    val kvaEntrada: Double,
    val kvaSalida: Double,
    val tensionSalida: String,
    val servicioSalida: String,
    val tipoTrafoSalida: String,
    val peso: Int,
    val estado: String,
    val causaDeFalla: String,
    val idDespachoAsignado: Int?,
    val idRemisionAsignada: Int?,
    val numeroRemision: String
)

/**
 * Modelo de una Remisión TRAFOFLOW / Consorcio (Remision.java / PanelRemisiones.java).
 */
data class RemisionItem(
    val idRemision: Int,
    val idDespacho: Int?,
    val noDespacho: String,
    val numeroRemision: String,
    val fechaRemision: LocalDate?,
    val idCliente: Int,
    val nombreCliente: String,
    val ciudad: String,
    val destino: String,
    val conductor: String,
    val cedula: String,
    val placa: String,
    val telefono: String,
    val contrato: String,
    val centroDeCostos: String,
    val tipoRemision: String,    // "CON RETORNO" o "SIN RETORNO"
    val empresaRemision: String, // "TRAFOFLOW", "CONSORCIO", "MEDIDORES"
    val servicioRemision: String,
    val facturaNumero: String,
    val estadoActiva: Boolean
)

/**
 * Modelo de fila de la sabana general de trazabilidad (ControlTotal.java / PanelControl.java).
 */
data class ControlTotalItem(
    val idTransformador: Int,
    val idEntrada: Int,
    val nombreCliente: String,
    val lote: String,
    val numeroSerie: String,
    val numeroEmpresa: String,
    val fase: Int,
    val marca: String,
    val kvaEntrada: Double,
    val kvaSalida: Double,
    val tensionEntrada: String,
    val tensionSalida: String,
    val servicioEntrada: String,
    val servicioSalida: String,
    val estado: String,
    val numeroRemision: String,
    val noDespacho: String,
    val fechaRecepcion: LocalDate?,
    val nombreCiudad: String,
    val contrato: String,
    val op: String,
    val centroDeCostos: String
)
