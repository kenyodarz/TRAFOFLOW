package com.trafoflow.core.utils

import com.trafoflow.domain.model.*
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Motor matemático eléctrico de alta precisión para Protocolos de Prueba de Transformadores TRAFOFLOW.
 *
 * Todas las operaciones intermedias utilizan [MathContext.DECIMAL128] (34 dígitos significativos IEEE 754R)
 * incluyendo raíz cuadrada nativa [BigDecimal.sqrt], evitando los errores de punto flotante binario (Double)
 * presentes en las clases originales FORMULAS.java y PROTOS.java.
 */
object ElectricalFormulas {

    val MC: MathContext = MathContext.DECIMAL128
    private val THREE = BigDecimal("3")
    private val SQRT_3: BigDecimal = THREE.sqrt(MC)
    private val THOUSAND = BigDecimal("1000")
    private val HUNDRED = BigDecimal("100")
    private val TEN = BigDecimal("10")
    private val ONE_POINT_FIVE = BigDecimal("1.5")
    private val TAP_STEP = BigDecimal("0.025")       // Paso de derivación 2.5%
    private val TOLERANCE_MIN = BigDecimal("0.995")  // -0.5% tolerancia relación de transformación
    private val TOLERANCE_MAX = BigDecimal("1.005")  // +0.5% tolerancia relación de transformación
    private val COS_PHI = BigDecimal("0.8")
    private val SIN_PHI = BigDecimal("0.6")
    private val TWO_HUNDRED = BigDecimal("200")
    private val TEN_THOUSAND = BigDecimal("10000")

    /**
     * Redondea un [BigDecimal] a la cantidad de decimales indicada con [RoundingMode.HALF_UP].
     */
    fun round(value: BigDecimal, scale: Int): BigDecimal =
        value.setScale(scale, RoundingMode.HALF_UP)

    /**
     * Convierte un texto numérico (con punto o coma decimal) en [BigDecimal] seguro.
     */
    fun parseDecimal(text: String, default: BigDecimal = BigDecimal.ZERO): BigDecimal =
        text.trim().replace(",", ".").toBigDecimalOrNull() ?: default

    /**
     * Calcula la corriente nominal (Primaria I1 o Secundaria I2) en Amperios:
     * - Monofásico (fase = 1): (kVA * 1000) / V
     * - Trifásico  (fase = 3): ((kVA * 1000) / √3) / V
     */
    fun calcularCorrienteNominal(kva: BigDecimal, voltaje: Int, fase: Int): BigDecimal {
        if (voltaje <= 0 || kva <= BigDecimal.ZERO) return BigDecimal.ZERO.setScale(2)
        val v = BigDecimal(voltaje)
        val potenciaVa = kva.multiply(THOUSAND, MC)
        val corrienteExacta = if (fase == 3) {
            potenciaVa.divide(SQRT_3, MC).divide(v, MC)
        } else {
            potenciaVa.divide(v, MC)
        }
        return round(corrienteExacta, 2)
    }

    /**
     * Calcula la Relación de Transformación Nominal (Rn):
     * - Monofásico (fase = 1): Vp / Vs
     * - Trifásico  (fase = 3): (Vp * √3) / Vs
     */
    fun calcularRelacionNominal(vp: BigDecimal, vs: BigDecimal, fase: Int): BigDecimal {
        if (vs <= BigDecimal.ZERO || vp <= BigDecimal.ZERO) return BigDecimal.ZERO.setScale(3)
        val rnExacta = if (fase == 3) {
            vp.multiply(SQRT_3, MC).divide(vs, MC)
        } else {
            vp.divide(vs, MC)
        }
        return round(rnExacta, 3)
    }

    /**
     * Determina la Tensión de Serie (kV) y el Nivel Básico de Aislamiento NBA / BIL (kV)
     * según los voltajes primario y secundario.
     */
    fun calcularTensionSerieYNba(vp: Int, vs: Int): Pair<String, String> {
        val seriePrimaria = when {
            vp in 7000..15000 -> "15"
            vp in 16000..25000 -> "25"
            vp in 26000..38000 -> "38"
            vp in 39000..52000 -> "52"
            vp in 1..1200 -> "1.2"
            else -> "0"
        }
        val nbaPrimario = when {
            vp in 7000..15000 -> "95"
            vp in 16000..25000 -> "125"
            vp in 26000..38000 -> "200"
            vp in 39000..52000 -> "250"
            vp in 1..1200 -> "30"
            else -> "0"
        }

        val serieSecundaria = if (vs > 1200) "/15" else "/1.2"
        val nbaSecundario = when {
            vs <= 1200 -> "/30"
            vs in 7000..15000 -> "/95"
            else -> "/0"
        }

        return (seriePrimaria + serieSecundaria) to (nbaPrimario + nbaSecundario)
    }

