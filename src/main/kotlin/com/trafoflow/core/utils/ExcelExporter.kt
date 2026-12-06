package com.trafoflow.core.utils

import com.trafoflow.domain.model.TrafoFlowConstants
import com.trafoflow.domain.model.ControlTotalItem
import com.trafoflow.domain.model.TransformadorRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Utilidad para interoperabilidad con Excel:
 * 1. Pegar bloques de filas copiados desde Excel (TSV en portapapeles).
 * 2. Exportar la tabla de entrada de transformadores o el reporte de Consumo de Aceite a .xlsx con Apache POI 6.0.0.
 */
object ExcelExporter {

    /**
     * Lee el texto del portapapeles del sistema (formato tabulado de Excel) y construye filas TransformadorRow.
     * Soporta pegar desde columnas: [N° Empresa, N° Serie, Marca, KVA, Fase, Tensión, Año, Peso, Aceite, Observación, Servicio, Tipo]
     * o formato corto [N° Serie, Marca, KVA, Fase, Tensión].
     */
    fun parseClipboardRows(startIndex: Int): List<TransformadorRow> {
        val clipboard = Toolkit.getDefaultToolkit().systemClipboard
        if (!clipboard.isDataFlavorAvailable(DataFlavor.stringFlavor)) return emptyList()

        val rawText = runCatching {
            clipboard.getData(DataFlavor.stringFlavor) as? String
        }.getOrNull().orEmpty()

        if (rawText.isBlank()) return emptyList()

        return rawText
            .lines()
            .map { it.trimEnd('\r') }
            .filter { it.isNotBlank() }
            .mapIndexed { idx, line ->
                val cols = line.split('\t').map { it.trim() }
                if (cols.size >= 8) {
                    TransformadorRow(
                        item = startIndex + idx,
                        numeroEmpresa = cols.getOrNull(0).orEmpty(),
                        numeroSerie = cols.getOrNull(1).orEmpty(),
                        marca = cols.getOrNull(2).orEmpty().uppercase(),
                        kvaEntrada = cols.getOrNull(3)?.replace(",", ".")?.toDoubleOrNull() ?: 0.0,
                        fase = cols.getOrNull(4)?.toIntOrNull() ?: 1,
                        tension = cols.getOrNull(5)?.ifBlank { "13200/240/120" } ?: "13200/240/120",
                        ano = cols.getOrNull(6)?.toIntOrNull() ?: 2026,
                        peso = cols.getOrNull(7)?.toIntOrNull() ?: 0,
                        aceite = cols.getOrNull(8)?.toIntOrNull() ?: 0,
                        observacionEntrada = cols.getOrNull(9).orEmpty(),
                        servicio = cols.getOrNull(10)?.uppercase()?.takeIf { it in TrafoFlowConstants.SERVICIOS }
                            ?: TrafoFlowConstants.SERVICIOS.first(),
                        tipoTrafo = cols.getOrNull(11)?.uppercase()?.takeIf { it in TrafoFlowConstants.TIPOS_TRAFO }
                            ?: TrafoFlowConstants.TIPOS_TRAFO.first()
                    )
                } else {
                    TransformadorRow(
                        item = startIndex + idx,
                        numeroSerie = cols.getOrNull(0).orEmpty(),
                        marca = cols.getOrNull(1).orEmpty().uppercase(),
                        kvaEntrada = cols.getOrNull(2)?.replace(",", ".")?.toDoubleOrNull() ?: 0.0,
                        fase = cols.getOrNull(3)?.toIntOrNull() ?: 1,
                        tension = cols.getOrNull(4)?.ifBlank { "13200/240/120" } ?: "13200/240/120"
                    )
                }
            }
    }

    /**
     * Exporta la tabla de transformadores del lote a un archivo .xlsx y lo abre automáticamente.
     */
    suspend fun exportTransformadoresToExcel(
        nombreLote: String,
        nombreCliente: String,
        rows: List<TransformadorRow>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = nombreLote.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "LOTE" }
            val tempFile = File.createTempFile("ENTRADA_TRAFOS_${safeName}_", ".xlsx")

