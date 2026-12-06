# Contratos Internos: Repositorios, Motor Eléctrico y Reportes (Referencia Técnica)

> **Cuadrante:** Referencia (*Información técnica exacta, neutral y exhaustiva*).  
> **Nota Arquitectónica:** TRAFOFLOW es una aplicación desktop JVM autocontenida (sin servidor HTTP REST); sus fronteras de contrato son los **Repositorios** (`com.trafoflow.data.repository`), el **Motor Matemático** (`ElectricalFormulas`) y los **Motores de Salida** (`TrafoFlowPdfReportEngine`, `ExcelExporter`, `PostgresBackupManager`).

---

## 1. Índice de Componentes y Contratos

| Componente | Paquete | Responsabilidad | Hilo / Ejecución |
| :--- | :--- | :--- | :---: |
| `DatabaseManager` | `com.trafoflow.core.database` | Pool HikariCP, auto-DDL (`SchemaUtils.create`) y siembra inicial | `Dispatchers.IO` |
| `AuthRepository` / `SessionManager` | `com.trafoflow.data.repository` | Autenticación por estación (`pc`), recordar credenciales y `StateFlow<Usuario?>` | `Dispatchers.IO` |
| `LotesRepository` | `com.trafoflow.data.repository` | CRUD transaccional de Lotes (`entrada`), Transformadores y Diferencias de Almacén | `Dispatchers.IO` |
| `ProtocolosRepository` | `com.trafoflow.data.repository` | Búsqueda por serie, historial completo y persistencia con código `A-XXXX-YY` | `Dispatchers.IO` |
| `LogisticaRepository` | `com.trafoflow.data.repository` | Despachos, asignación de trafos, emisión de Remisiones y Control Total | `Dispatchers.IO` |
| `CatalogRepository` | `com.trafoflow.data.repository` | Clientes, ciudades, conductores, marcas, herramientas, tensiones, aceites y firmas | `Dispatchers.IO` |
| `ElectricalFormulas` | `com.trafoflow.core.utils` | Cálculo integral NTC/IEEE/RETIE con `MathContext.DECIMAL128` | Puro / En memoria |
| `TrafoFlowPdfReportEngine` | `com.trafoflow.core.reports` | Generación vectorial PDF (Protocolos, Órdenes de Producción, Remisiones) | `Dispatchers.IO` |
| `ExcelExporter` | `com.trafoflow.core.utils` | Parsing de portapapeles TSV y exportación `.xlsx` (Apache POI 6.0.0) | `Dispatchers.IO` |
| `PostgresBackupManager` | `com.trafoflow.core.utils` | Detección de `pg_dump.exe` y generación de `.backup` | `Dispatchers.IO` |

---

## 2. Contrato del Motor Eléctrico (`ElectricalFormulas`)

Ubicación: [`ElectricalFormulas.kt`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/src/main/kotlin/com/trafoflow/core/utils/ElectricalFormulas.kt)

| Función | Entrada | Salida | Regla / Fórmula Exacta |
| :--- | :--- | :--- | :--- |
| `calcularCorrienteNominal` | `kva: BigDecimal`, `voltaje: Int`, `fase: Int` | `BigDecimal` (escala 2) | 1F: `(kVA * 1000) / V` · 3F: `((kVA * 1000) / √3) / V` |
| `calcularRelacionNominal` | `vp: BigDecimal`, `vs: BigDecimal`, `fase: Int` | `BigDecimal` (escala 3) | 1F: `Vp / Vs` · 3F: `(Vp * √3) / Vs` |
| `calcularTensionSerieYNba` | `vp: Int`, `vs: Int` | `Pair<String, String>` | Mapeo escalonado `15/1.2`, `25/...`, `38/...`, `52/...` y NBA `95`, `125`, `200`, `250` |
| `calcularConexionYPolaridad` | `fase: Int`, `vp: Int` | `Pair<String, String>` | 1F (`vp <= 8000`): `Ii6 / ADITIVA`; 1F (`> 8000`): `Ii0 / SUSTRACTIVA`; 3F: `DYn5 / SUSTRACTIVA` |
| `calcularKc` | `alta`, `baja: MaterialConductor` | `BigDecimal` | `Cu/Cu = 234.5`, `Al/Al = 225.0`, mixto `= 229.0` |
| `calcularFactorK` | `kc`, `temperaturaEnsayo`, `refrigeracion`, `claseAislamiento` | `BigDecimal` | `(Kc + T_ref) / (Kc + T_ensayo)`; `T_ref = 85.0` en aceite |
| `calcularTablaConmutador` | `voltajePrimario`, `voltajeSecundario`, `fase`, `posicionNominal (1..5)`, `mediciones` | `List<TapPositionRow>` | Pasos `±2.5%` desde nominal; tolerancia `Rn * [0.995, 1.005]` |
| `sugerirDimensionesTanque` | `kva`, `fase`, `nombreCliente` | `DimensionesTanque` | Dimensiones estándar, color (`VERDE` EPM/Medellín, `GRIS` resto) y micras (`150` costa, `110` resto) |
| `resolverTablaNormativa` | `servicio`, `fase`, `vp`, `ano`, `esSeco`, `nombreCliente` | `String` | Determina tabla NTC (`monofasiconuevo`, `trifasicodespuesde1996`, etc.) |
| `calcularValoresGarantizadosNtc` | `kva`, `fase`, `servicio`, `tablaNorma` | `ValoresGarantizados` | Factor `1.0` para nuevos/fabricación/reconstruido; `1.10` (+10%) para reparados |
| `calcularProtocoloCompleto` | `ProtocoloCalculationInput` | `ProtocoloCalculationResult` | Orquesta todas las fórmulas anteriores incluyendo $I^2R$, $P_{cu85}$, $Z_{85}\%$, $\text{REG}\%$ y $\text{EF}\%$ |