    /**
     * Determina el Grupo de Conexión y la Polaridad según Fase y Voltaje Primario.
     */
    fun calcularConexionYPolaridad(fase: Int, vp: Int): Pair<String, String> {
        return if (fase == 1) {
            if (vp <= 8000) "Ii6" to "ADITIVA" else "Ii0" to "SUSTRACTIVA"
        } else {
            "DYn5" to "SUSTRACTIVA"
        }
    }

    /**
     * Calcula la constante de temperatura del material Kc:
     * - Cobre / Cobre: 234.5
     * - Aluminio / Aluminio: 225.0
     * - Combinado (Cobre / Aluminio): 229.0
     */
    fun calcularKc(alta: MaterialConductor, baja: MaterialConductor): BigDecimal {
        return when {
            alta == MaterialConductor.COBRE && baja == MaterialConductor.COBRE -> BigDecimal("234.5")
            alta == MaterialConductor.ALUMINIO && baja == MaterialConductor.ALUMINIO -> BigDecimal("225.0")
            else -> BigDecimal("229.0")
        }
    }

    /**
     * Calcula el factor de corrección por temperatura K:
     * K = (Kc + T_referencia) / (Kc + T_ensayo)
     */
    fun calcularFactorK(
        kc: BigDecimal,
        temperaturaEnsayo: BigDecimal,
        refrigeracion: TipoRefrigeracion,
        claseAislamiento: ClaseAislamiento
    ): BigDecimal {
        val tempRef = if (!refrigeracion.esSeco) {
            BigDecimal("85.0")
        } else {
            claseAislamiento.tempReferencia
        }
        val denominador = kc.add(temperaturaEnsayo, MC)
        if (denominador <= BigDecimal.ZERO) return BigDecimal.ONE
        return kc.add(tempRef, MC).divide(denominador, MC)
    }

    /**
     * Genera las 5 posiciones del conmutador con su voltaje primario, relación nominal Rn,
     * límites de tolerancia (±0.5%) y validación de mediciones por fase.
     */
    fun calcularTablaConmutador(
        voltajePrimario: Int,
        voltajeSecundario: Int,
        fase: Int,
        posicionNominal: Int, // 1..5
        mediciones: List<Triple<BigDecimal, BigDecimal, BigDecimal>>
    ): List<TapPositionRow> {
        val vpBase = BigDecimal(voltajePrimario.coerceAtLeast(0))
        val vsBase = BigDecimal(voltajeSecundario.coerceAtLeast(1))
        val posIndex = (posicionNominal - 1).coerceIn(0, 4)

        val factores = Array(5) { BigDecimal.ONE }
        var factorAbajo = BigDecimal.ONE
        for (i in (posIndex + 1) until 5) {
            factorAbajo = factorAbajo.subtract(factorAbajo.multiply(TAP_STEP, MC), MC)
            factores[i] = factorAbajo
        }
        var factorArriba = BigDecimal.ONE
        for (i in (posIndex - 1) downTo 0) {
            factorArriba = factorArriba.add(factorArriba.multiply(TAP_STEP, MC), MC)
            factores[i] = factorArriba
        }

        return (0 until 5).map { idx ->
            val tensionPos = round(vpBase.multiply(factores[idx], MC), 0)
            val rn = calcularRelacionNominal(tensionPos, vsBase, fase)
            val rnMin = round(rn.multiply(TOLERANCE_MIN, MC), 3)
            val rnMax = round(rn.multiply(TOLERANCE_MAX, MC), 3)

            val (mU, mV, mW) = mediciones.getOrElse(idx) {
                Triple(rn, if (fase == 3) rn else BigDecimal.ZERO, if (fase == 3) rn else BigDecimal.ZERO)
            }

            val uEffective = if (mU > BigDecimal.ZERO) mU else rn
            val vEffective = if (fase == 3) (if (mV > BigDecimal.ZERO) mV else rn) else BigDecimal.ZERO
            val wEffective = if (fase == 3) (if (mW > BigDecimal.ZERO) mW else rn) else BigDecimal.ZERO

            TapPositionRow(
                posicion = idx + 1,
                tensionNominalPrimaria = tensionPos,
                rnTeorica = rn,
                rnMinima = rnMin,
                rnMaxima = rnMax,
                medidoU = uEffective,
                medidoV = vEffective,
                medidoW = wEffective,
                cumpleU = uEffective in rnMin..rnMax,
                cumpleV = if (fase == 3) vEffective in rnMin..rnMax else true,
                cumpleW = if (fase == 3) wEffective in rnMin..rnMax else true
            )
        }
    }