            XSSFWorkbook().use { workbook ->
                val sheet = workbook.createSheet("Entrada Transformadores")

                val headerInfo = sheet.createRow(0)
                headerInfo.createCell(0).setCellValue("CLIENTE: $nombreCliente")
                headerInfo.createCell(3).setCellValue("LOTE: $nombreLote")

                val headers = listOf(
                    "ITEM", "REMISION", "N° EMPRESA", "N° SERIE", "MARCA", "KVA", "FASE",
                    "TENSION", "A.T", "B.T", "H.A", "H.B", "INT", "EXT", "HERRAJE",
                    "AÑO", "PESO (KG)", "ACEITE (L)", "ACEITE (GAL)", "SERVICIO", "TIPO", "OBSERVACION"
                )

                val headerRow = sheet.createRow(2)
                headers.forEachIndexed { colIdx, title ->
                    headerRow.createCell(colIdx).setCellValue(title)
                }

                rows.forEachIndexed { idx, r ->
                    val excelRow = sheet.createRow(idx + 3)
                    val galones = BigDecimal(r.aceite / 3.785).setScale(1, RoundingMode.HALF_EVEN).toDouble()

                    excelRow.createCell(0).setCellValue(r.item.toDouble())
                    excelRow.createCell(1).setCellValue(r.numeroRemision)
                    excelRow.createCell(2).setCellValue(r.numeroEmpresa)
                    excelRow.createCell(3).setCellValue(r.numeroSerie)
                    excelRow.createCell(4).setCellValue(r.marca)
                    excelRow.createCell(5).setCellValue(r.kvaEntrada)
                    excelRow.createCell(6).setCellValue(r.fase.toDouble())
                    excelRow.createCell(7).setCellValue(r.tension)
                    excelRow.createCell(8).setCellValue(r.aat)
                    excelRow.createCell(9).setCellValue(r.abt)
                    excelRow.createCell(10).setCellValue(r.hat)
                    excelRow.createCell(11).setCellValue(r.hbt)
                    excelRow.createCell(12).setCellValue(if (r.ci) "SI" else "NO")
                    excelRow.createCell(13).setCellValue(if (r.ce) "SI" else "NO")
                    excelRow.createCell(14).setCellValue(r.herraje)
                    excelRow.createCell(15).setCellValue(r.ano.toDouble())
                    excelRow.createCell(16).setCellValue(r.peso.toDouble())
                    excelRow.createCell(17).setCellValue(r.aceite.toDouble())
                    excelRow.createCell(18).setCellValue(galones)
                    excelRow.createCell(19).setCellValue(r.servicio)
                    excelRow.createCell(20).setCellValue(r.tipoTrafo)
                    excelRow.createCell(21).setCellValue(r.observacionEntrada)
                }

                FileOutputStream(tempFile).use { out ->
                    workbook.write(out)
                }
            }

            runCatching {
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(tempFile)
                }
            }
            tempFile
        }
    }

    /**
     * Exporta la sabana general de Control Total de Planta a un archivo .xlsx y lo abre.
     */
    suspend fun exportControlTotalToExcel(items: List<ControlTotalItem>): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val tempFile = File.createTempFile("CONTROL_TOTAL_TRAFOFLOW_", ".xlsx")
                XSSFWorkbook().use { workbook ->
                    val sheet = workbook.createSheet("Control Total")
                    val headers = listOf(
                        "ID ENTRADA", "CLIENTE", "LOTE", "SERIE", "N° EMPRESA", "FASE", "MARCA",
                        "KVA ENT", "KVA SAL", "TENSIÓN ENT", "TENSIÓN SAL", "SERV ENT", "SERV SAL",
                        "ESTADO", "REMISIÓN", "DESPACHO", "RECEPCIÓN", "CIUDAD", "CONTRATO", "O.P.", "CENTRO DE COSTOS"
                    )
                    val headerRow = sheet.createRow(0)
                    headers.forEachIndexed { idx, title ->
                        headerRow.createCell(idx).setCellValue(title)
                    }

                    items.forEachIndexed { rowIdx, item ->
                        val row = sheet.createRow(rowIdx + 1)
                        row.createCell(0).setCellValue(item.idEntrada.toDouble())
                        row.createCell(1).setCellValue(item.nombreCliente)
                        row.createCell(2).setCellValue(item.lote)
                        row.createCell(3).setCellValue(item.numeroSerie)
                        row.createCell(4).setCellValue(item.numeroEmpresa)
                        row.createCell(5).setCellValue(item.fase.toDouble())
                        row.createCell(6).setCellValue(item.marca)
                        row.createCell(7).setCellValue(item.kvaEntrada)
                        row.createCell(8).setCellValue(item.kvaSalida)
                        row.createCell(9).setCellValue(item.tensionEntrada)
                        row.createCell(10).setCellValue(item.tensionSalida)
                        row.createCell(11).setCellValue(item.servicioEntrada)
                        row.createCell(12).setCellValue(item.servicioSalida)
                        row.createCell(13).setCellValue(item.estado)
                        row.createCell(14).setCellValue(item.numeroRemision)
                        row.createCell(15).setCellValue(item.noDespacho)
                        row.createCell(16).setCellValue(item.fechaRecepcion?.toString().orEmpty())
                        row.createCell(17).setCellValue(item.nombreCiudad)
                        row.createCell(18).setCellValue(item.contrato)
                        row.createCell(19).setCellValue(item.op)
                        row.createCell(20).setCellValue(item.centroDeCostos)
                    }

                    FileOutputStream(tempFile).use { out ->
                        workbook.write(out)
                    }
                }
                runCatching {
                    if (Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().open(tempFile)
                    }
                }
                tempFile
            }
        }
}
