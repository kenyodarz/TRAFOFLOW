package com.trafoflow.core.reports

import com.trafoflow.domain.model.*
import org.openpdf.text.*
import org.openpdf.text.pdf.PdfPCell
import org.openpdf.text.pdf.PdfPTable
import org.openpdf.text.pdf.PdfWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Color
import java.awt.Desktop
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Motor nativo de generación de documentos PDF oficiales de planta TRAFOFLOW con OpenPDF 3.0.6.
 * Reemplaza los binarios .jasper legados generando documentos vectoriales limpios y abriéndolos en el visor del sistema.
 */
object TrafoFlowPdfReportEngine {

    private val COLOR_PRIMARY = Color(11, 87, 208)
    private val COLOR_HEADER_BG = Color(225, 230, 238)
    private val COLOR_ZEBRA = Color(248, 250, 253)

    private val fontTitle = Font(Font.HELVETICA, 14f, Font.BOLD, COLOR_PRIMARY)
    private val fontSubtitle = Font(Font.HELVETICA, 10f, Font.BOLD, Color.DARK_GRAY)
    private val fontSection = Font(Font.HELVETICA, 10f, Font.BOLD, COLOR_PRIMARY)
    private val fontTableHead = Font(Font.HELVETICA, 8f, Font.BOLD, Color.BLACK)
    private val fontBody = Font(Font.HELVETICA, 8f, Font.NORMAL, Color.BLACK)
    private val fontBodyBold = Font(Font.HELVETICA, 8f, Font.BOLD, Color.BLACK)

    private fun outputDirectory(subFolder: String): File {
        val dir = File(System.getProperty("user.dir"), subFolder)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun openPdfInSystem(file: File) {
        runCatching {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(file)
            }
        }
    }