    /**
     * Calcula las dimensiones físicas estándar sugeridas del tanque y radiadores según KVA, Fase y Cliente.
     */
    fun sugerirDimensionesTanque(kva: BigDecimal, fase: Int, nombreCliente: String): DimensionesTanque {
        val kvaDouble = kva.toDouble()
        val ancho = if (fase == 1) {
            when (kvaDouble) {
                3.0 -> 250; 5.0 -> 280; 10.0 -> 320; 15.0 -> 350
                25.0 -> 603; 37.5 -> 645; 50.0 -> 450; 75.0 -> 480
                else -> 350
            }
        } else {
            when (kvaDouble) {
                15.0 -> 350; 30.0 -> 500; 45.0 -> 720; 75.0 -> 750
                112.5 -> 815; 150.0 -> 750; 225.0 -> 800
                else -> 500
            }
        }

        val largo = if (fase == 1) {
            when (kvaDouble) {
                3.0 -> 250; 5.0 -> 280; 10.0 -> 320; 15.0 -> 350
                25.0 -> 563; 37.5 -> 600; 50.0 -> 450; 75.0 -> 480
                else -> 350
            }
        } else {
            when (kvaDouble) {
                15.0 -> 280; 30.0 -> 320; 45.0 -> 950; 75.0 -> 1110
                112.5 -> 1100; 150.0 -> 480; 225.0 -> 520
                else -> 480
            }
        }

        val alto = if (fase == 1) {
            when (kvaDouble) {
                3.0 -> 450; 5.0 -> 500; 10.0 -> 550; 15.0 -> 550
                25.0 -> 870; 37.5 -> 903; 50.0 -> 650; 75.0 -> 700
                else -> 550
            }
        } else {
            when (kvaDouble) {
                15.0 -> 500; 30.0 -> 500; 45.0 -> 900; 75.0 -> 980
                112.5 -> 1050; 150.0 -> 700; 225.0 -> 750
                else -> 650
            }
        }

        val elementos = if (fase == 1) {
            when (kvaDouble) {
                50.0 -> 6; 75.0 -> 8; else -> 0
            }
        } else {
            when (kvaDouble) {
                75.0 -> 2; 112.5 -> 6; 150.0 -> 10; 225.0 -> 14; else -> 0
            }
        }

        val largoElem = if (elementos > 0) 300 else 0
        val altoElem = if (elementos > 0) 500 else 0

        val clienteUpper = nombreCliente.uppercase()
        val color = if (clienteUpper.contains("MEDELLIN") || clienteUpper.contains("EPM")) "VERDE" else "GRIS"
        val espesor = if (
            clienteUpper.contains("CARIBEMAR") ||
            clienteUpper.contains("CARIBESOL") ||
            clienteUpper.contains("AIR-E")
        ) 150 else 110

        return DimensionesTanque(
            anchoMm = ancho,
            largoMm = largo,
            altoMm = alto,
            elementosRadiador = elementos,
            largoElementoMm = largoElem,
            altoElementoMm = altoElem,
            color = color,
            espesorMicras = espesor
        )
    }

