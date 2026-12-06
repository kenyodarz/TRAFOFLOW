package com.trafoflow.core.utils

import com.trafoflow.domain.model.MaterialConductor
import com.trafoflow.domain.model.ProtocoloCalculationInput
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ElectricalFormulasTest {

    @Test
    fun `calcularCorrienteNominal monofasico y trifasico con precision BigDecimal`() {
        // Monofásico 15 kVA, 13200 V -> 15000 / 13200 = 1.1363636... -> 1.14 A
        val i1Mono = ElectricalFormulas.calcularCorrienteNominal(BigDecimal("15"), 13200, 1)
        assertEquals(BigDecimal("1.14"), i1Mono)

        // Monofásico 15 kVA, 240 V -> 15000 / 240 = 62.50 A
        val i2Mono = ElectricalFormulas.calcularCorrienteNominal(BigDecimal("15"), 240, 1)
        assertEquals(BigDecimal("62.50"), i2Mono)

        // Trifásico 75 kVA, 13200 V -> (75000 / sqrt(3)) / 13200 = 3.280399... -> 3.28 A
        val i1Tri = ElectricalFormulas.calcularCorrienteNominal(BigDecimal("75"), 13200, 3)
        assertEquals(BigDecimal("3.28"), i1Tri)
    }

    @Test
    fun `calcularRelacionNominal y posiciones de conmutador con tolerancia 0_5 porciento`() {
        // Monofásico 13200 / 240 -> Rn = 55.000
        val rnMono = ElectricalFormulas.calcularRelacionNominal(BigDecimal("13200"), BigDecimal("240"), 1)
        assertEquals(BigDecimal("55.000"), rnMono)

        val taps = ElectricalFormulas.calcularTablaConmutador(
            voltajePrimario = 13200,
            voltajeSecundario = 240,
            fase = 1,
            posicionNominal = 2,
            mediciones = emptyList()
        )
        assertEquals(5, taps.size)
        val nominalTap = taps[1] // Posición 2
        assertEquals(BigDecimal("13200"), nominalTap.tensionNominalPrimaria)
        assertEquals(BigDecimal("55.000"), nominalTap.rnTeorica)
        assertEquals(BigDecimal("54.725"), nominalTap.rnMinima)
        assertEquals(BigDecimal("55.275"), nominalTap.rnMaxima)
        assertTrue(nominalTap.cumpleU)
    }

    @Test
    fun `calcularProtocoloCompleto calcula perdidas impedancia regulacion y eficiencia sin errores de punto flotante`() {
        val input = ProtocoloCalculationInput(
            kva = BigDecimal("15"),
            fase = 1,
            voltajePrimario = 13200,
            voltajeSecundario = 240,
            temperaturaEnsayoC = BigDecimal("30.0"),
            materialAlta = MaterialConductor.COBRE,
            materialBaja = MaterialConductor.COBRE,
            resUV = BigDecimal("28.50"),
            resXY = BigDecimal("12.40"),
            iU = BigDecimal("0.85"),
            poMedidoW = BigDecimal("65.0"),
            pcuMedidoW = BigDecimal("235.0"),
            vccMedidoV = BigDecimal("396.0")
        )

        val res = ElectricalFormulas.calcularProtocoloCompleto(input)

        assertEquals("15/1.2", res.tensionSerie)
        assertEquals("95/30", res.nbaBil)
        assertEquals("Ii0", res.grupoConexion)
        assertEquals("SUSTRACTIVA", res.polaridad)
        assertEquals(BigDecimal("234.5"), res.constanteKc)
        // Factor K = (234.5 + 85) / (234.5 + 30) = 319.5 / 264.5 = 1.2079395... -> 1.2079
        assertEquals(BigDecimal("1.2079"), res.factorCorreccionTempK)
        // Z% = (396 / 13200) * 100 = 3.000%
        assertEquals(BigDecimal("3.000"), res.impedanciaPorcZ)
        assertTrue(res.impedanciaPorcZ85 > BigDecimal("3.00"))
        assertTrue(res.eficienciaPorcEf > BigDecimal("97.00"))
    }
}
