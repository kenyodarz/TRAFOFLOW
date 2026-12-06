package com.trafoflow.domain.model

import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

enum class MaterialConductor(val label: String, val kcValue: BigDecimal) {
    COBRE("COBRE", BigDecimal("234.5")),
    ALUMINIO("ALUMINIO", BigDecimal("225.0"))
}

enum class TipoRefrigeracion(val label: String, val esSeco: Boolean) {
    ONAN("ONAN", false),
    ONAF("ONAF", false),
    AN("AN", true)
}

enum class ClaseAislamiento(val label: String, val tempReferencia: BigDecimal, val columnaPcTabla: String) {
    AO("Ao (Aceite 85°C)", BigDecimal("85.0"), "pc"),
    A("Clase A (75°C)", BigDecimal("75.0"), "pc75"),
    E("Clase E (85°C)", BigDecimal("85.0"), "pc85"),
    B("Clase B (100°C)", BigDecimal("100.0"), "pc100"),
    F("Clase F (120°C)", BigDecimal("120.0"), "pc120"),
    H("Clase H (145°C)", BigDecimal("145.0"), "pc145")
}

/**
 * Resumen de un protocolo registrado para la tabla histórica (PROTOCOLO.java).
 */
data class ProtocoloResumen(
    val idProtocolo: Int,
    val idTransformador: Int,
    val codigo: String,
    val nombreCliente: String,
    val numeroSerie: String,
    val numeroEmpresa: String,
    val marca: String,
    val kvaSalida: Double,
    val fase: Int,
    val tension: String,
    val lote: String,
    val numeroRemision: String,
    val noDespacho: String,
    val servicioSalida: String,
    val elaboroUsuario: String,
    val op: String,
    val contrato: String,
    val fechaRegistro: LocalDateTime?
)

/**
 * Fila de posición del conmutador (1 a 5) con su tensión nominal, relación teórica Rn,
 * límites de tolerancia (±0.5%: Rn * 0.995 y Rn * 1.005) y valores medidos en fases U, V, W.
 */
data class TapPositionRow(
    val posicion: Int,
    val tensionNominalPrimaria: BigDecimal,
    val rnTeorica: BigDecimal,
    val rnMinima: BigDecimal,
    val rnMaxima: BigDecimal,
    val medidoU: BigDecimal = BigDecimal.ZERO,
    val medidoV: BigDecimal = BigDecimal.ZERO,
    val medidoW: BigDecimal = BigDecimal.ZERO,
    val cumpleU: Boolean = true,
    val cumpleV: Boolean = true,
    val cumpleW: Boolean = true
)

/**
 * Valores garantizados por norma cargados desde las tablas de PostgreSQL según KVA, Fase, Año y Servicio.
 */
data class ValoresGarantizados(
    val tablaNorma: String = "N/A",
    val kvaReferencia: BigDecimal = BigDecimal.ZERO,
    val ioGarantizado: BigDecimal = BigDecimal.ZERO,
    val poGarantizado: BigDecimal = BigDecimal.ZERO,
    val pcuGarantizado: BigDecimal = BigDecimal.ZERO,
    val uzGarantizado: BigDecimal = BigDecimal.ZERO
)

/**
 * Dimensiones estándar sugeridas del tanque y radiadores según KVA, Fase y Cliente.
 */
data class DimensionesTanque(
    val anchoMm: Int,
    val largoMm: Int,
    val altoMm: Int,
    val elementosRadiador: Int,
    val largoElementoMm: Int,
    val altoElementoMm: Int,
    val color: String,
    val espesorMicras: Int
)

/**
 * Parámetros de entrada para el motor de cálculo de alta precisión del protocolo.
 */
data class ProtocoloCalculationInput(
    val kva: BigDecimal = BigDecimal("15"),
    val fase: Int = 1,
    val voltajePrimario: Int = 13200,
    val voltajeSecundario: Int = 240,
    val posicionConmutadorNominal: Int = 2, // Posición 1..5 (por defecto 2 o 3)
    val frecuenciaHz: BigDecimal = BigDecimal("400"),
    val temperaturaEnsayoC: BigDecimal = BigDecimal("30.0"),
    val materialAlta: MaterialConductor = MaterialConductor.COBRE,
    val materialBaja: MaterialConductor = MaterialConductor.COBRE,
    val refrigeracion: TipoRefrigeracion = TipoRefrigeracion.ONAN,
    val claseAislamiento: ClaseAislamiento = ClaseAislamiento.AO,
    val servicio: String = "REPARACION",
    val nombreCliente: String = "",
    // Resistencias medidas AT (Ohmios)
    val resUV: BigDecimal = BigDecimal("28.50"),
    val resVW: BigDecimal = BigDecimal("28.50"),
    val resWU: BigDecimal = BigDecimal("28.50"),
    // Resistencias medidas BT (miliOhmios)
    val resXY: BigDecimal = BigDecimal("12.40"),
    val resYZ: BigDecimal = BigDecimal("12.40"),
    val resZX: BigDecimal = BigDecimal("12.40"),
    // Corrientes de excitación en vacío (Amperios)
    val iU: BigDecimal = BigDecimal("0.85"),
    val iV: BigDecimal = BigDecimal("0.85"),
    val iW: BigDecimal = BigDecimal("0.85"),
    // Ensayo de vacío y cortocircuito
    val poMedidoW: BigDecimal = BigDecimal("65.0"),
    val pcuMedidoW: BigDecimal = BigDecimal("235.0"),
    val vccMedidoV: BigDecimal = BigDecimal("396.0"),
    // Mediciones en las 5 posiciones del conmutador (U, V, W)
    val medicionesConmutador: List<Triple<BigDecimal, BigDecimal, BigDecimal>> = List(5) {
        Triple(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO)
    }
)

/**
 * Resultados calculados con alta precisión (BigDecimal DECIMAL128).
 */
data class ProtocoloCalculationResult(
    val tensionSerie: String,
    val nbaBil: String,
    val grupoConexion: String,
    val polaridad: String,
    val tensionPruebaBtKv: Int,
    val tiempoPruebaSegundos: Int,
    val i1PrimariaAmp: BigDecimal,
    val i2SecundariaAmp: BigDecimal,
    val promedioCorrienteVacioPorc: BigDecimal,
    val promedioResistenciaAltaOhm: BigDecimal,
    val promedioResistenciaBajaMOhm: BigDecimal,
    val constanteKc: BigDecimal,
    val factorCorreccionTempK: BigDecimal,
    val perdidasI2rAmbienteW: BigDecimal,
    val perdidasI2r85W: BigDecimal,
    val perdidasPcu85W: BigDecimal,
    val resistenciaPorcR: BigDecimal,
    val resistenciaPorcR85: BigDecimal,
    val impedanciaPorcZ: BigDecimal,
    val reactanciaPorcX: BigDecimal,
    val impedanciaPorcZ85: BigDecimal,
    val regulacionPorcReg: BigDecimal,
    val eficienciaPorcEf: BigDecimal,
    val posicionesConmutador: List<TapPositionRow>,
    val dimensionesSugeridas: DimensionesTanque,
    val valoresGarantizados: ValoresGarantizados = ValoresGarantizados()
) {
    val cumpleIo: Boolean
        get() = valoresGarantizados.ioGarantizado <= BigDecimal.ZERO || promedioCorrienteVacioPorc <= valoresGarantizados.ioGarantizado

    val cumplePo: Boolean
        get() = true

    val cumplePcu85: Boolean
        get() = valoresGarantizados.pcuGarantizado <= BigDecimal.ZERO || perdidasPcu85W <= valoresGarantizados.pcuGarantizado
}