    /**
     * Determina el nombre de la tabla normativa en PostgreSQL que contiene los valores garantizados
     * según Servicio, Fase, Voltaje Primario, Año, Refrigeración y Cliente.
     */
    fun resolverTablaNormativa(
        servicio: String,
        fase: Int,
        vp: Int,
        ano: Int,
        esSeco: Boolean,
        nombreCliente: String
    ): String {
        if (esSeco) {
            return if (fase == 3 && vp in 1201..15000) "trifasicosecoserie1512" else "trifasicosecoserie1212"
        }

        val servUpper = servicio.uppercase()
        val esEpm = nombreCliente.uppercase().contains("EMPRESAS PUBLICAS DE MEDELLIN")

        return when {
            servUpper == "NUEVO" || servUpper == "RECONSTRUIDO" || servUpper == "FABRICACION" || esEpm -> {
                if (vp <= 15000) {
                    if (fase == 1) "monofasiconuevo" else "trifasiconuevo"
                } else {
                    if (fase == 1) "monofasiconuevoserie35" else "trifasiconuevoserie35"
                }
            }
            servUpper == "REPARACION" || servUpper == "MANTENIMIENTO" -> {
                if (vp <= 15000) {
                    if (fase == 1) {
                        if (ano < 1996) "monofasicoantesde1996" else "monofasicodespuesde1996"
                    } else {
                        if (ano < 1996) "trifasicoantesde1996" else "trifasicodespuesde1996"
                    }
                } else if (vp <= 35000) {
                    if (fase == 1) {
                        if (ano <= 1996) "monofasicoantesde1996serie35" else "monofasicodespuesde1996serie35"
                    } else {
                        if (ano < 1996) "trifasicoantesde1996serie35" else "trifasicodespuesde1996serie46"
                    }
                } else {
                    "trifasicodespuesde1996serie46"
                }
            }
            else -> if (fase == 1) "monofasiconuevo" else "trifasiconuevo"
        }
    }

    /**
     * Calcula los Valores Garantizados por Norma NTC (Io%, Po [W], Pcu85 [W], Uz%)
     * según la potencia kVA, Fase (1F / 3F) y tipo de servicio (Nuevo vs Reparado).
     */
    fun calcularValoresGarantizadosNtc(
        kva: BigDecimal,
        fase: Int,
        servicio: String,
        tablaNorma: String
    ): ValoresGarantizados {
        val kvaD = kva.toDouble()
        val esNuevo = servicio.uppercase().let { it == "NUEVO" || it == "FABRICACION" || it == "RECONSTRUIDO" }
        val factorReparado = if (esNuevo) BigDecimal.ONE else BigDecimal("1.10") // +10% tolerancia en reparados NTC

        val (ioBase, poBase, pcuBase, uzBase) = if (fase == 1) {
            when {
                kvaD <= 5.0 -> listOf("2.5", "30", "105", "3.0")
                kvaD <= 10.0 -> listOf("2.2", "48", "175", "3.0")
                kvaD <= 15.0 -> listOf("2.0", "68", "245", "3.0")
                kvaD <= 25.0 -> listOf("1.8", "100", "370", "3.0")
                kvaD <= 37.5 -> listOf("1.7", "135", "510", "3.0")
                kvaD <= 50.0 -> listOf("1.6", "170", "640", "3.0")
                kvaD <= 75.0 -> listOf("1.5", "235", "880", "3.5")
                else -> listOf("1.4", "310", "1150", "3.5")
            }
        } else {
            when {
                kvaD <= 15.0 -> listOf("2.4", "85", "310", "3.0")
                kvaD <= 30.0 -> listOf("2.1", "145", "530", "3.0")
                kvaD <= 45.0 -> listOf("1.9", "195", "730", "3.5")
                kvaD <= 75.0 -> listOf("1.7", "295", "1100", "3.5")
                kvaD <= 112.5 -> listOf("1.6", "410", "1520", "4.0")
                kvaD <= 150.0 -> listOf("1.5", "510", "1920", "4.0")
                else -> listOf("1.4", "720", "2680", "4.5")
            }
        }

        return ValoresGarantizados(
            tablaNorma = tablaNorma,
            kvaReferencia = kva,
            ioGarantizado = round(BigDecimal(ioBase).multiply(factorReparado, MC), 2),
            poGarantizado = round(BigDecimal(poBase).multiply(factorReparado, MC), 1),
            pcuGarantizado = round(BigDecimal(pcuBase).multiply(factorReparado, MC), 1),
            uzGarantizado = BigDecimal(uzBase)
        )
    }