---

## 3. Contratos de Repositorios Principales

### `LotesRepository`
* `getLotesResumen(limit: Int = 300): Result<List<LoteResumen>>` — Lista lotes con conteos agregados `entregados` y `pendientes`.
* `getTransformadoresByLote(idEntrada: Int, ordenarPorCapacidad: Boolean = false): Result<List<TransformadorRow>>` — Ordena por `item` o por `(fase, kvaEntrada, numeroSerie)`.
* `guardarLoteYTransformadores(...): Result<Int>` — Inserta o actualiza `EntradaTable` y cada `TransformadorRow` dentro de una única transacción; normaliza series vacías como `"SIN PLACA <n>"` y asigna estado inicial `"EN PLANTA"`.
* `agregarDiferenciaLote(idEntrada: Int, descripcion: String): Result<Int>` — Registra novedades de almacén asociadas al lote.

### `ProtocolosRepository`
* `buscarTransformadorPorSerie(numeroSerie: String): Result<Map<String, Any?>?>` — Consulta placa, cliente y lote del último registro coincidente por serie.
* `guardarProtocoloCalculado(idTransformador: Int?, numeroSerieManual: String, input: ProtocoloCalculationInput, result: ProtocoloCalculationResult): Result<String>` — Genera consecutivo `A-<4 dígitos>-<YY>` e inserta el registro completo en `ProtocolosTable`.

### `LogisticaRepository`
* `actualizarAsignacionTrafoEnDespacho(idTransformador: Int, idDespacho: Int?, servicioSalida: String, causaDeFalla: String): Result<Int>` — Cambia el estado del transformador entre `"EN DESPACHO"` y `"EN PLANTA"`.
* `emitirRemisionDesdeDespacho(...): Result<Int>` — Crea fila en `RemisionTable` y actualiza en lote los transformadores seleccionados a estado `"ENTREGADO"`.
* `eliminarDespachoYDevolverTrafos(idDespacho: Int): Result<Int>` — Devuelve atómicamente todos los transformadores del despacho a `"EN PLANTA"` limpiando `idDespacho` e `idRemision`.
* `anularRemision(idRemision: Int): Result<Int>` — Marca `estado = false` en `RemisionTable`.

---

## 4. Contratos de Reportes y Exportación

* **`TrafoFlowPdfReportEngine.generarPdfProtocolo(...)`**: Escribe `PROTOCOLOS PDF/PROTOCOLO_<codigo>_SERIE_<serie>.pdf`.
* **`TrafoFlowPdfReportEngine.generarPdfOrdenProduccionYLote(...)`**: Escribe `ORDENES PDF/ORDEN_PRODUCCION_<lote>.pdf` en hoja Carta horizontal con diferencias y hasta 5 firmas.
* **`TrafoFlowPdfReportEngine.generarPdfRemision(remision)`**: Escribe `REMISIONES PDF/REMISION_<numero>.pdf` con 3 bloques de firma (Almacén, Conductor, Cliente).
* **`ExcelExporter.parseClipboardRows(startIndex)`**: Parsea TSV del portapapeles (soporta formato extendido de 8–12 columnas o formato corto de 5 columnas).
* **`ExcelExporter.exportTransformadoresToExcel(...)`** / **`exportControlTotalToExcel(...)`**: Escribe archivo temporal `.xlsx` y lo abre vía `Desktop.open()`.
