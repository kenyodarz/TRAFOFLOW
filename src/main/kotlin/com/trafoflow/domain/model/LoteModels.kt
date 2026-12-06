package com.trafoflow.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Constantes oficiales del dominio TRAFOFLOW para Transformadores.
 */
object TrafoFlowConstants {
    val SERVICIOS = listOf(
        "REPARACION",
        "FABRICACION",
        "MANTENIMIENTO",
        "DADO DE BAJA",
        "GARANTIA",
        "DEVOLUCION",
        "REVISION",
        "RECONSTRUIDO",
        "NUEVO"
    )

    val TIPOS_TRAFO = listOf(
        "CONVENCIONAL",
        "CONV. - REPOT.",
        "AUTOPROTEGIDO",
        "SECO",
        "PAD MOUNTED",
        "POTENCIA",
        "CONV. - VEGETAL"
    )

    val SECCIONES_PRODUCCION = listOf(
        "CONEXIONES",
        "ENSAMBLE",
        "BOBINADO",
        "DESARME Y DESENCUBE",
        "PINTURA",
        "METALMECANICA",
        "NUCLEO"
    )
}

/**
 * Resumen de un Lote para la vista general (PanelLotes2).
 */
data class LoteResumen(
    val idEntrada: Int,
    val idCliente: Int,
    val nombreCliente: String,
    val idCiudad: Int,
    val nombreCiudad: String,
    val idConductor: Int,
    val nombreConductor: String,
    val lote: String,
    val contrato: String,
    val op: String,
    val centroDeCostos: String,
    val representante: String,
    val idEntradaAlmacen: String,
    val placaVehiculo: String,
    val observacion: String,
    val estadoVerificado: Boolean,
    val esNuevo: Boolean,
    val fechaRecepcion: LocalDate?,
    val fechaRegistrado: LocalDateTime?,
    val entregados: Int,
    val pendientes: Int
) {
    val totalTransformadores: Int
        get() = entregados + pendientes
}

/**
 * Fila de transformador en la hoja de entrada / captura masiva (EntradaDeTrafos).
 */
data class TransformadorRow(
    val idTransformador: Int? = null,
    val item: Int = 1,
    val numeroRemision: String = "",
    val numeroEmpresa: String = "",
    val numeroSerie: String = "",
    val marca: String = "",
    val kvaEntrada: Double = 0.0,
    val fase: Int = 1,
    val tension: String = "13200/240/120",
    val aat: String = "0",
    val abt: String = "0",
    val hat: String = "0",
    val hbt: String = "0",
    val ci: Boolean = false,
    val ce: Boolean = false,
    val herraje: String = "NORMAL",
    val ano: Int = 2026,
    val peso: Int = 0,
    val aceite: Int = 0,
    val observacionEntrada: String = "",
    val servicio: String = TrafoFlowConstants.SERVICIOS.first(),
    val tipoTrafo: String = TrafoFlowConstants.TIPOS_TRAFO.first(),
    val estado: String = "EN PLANTA"
) {
    /**
     * Descompone la cadena "Primario/Secundario/Terciario" en 3 enteros seguros.
     */
    fun parseTensionTriplet(): Triple<Int, Int, Int> {
        val parts = tension.split("/").map { it.trim().toIntOrNull() ?: 0 }
        return when {
            parts.size >= 3 -> Triple(parts[0], parts[1], parts[2])
            parts.size == 2 -> Triple(parts[0], parts[1], 0)
            parts.size == 1 -> Triple(parts[0], 0, 0)
            else -> Triple(0, 0, 0)
        }
    }
}

/**
 * Diferencia u observación de almacén registrada para un Lote (DialogoRegistrarDiferencias.java).
 */
data class DiferenciaLoteItem(
    val idDiferencia: Int,
    val idEntrada: Int,
    val descripcion: String
)