    /**
     * Ejecuta el cálculo integral del Protocolo con precisión [MathContext.DECIMAL128].
     */
    fun calcularProtocoloCompleto(input: ProtocoloCalculationInput): ProtocoloCalculationResult {
        val (tensionSerie, nbaBil) = calcularTensionSerieYNba(input.voltajePrimario, input.voltajeSecundario)
        val (grupoConexion, polaridad) = calcularConexionYPolaridad(input.fase, input.voltajePrimario)

        val tensionPruebaBt = input.voltajeSecundario * 2
        val tiempoPruebaSeg = if (input.frecuenciaHz > BigDecimal.ZERO) {
            BigDecimal("7200").divide(input.frecuenciaHz, 0, RoundingMode.DOWN).toInt()
        } else 0

        // 1. Corrientes nominales I1 e I2
        val i1 = calcularCorrienteNominal(input.kva, input.voltajePrimario, input.fase)
        val i2 = calcularCorrienteNominal(input.kva, input.voltajeSecundario, input.fase)

        // 2. Promedio de corriente de vacío I% = (I_prom / I2) * 100
        val iPromedioAmp = if (input.fase == 1) {
            input.iU
        } else {
            input.iU.add(input.iV, MC).add(input.iW, MC).divide(THREE, MC)
        }
        val promedioCorrienteVacioPorc = if (i2 > BigDecimal.ZERO) {
            round(iPromedioAmp.divide(i2, MC).multiply(HUNDRED, MC), 2)
        } else {
            BigDecimal.ZERO.setScale(2)
        }

        // 3. Promedio de resistencias de devanados AT (Ohmios) y BT (miliOhmios)
        val promResAltaExacta = if (input.fase == 1) {
            input.resUV
        } else {
            input.resUV.add(input.resVW, MC).add(input.resWU, MC).divide(THREE, MC)
        }
        val promResBajaExacta = if (input.fase == 1) {
            input.resXY
        } else {
            input.resXY.add(input.resYZ, MC).add(input.resZX, MC).divide(THREE, MC)
        }
        val promResAlta = round(promResAltaExacta, 2)
        val promResBaja = round(promResBajaExacta, 2)

        // 4. Constante Kc y Factor K de corrección de temperatura
        val kc = calcularKc(input.materialAlta, input.materialBaja)
        val kFactor = calcularFactorK(kc, input.temperaturaEnsayoC, input.refrigeracion, input.claseAislamiento)

        // 5. Pérdidas I²R a temperatura ambiente y a 85°C
        // I²R_base = (I1² * R_alta) + (I2² * (R_baja / 1000))
        // En trifásico se multiplica por 1.5
        val i1Sq = i1.multiply(i1, MC)
        val i2Sq = i2.multiply(i2, MC)
        val rBajaOhm = promResBaja.divide(THOUSAND, MC)
        val i2rBase = i1Sq.multiply(promResAlta, MC).add(i2Sq.multiply(rBajaOhm, MC), MC)
        val i2rExacta = if (input.fase == 1) i2rBase else i2rBase.multiply(ONE_POINT_FIVE, MC)
        val i2r85Exacta = i2rExacta.multiply(kFactor, MC)

        val i2rAmbiente = round(i2rExacta, 2)
        val i2r85 = round(i2r85Exacta, 1)

        // 6. Pérdidas en el cobre corregidas a 85°C: Pcu85 = ((Pcu_medido - I²R) / K) + I²R85
        val pcu85Exacta = if (kFactor > BigDecimal.ZERO) {
            input.pcuMedidoW.subtract(i2rExacta, MC).divide(kFactor, MC).add(i2r85Exacta, MC)
        } else {
            input.pcuMedidoW
        }
        val pcu85 = round(pcu85Exacta, 1)

        // 7. Resistencia porcentual R% y R85%, Impedancia Z%, Reactancia X% e Impedancia Z85%
        // R = Pcu_medido / (10 * kVA)
        val denom10Kva = TEN.multiply(input.kva, MC)
        val rPorcExacta = if (denom10Kva > BigDecimal.ZERO) {
            input.pcuMedidoW.divide(denom10Kva, MC)
        } else BigDecimal.ZERO
        val r85PorcExacta = rPorcExacta.multiply(kFactor, MC)

        // Z% = (Vcc / Vp) * 100
        val vpDecimal = BigDecimal(input.voltajePrimario.coerceAtLeast(1))
        val zPorcExacta = if (input.voltajePrimario > 0) {
            input.vccMedidoV.divide(vpDecimal, MC).multiply(HUNDRED, MC)
        } else BigDecimal.ZERO

        // X% = sqrt(max(0, Z² - R²))
        val zSq = zPorcExacta.multiply(zPorcExacta, MC)
        val rSq = rPorcExacta.multiply(rPorcExacta, MC)
        val diffZR = zSq.subtract(rSq, MC)
        val xPorcExacta = if (diffZR > BigDecimal.ZERO) diffZR.sqrt(MC) else BigDecimal.ZERO

        // Z85% = sqrt(R85² + X²)
        val r85Sq = r85PorcExacta.multiply(r85PorcExacta, MC)
        val xSq = xPorcExacta.multiply(xPorcExacta, MC)
        val z85PorcExacta = r85Sq.add(xSq, MC).sqrt(MC)

        // 8. Regulación REG% = sqrt(R85² + X² + 200*R85*0.8 + 200*X*0.6 + 10000) - 100
        val termR = TWO_HUNDRED.multiply(r85PorcExacta, MC).multiply(COS_PHI, MC)
        val termX = TWO_HUNDRED.multiply(xPorcExacta, MC).multiply(SIN_PHI, MC)
        val radicandoReg = r85Sq.add(xSq, MC).add(termR, MC).add(termX, MC).add(TEN_THOUSAND, MC)
        val regExacta = if (radicandoReg > BigDecimal.ZERO) {
            radicandoReg.sqrt(MC).subtract(HUNDRED, MC)
        } else BigDecimal.ZERO

        // 9. Eficiencia EF% (al factor de potencia 0.8 o norma nuevos)
        // Fórmula general TRAFOFLOW: (0.8 * kVA * 100000) / (0.8 * kVA * 1000 + Po + Pcu85)
        val potenciaUtilW = COS_PHI.multiply(input.kva, MC).multiply(THOUSAND, MC)
        val potenciaTotalW = potenciaUtilW.add(input.poMedidoW, MC).add(pcu85, MC)
        val efExacta = if (potenciaTotalW > BigDecimal.ZERO) {
            potenciaUtilW.multiply(HUNDRED, MC).divide(potenciaTotalW, MC)
        } else BigDecimal.ZERO

        val posiciones = calcularTablaConmutador(
            voltajePrimario = input.voltajePrimario,
            voltajeSecundario = input.voltajeSecundario,
            fase = input.fase,
            posicionNominal = input.posicionConmutadorNominal,
            mediciones = input.medicionesConmutador
        )

        val dimensiones = sugerirDimensionesTanque(
            kva = input.kva,
            fase = input.fase,
            nombreCliente = input.nombreCliente
        )

        val tablaNorma = resolverTablaNormativa(
            servicio = input.servicio,
            fase = input.fase,
            vp = input.voltajePrimario,
            ano = 2026,
            esSeco = input.refrigeracion.esSeco,
            nombreCliente = input.nombreCliente
        )

        val garantizados = calcularValoresGarantizadosNtc(
            kva = input.kva,
            fase = input.fase,
            servicio = input.servicio,
            tablaNorma = tablaNorma
        )

        return ProtocoloCalculationResult(
            tensionSerie = tensionSerie,
            nbaBil = nbaBil,
            grupoConexion = grupoConexion,
            polaridad = polaridad,
            tensionPruebaBtKv = tensionPruebaBt,
            tiempoPruebaSegundos = tiempoPruebaSeg,
            i1PrimariaAmp = i1,
            i2SecundariaAmp = i2,
            promedioCorrienteVacioPorc = promedioCorrienteVacioPorc,
            promedioResistenciaAltaOhm = promResAlta,
            promedioResistenciaBajaMOhm = promResBaja,
            constanteKc = kc,
            factorCorreccionTempK = round(kFactor, 4),
            perdidasI2rAmbienteW = i2rAmbiente,
            perdidasI2r85W = i2r85,
            perdidasPcu85W = pcu85,
            resistenciaPorcR = round(rPorcExacta, 3),
            resistenciaPorcR85 = round(r85PorcExacta, 3),
            impedanciaPorcZ = round(zPorcExacta, 3),
            reactanciaPorcX = round(xPorcExacta, 3),
            impedanciaPorcZ85 = round(z85PorcExacta, 2),
            regulacionPorcReg = round(regExacta, 2),
            eficienciaPorcEf = round(efExacta, 2),
            posicionesConmutador = posiciones,
            dimensionesSugeridas = dimensiones,
            valoresGarantizados = garantizados
        )
    }
}