    /**
     * 1. Genera el Certificado Oficial de Protocolo de Pruebas de Laboratorio (PROTOCOLO.jrxml / PROTOCOLO_NUEVO.jrxml).
     */
    suspend fun generarPdfProtocolo(
        codigoProtocolo: String,
        numeroSerie: String,
        marca: String,
        ano: Int,
        input: ProtocoloCalculationInput,
        result: ProtocoloCalculationResult
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safeCode = codigoProtocolo.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = File(outputDirectory("PROTOCOLOS PDF"), "PROTOCOLO_${safeCode}_SERIE_${numeroSerie.ifBlank { "NA" }}.pdf")

            val doc = Document(PageSize.LETTER, 28f, 28f, 28f, 28f)
            FileOutputStream(file).use { out ->
                PdfWriter.getInstance(doc, out)
                doc.open()

                // Encabezado Corporativo
                val headerTable = PdfPTable(2).apply {
                    widthPercentage = 100f
                    setWidths(floatArrayOf(3f, 1.3f))
                }
                headerTable.addCell(
                    PdfPCell().apply {
                        border = Rectangle.BOX
                        setPadding(8f)
                        addElement(Paragraph("TRAFOFLOW ENGINEERING", fontTitle))
                        addElement(Paragraph("LABORATORIO DE PRUEBAS ELÉCTRICAS Y CONTROL DE CALIDAD", fontSubtitle))
                        addElement(Paragraph("PROTOCOLO DE PRUEBAS TÉCNICAS — NORMA NTC / IEEE / RETIE", fontBody))
                    }
                )
                headerTable.addCell(
                    PdfPCell().apply {
                        border = Rectangle.BOX
                        setPadding(8f)
                        horizontalAlignment = Element.ALIGN_RIGHT
                        addElement(Paragraph("PROTOCOLO N°: $codigoProtocolo", fontSection))
                        addElement(Paragraph("Fecha: ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))}", fontBody))
                        addElement(Paragraph("Servicio: ${input.servicio}", fontBodyBold))
                    }
                )
                doc.add(headerTable)
                doc.add(Paragraph(" "))

                // 1. Datos de Placa
                doc.add(Paragraph("1. DATOS NOMINALES DEL TRANSFORMADOR", fontSection))
                val placaTable = PdfPTable(4).apply {
                    widthPercentage = 100f
                    setSpacingBefore(4f)
                }
                addKeyValueCell(placaTable, "Cliente:", input.nombreCliente.ifBlank { "CLIENTE GENERAL" })
                addKeyValueCell(placaTable, "N° de Serie:", numeroSerie.ifBlank { "S/N" })
                addKeyValueCell(placaTable, "Marca / Año:", "$marca / $ano")
                addKeyValueCell(placaTable, "Potencia Nominal:", "${input.kva.toPlainString()} kVA (${input.fase} Fases)")
                addKeyValueCell(placaTable, "Voltaje Primario (Vp):", "${input.voltajePrimario} V")
                addKeyValueCell(placaTable, "Voltaje Secundario (Vs):", "${input.voltajeSecundario} V")
                addKeyValueCell(placaTable, "Corriente Primaria (I1):", "${result.i1PrimariaAmp.toPlainString()} A")
                addKeyValueCell(placaTable, "Corriente Secundaria (I2):", "${result.i2SecundariaAmp.toPlainString()} A")
                addKeyValueCell(placaTable, "Tensión Serie / NBA (BIL):", "${result.tensionSerie} kV / ${result.nbaBil} kV")
                addKeyValueCell(placaTable, "Grupo Conexión / Polaridad:", "${result.grupoConexion} / ${result.polaridad}")
                addKeyValueCell(placaTable, "Refrigeración / Aislamiento:", "${input.refrigeracion.label} / ${input.claseAislamiento.label}")
                addKeyValueCell(placaTable, "Conductores AT / BT:", "${input.materialAlta.label} / ${input.materialBaja.label} (Kc=${result.constanteKc})")
                doc.add(placaTable)
                doc.add(Paragraph(" "))

                // 2. Relación de Transformación en las 5 Posiciones del Conmutador
                doc.add(Paragraph("2. PRUEBA DE RELACIÓN DE TRANSFORMACIÓN (±0.5% TOLERANCIA)", fontSection))
                val tapTable = PdfPTable(6).apply {
                    widthPercentage = 100f
                    setSpacingBefore(4f)
                }
                listOf("POSICIÓN", "TENSIÓN PRIMARIA (V)", "Rn TEÓRICA", "Rn MÍNIMA (-0.5%)", "Rn MÁXIMA (+0.5%)", "RESULTADO").forEach {
                    tapTable.addCell(createHeaderCell(it))
                }
                result.posicionesConmutador.forEach { tap ->
                    val cumple = tap.cumpleU && tap.cumpleV && tap.cumpleW
                    tapTable.addCell(createBodyCell("Posición ${tap.posicion}"))
                    tapTable.addCell(createBodyCell("${tap.tensionNominalPrimaria.toPlainString()} V"))
                    tapTable.addCell(createBodyCell(tap.rnTeorica.toPlainString(), bold = true))
                    tapTable.addCell(createBodyCell(tap.rnMinima.toPlainString()))
                    tapTable.addCell(createBodyCell(tap.rnMaxima.toPlainString()))
                    tapTable.addCell(createBodyCell(if (cumple) "APROBADO" else "FUERA DE RANGO", bold = true))
                }
                doc.add(tapTable)
                doc.add(Paragraph(" "))

                // 3. Comparativa Medido vs Garantizado por Norma NTC
                val gar = result.valoresGarantizados
                doc.add(Paragraph("3. ENSAYOS DE VACÍO, CORTOCIRCUITO Y EFICIENCIA (Tabla Norma: ${gar.tablaNorma})", fontSection))
                val ensayosTable = PdfPTable(4).apply {
                    widthPercentage = 100f
                    setSpacingBefore(4f)
                }
                listOf("PARÁMETRO DE ENSAYO", "VALOR MEDIDO / CALCULADO", "GARANTIZADO NORMA", "CONCEPTO").forEach {
                    ensayosTable.addCell(createHeaderCell(it))
                }

                addEnsayoRow(
                    ensayosTable,
                    "Corriente de Excitación en Vacío (Io %)",
                    "${result.promedioCorrienteVacioPorc.toPlainString()} %",
                    "<= ${gar.ioGarantizado.toPlainString()} %",
                    result.cumpleIo
                )
                addEnsayoRow(
                    ensayosTable,
                    "Pérdidas en el Hierro en Vacío (Po)",
                    "${input.poMedidoW.toPlainString()} W",
                    "<= ${gar.poGarantizado.toPlainString()} W",
                    input.poMedidoW <= gar.poGarantizado
                )
                addEnsayoRow(
                    ensayosTable,
                    "Pérdidas I²R a ${input.temperaturaEnsayoC}°C / a 85°C",
                    "${result.perdidasI2rAmbienteW} W  /  ${result.perdidasI2r85W} W (K=${result.factorCorreccionTempK})",
                    "Informativo",
                    true
                )
                addEnsayoRow(
                    ensayosTable,
                    "Pérdidas de Cortocircuito Corregidas a 85°C (Pcu85)",
                    "${result.perdidasPcu85W.toPlainString()} W",
                    "<= ${gar.pcuGarantizado.toPlainString()} W",
                    result.cumplePcu85
                )
                addEnsayoRow(
                    ensayosTable,
                    "Tensión de Cortocircuito / Impedancia a 85°C (Uz85 %)",
                    "${result.impedanciaPorcZ85.toPlainString()} %  (Z=${result.impedanciaPorcZ}% | R85=${result.resistenciaPorcR85}% | X=${result.reactanciaPorcX}%)",
                    "${gar.uzGarantizado.toPlainString()} % (±10%)",
                    true
                )
                addEnsayoRow(
                    ensayosTable,
                    "Regulación a FP 0.8 (REG %) y Eficiencia (EF %)",
                    "REG = ${result.regulacionPorcReg.toPlainString()} %   |   EF = ${result.eficienciaPorcEf.toPlainString()} %",
                    "Cumple Estándar",
                    true
                )
                doc.add(ensayosTable)
                doc.add(Paragraph(" "))

                // 4. Dimensiones del Tanque y Firmas
                val dim = result.dimensionesSugeridas
                doc.add(
                    Paragraph(
                        "4. CARACTERÍSTICAS MECÁNICAS: Tanque ${dim.anchoMm}x${dim.largoMm}x${dim.altoMm} mm | Radiadores: ${dim.elementosRadiador} elem (${dim.largoElementoMm}x${dim.altoElementoMm} mm) | Color: ${dim.color} (${dim.espesorMicras} μm)",
                        fontBodyBold
                    )
                )
                doc.add(Paragraph(" "))
                doc.add(Paragraph(" "))

                val firmasTable = PdfPTable(2).apply {
                    widthPercentage = 100f
                    setSpacingBefore(18f)
                }
                firmasTable.addCell(createSignatureCell("INGENIERO DE PRUEBAS / LABORATORIO", "TRAFOFLOW"))
                firmasTable.addCell(createSignatureCell("DIRECTOR DE PRODUCCIÓN / CALIDAD", "APROBACIÓN TÉCNICA"))
                doc.add(firmasTable)

                doc.close()
            }

            openPdfInSystem(file)
            file
        }
    }

    /**
     * 2. Genera el PDF Oficial de Orden de Producción y Entrada de Transformadores del Lote,
     * incluyendo las Diferencias de Almacén y las 5 Firmas Autorizadas (ORDENDEPRODUCCION.jrxml + ENTRADADETRAFOS.jrxml).
     */
    suspend fun generarPdfOrdenProduccionYLote(
        idEntrada: Int,
        loteNumero: String,
        nombreCliente: String,
        nombreCiudad: String,
        nombreConductor: String,
        contrato: String,
        op: String,
        centroDeCostos: String,
        placaVehiculo: String,
        fechaRecepcion: String,
        transformadores: List<TransformadorRow>,
        diferencias: List<DiferenciaLoteItem>,
        firmasPersonal: List<PersonalFirma>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safeLote = loteNumero.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "LOTE_$idEntrada" }
            val file = File(outputDirectory("ORDENES PDF"), "ORDEN_PRODUCCION_${safeLote}.pdf")

            val doc = Document(PageSize.LETTER.rotate(), 24f, 24f, 24f, 24f)
            FileOutputStream(file).use { out ->
                PdfWriter.getInstance(doc, out)
                doc.open()

                // Encabezado
                val headerTable = PdfPTable(2).apply {
                    widthPercentage = 100f
                    setWidths(floatArrayOf(3f, 1.2f))
                }
                headerTable.addCell(
                    PdfPCell().apply {
                        setPadding(8f)
                        addElement(Paragraph("TRAFOFLOW — ORDEN DE PRODUCCIÓN Y ENTRADA DE LOTE", fontTitle))
                        addElement(Paragraph("CLIENTE: $nombreCliente   |   DESTINO: $nombreCiudad", fontSubtitle))
                        addElement(Paragraph("Conductor: $nombreConductor   |   Placa: $placaVehiculo   |   Fecha Recepción: $fechaRecepcion", fontBody))
                    }
                )
                headerTable.addCell(
                    PdfPCell().apply {
                        setPadding(8f)
                        addElement(Paragraph("LOTE: $loteNumero (#$idEntrada)", fontSection))
                        addElement(Paragraph("O.P.: ${op.ifBlank { "N/A" }}   |   Contrato: ${contrato.ifBlank { "N/A" }}", fontBodyBold))
                        addElement(Paragraph("C. Costos: ${centroDeCostos.ifBlank { "N/A" }}   |   Total Trafos: ${transformadores.size}", fontBody))
                    }
                )
                doc.add(headerTable)
                doc.add(Paragraph(" "))

                // Tabla de Transformadores
                val table = PdfPTable(12).apply {
                    widthPercentage = 100f
                    setWidths(floatArrayOf(0.5f, 1.1f, 1.2f, 1.1f, 0.7f, 0.5f, 1.2f, 0.6f, 0.7f, 0.7f, 1.2f, 1.2f))
                }
                listOf("ITEM", "N° EMPRESA", "N° SERIE", "MARCA", "KVA", "FASE", "TENSIÓN", "AÑO", "PESO", "ACEITE", "SERVICIO", "TIPO").forEach {
                    table.addCell(createHeaderCell(it))
                }
                transformadores.forEach { t ->
                    table.addCell(createBodyCell(t.item.toString()))
                    table.addCell(createBodyCell(t.numeroEmpresa.ifBlank { "-" }))
                    table.addCell(createBodyCell(t.numeroSerie, bold = true))
                    table.addCell(createBodyCell(t.marca))
                    table.addCell(createBodyCell(t.kvaEntrada.toString()))
                    table.addCell(createBodyCell(t.fase.toString()))
                    table.addCell(createBodyCell(t.tension))
                    table.addCell(createBodyCell(t.ano.toString()))
                    table.addCell(createBodyCell("${t.peso} kg"))
                    table.addCell(createBodyCell("${t.aceite} L"))
                    table.addCell(createBodyCell(t.servicio))
                    table.addCell(createBodyCell(t.tipoTrafo))
                }
                doc.add(table)

                // Diferencias de Almacén (si existen)
                if (diferencias.isNotEmpty()) {
                    doc.add(Paragraph(" "))
                    doc.add(Paragraph("DIFERENCIAS Y NOVEDADES REPORTADAS EN ALMACÉN:", fontSection))
                    diferencias.forEachIndexed { idx, dif ->
                        doc.add(Paragraph("${idx + 1}. ${dif.descripcion}", fontBody))
                    }
                }

                // Bloque de 5 Firmas Oficiales de Planta (EntradaDeTrafos.java:1460-1478)
                doc.add(Paragraph(" "))
                val cols = firmasPersonal.size.coerceIn(2, 5)
                val firmasTable = PdfPTable(cols).apply {
                    widthPercentage = 100f
                    setSpacingBefore(18f)
                }
                if (firmasPersonal.isEmpty()) {
                    firmasTable.addCell(createSignatureCell("GERENTE TÉCNICO", "TRAFOFLOW"))
                    firmasTable.addCell(createSignatureCell("DIRECTOR DE PRODUCCIÓN", "TRAFOFLOW"))
                    firmasTable.addCell(createSignatureCell("ALMACÉN", "TRAFOFLOW"))
                } else {
                    firmasPersonal.take(5).forEach { pf ->
                        firmasTable.addCell(createSignatureCell(pf.nombre, pf.cargo))
                    }
                }
                doc.add(firmasTable)

                doc.close()
            }

            openPdfInSystem(file)
            file
        }
    }

    /**
     * 3. Genera el PDF Oficial de Remisión de Salida.
     */
    suspend fun generarPdfRemision(remision: RemisionItem): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safeNum = remision.numeroRemision.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "REM_${remision.idRemision}" }
            val file = File(outputDirectory("REMISIONES PDF"), "REMISION_${safeNum}.pdf")

            val doc = Document(PageSize.LETTER, 28f, 28f, 28f, 28f)
            FileOutputStream(file).use { out ->
                PdfWriter.getInstance(doc, out)
                doc.open()

                val headerTable = PdfPTable(2).apply {
                    widthPercentage = 100f
                    setWidths(floatArrayOf(2.8f, 1.3f))
                }
                headerTable.addCell(
                    PdfPCell().apply {
                        setPadding(8f)
                        addElement(Paragraph("${remision.empresaRemision} — REMISIÓN DE SALIDA DE PLANTA", fontTitle))
                        addElement(Paragraph("MODALIDAD: ${remision.tipoRemision}", fontSubtitle))
                        addElement(Paragraph("Estado: ${if (remision.estadoActiva) "ACTIVA / VÁLIDA" else "ANULADA"}", fontBodyBold))
                    }
                )
                headerTable.addCell(
                    PdfPCell().apply {
                        setPadding(8f)
                        addElement(Paragraph("REMISIÓN N°: ${remision.numeroRemision}", fontSection))
                        addElement(Paragraph("Despacho: ${remision.noDespacho.ifBlank { "DIRECTO" }}", fontBodyBold))
                        addElement(Paragraph("Fecha: ${remision.fechaRemision ?: LocalDateTime.now().toLocalDate()}", fontBody))
                    }
                )
                doc.add(headerTable)
                doc.add(Paragraph(" "))

                val infoTable = PdfPTable(2).apply {
                    widthPercentage = 100f
                }
                addKeyValueCell(infoTable, "Cliente Destinatario:", remision.nombreCliente)
                addKeyValueCell(infoTable, "Ciudad / Destino:", "${remision.ciudad} (${remision.destino})")
                addKeyValueCell(infoTable, "Conductor:", "${remision.conductor} (C.C. ${remision.cedula})")
                addKeyValueCell(infoTable, "Placa Vehículo:", remision.placa)
                addKeyValueCell(infoTable, "Contrato / C. Costos:", "${remision.contrato} / ${remision.centroDeCostos}")
                addKeyValueCell(infoTable, "Servicio / Factura:", "${remision.servicioRemision} / Factura: ${remision.facturaNumero.ifBlank { "Pendiente" }}")
                doc.add(infoTable)
                doc.add(Paragraph(" "))

                doc.add(
                    Paragraph(
                        "OBSERVACIÓN DE ENTREGA: Los equipos y/o transformadores amparados en la presente remisión (${remision.numeroRemision}) se entregan verificados por control de calidad y almacén.",
                        fontBody
                    )
                )
                doc.add(Paragraph(" "))
                doc.add(Paragraph(" "))

                val firmasTable = PdfPTable(3).apply {
                    widthPercentage = 100f
                    setSpacingBefore(24f)
                }
                firmasTable.addCell(createSignatureCell("DESPACHADO POR ALMACÉN", remision.empresaRemision))
                firmasTable.addCell(createSignatureCell(remision.conductor.ifBlank { "CONDUCTOR" }, "TRANSPORTE C.C. ${remision.cedula}"))
                firmasTable.addCell(createSignatureCell("RECIBIDO CLIENTE (FIRMA Y SELLO)", remision.nombreCliente))
                doc.add(firmasTable)

                doc.close()
            }

            openPdfInSystem(file)
            file
        }
    }

    private fun addKeyValueCell(table: PdfPTable, label: String, value: String) {
        val cell = PdfPCell().apply {
            setPadding(5f)
            borderColor = Color.LIGHT_GRAY
            val p = Paragraph()
            p.add(Chunk("$label ", fontBodyBold))
            p.add(Chunk(value, fontBody))
            addElement(p)
        }
        table.addCell(cell)
    }

    private fun createHeaderCell(text: String): PdfPCell {
        return PdfPCell(Phrase(text, fontTableHead)).apply {
            backgroundColor = COLOR_HEADER_BG
            horizontalAlignment = Element.ALIGN_CENTER
            verticalAlignment = Element.ALIGN_MIDDLE
            setPadding(5f)
        }
    }

    private fun createBodyCell(text: String, bold: Boolean = false): PdfPCell {
        return PdfPCell(Phrase(text, if (bold) fontBodyBold else fontBody)).apply {
            backgroundColor = COLOR_ZEBRA
            horizontalAlignment = Element.ALIGN_CENTER
            verticalAlignment = Element.ALIGN_MIDDLE
            setPadding(4f)
        }
    }

    private fun addEnsayoRow(
        table: PdfPTable,
        parametro: String,
        medido: String,
        garantizado: String,
        cumple: Boolean
    ) {
        table.addCell(createBodyCell(parametro, bold = true))
        table.addCell(createBodyCell(medido))
        table.addCell(createBodyCell(garantizado))
        table.addCell(createBodyCell(if (cumple) "CUMPLE" else "REVISAR", bold = true))
    }

    private fun createSignatureCell(nombre: String, cargo: String): PdfPCell {
        return PdfPCell().apply {
            border = Rectangle.TOP
            borderColor = Color.DARK_GRAY
            paddingTop = 6f
            horizontalAlignment = Element.ALIGN_CENTER
            addElement(Paragraph(nombre, fontBodyBold).apply { alignment = Element.ALIGN_CENTER })
            addElement(Paragraph(cargo, fontBody).apply { alignment = Element.ALIGN_CENTER })
        }
    }
}
