# ADR-0004: Reemplazar Plantillas `.jasper` Legadas por OpenPDF Nativo y Apache POI

* **Fecha:** 2026-12-01
* **Estado:** Aceptado
* **Autor(es):** Equipo de Ingeniería TRAFOFLOW
* **Aprobadores:** Dirección Técnica TrafoFlow Engineering

---

## 1. Contexto y Planteamiento del Problema

El sistema Java Swing original dependía de reportes binarios compilados `.jasper` (JasperReports) para imprimir protocolos de prueba, órdenes de producción y remisiones. Dichos binarios presentan incompatibilidades frecuentes con versiones recientes del JDK (Java 25), requieren herramientas externas (Jaspersoft Studio) para cualquier ajuste mínimo de diseño y arrastran un árbol pesado de dependencias transitivas.

---

## 2. Opciones Evaluadas

| Opción | Ventajas | Desventajas |
| :--- | :--- | :--- |
| **Opción A:** Actualizar JasperReports a versión compatible con Java 25 | Reutilización parcial de `.jrxml`. | Alto peso de dependencias, problemas con `--enable-native-access`/reflection en JDK 25 y edición fuera del código Kotlin. |
| **Opción B:** Generar HTML + motor headless browser | Flexibilidad CSS. | Requiere empaquetar navegador o motor Chromium en el instalador de escritorio. |
| **Opción C:** OpenPDF 3.0.6 + Apache POI 6.0.0 en Kotlin (`TrafoFlowPdfReportEngine` y `ExcelExporter`) | 100% código Kotlin versionable, arranque instantáneo, compatibilidad total con Java 25, documentos vectoriales limpios y exportación/pegado Excel nativo `.xlsx`. | El diseño de tablas PDF se define programáticamente en Kotlin. |

---

## 3. Decisión Adoptada

**Vamos a** generar todos los documentos oficiales PDF directamente en Kotlin con **OpenPDF 3.0.6** en `TrafoFlowPdfReportEngine.kt` (`generarPdfProtocolo`, `generarPdfOrdenProduccionYLote`, `generarPdfRemision`) y manejar la interoperabilidad Excel (`.xlsx` y portapapeles TSV) mediante **Apache POI 6.0.0** en `ExcelExporter.kt`.

### Racional / Justificación:
Elimina por completo los archivos binarios `.jasper`, permite probar y versionar cada cambio de formato directamente en Git, y garantiza compatibilidad con Java 25 sin conflictos de reflexión ni dependencias externas pesadas.

---

## 4. Consecuencias y Compromisos

### Positivas (Lo que ganamos):
* Generación vectorial determinista y rápida en `PROTOCOLOS PDF/`, `ORDENES PDF/` y `REMISIONES PDF/`.
* Apertura automática en el visor predeterminado del sistema operativo mediante `Desktop.getDesktop().open(file)`.
* Intercambio directo con Excel (pegado TSV desde portapapeles y exportación `.xlsx`).

### Negativas / Riesgos Aceptados (Lo que asumimos):
* Cambios visuales mayores en encabezados o grillas de certificados requieren modificar el código Kotlin en `TrafoFlowPdfReportEngine.kt`.

---

## 5. Referencias y Enlaces Relacionados

* Motor PDF: [`TrafoFlowPdfReportEngine.kt`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/src/main/kotlin/com/trafoflow/core/reports/TrafoFlowPdfReportEngine.kt)
* Exportador Excel: [`ExcelExporter.kt`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/src/main/kotlin/com/trafoflow/core/utils/ExcelExporter.kt)
