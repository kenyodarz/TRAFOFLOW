# ADR-0003: Implementar el Motor Eléctrico con `BigDecimal` (`MathContext.DECIMAL128`)

* **Fecha:** 2026-12-01
* **Estado:** Aceptado
* **Autor(es):** Equipo de Ingeniería TRAFOFLOW
* **Aprobadores:** Dirección Técnica y Laboratorio TRAFOFLOW

---

## 1. Contexto y Planteamiento del Problema

El cálculo de protocolos de pruebas eléctricas (corrientes nominales $I_1/I_2$, relación de transformación $R_n$ con tolerancias $\pm 0.5\%$, factor de corrección por temperatura $K$, pérdidas $I^2R$, $P_{cu85}$, impedancia $Z_{85}\%$, regulación $\text{REG}\%$ y eficiencia $\text{EF}\%$) requiere exactitud determinista frente a normas NTC/IEEE/RETIE. En las clases Java originales (`FORMULAS.java` y `PROTOS.java`), el uso de aritmética de punto flotante binario (`double`) introducía imprecisiones de redondeo en valores limítrofes de tolerancia.

---

## 2. Opciones Evaluadas

| Opción | Ventajas | Desventajas |
| :--- | :--- | :--- |
| **Opción A:** Mantener `Double` estándar IEEE 754 binario | Sintaxis directa y rápida. | Errores de representación decimal (ej. `0.1 + 0.2 != 0.3`), derivas en $\sqrt{3}$ y redondeos inconsistentes frente a auditorías normativas. |
| **Opción B:** `BigDecimal` con `MathContext.DECIMAL128` y `BigDecimal.sqrt(MC)` | 34 dígitos significativos IEEE 754R decimales, raíz cuadrada nativa de alta precisión en Java/Kotlin y redondeo explícito `RoundingMode.HALF_UP`. | Sintaxis ligeramente más verbosa (`.add`, `.multiply`, `.divide`). |

---

## 3. Decisión Adoptada

**Vamos a** implementar todo el motor de cálculo eléctrico en el objeto puro `ElectricalFormulas` (`ElectricalFormulas.kt`) utilizando exclusivamente **`BigDecimal` con `MathContext.DECIMAL128`** para operaciones intermedias (incluyendo `THREE.sqrt(MC)` para $\sqrt{3}$ y cálculo de reactancia/impedancia/regulación) y `RoundingMode.HALF_UP` al presentar resultados finales.

### Racional / Justificación:
Elimina por completo las discrepancias de punto flotante binario, mantiene el núcleo matemático 100% desacoplado de la UI y de PostgreSQL, y permite validarlo de forma determinista mediante pruebas unitarias rápidas en `ElectricalFormulasTest.kt`.

---

## 4. Consecuencias y Compromisos

### Positivas (Lo que ganamos):
* Resultados reproducibles con 34 dígitos decimales internos de precisión.
* Motor verificable mediante pruebas unitarias automatizadas sin necesidad de base de datos ni interfaz gráfica.
* Evaluación fiable de compuertas de calidad ($\pm 0.5\%$ en las 5 posiciones del conmutador y límites garantizados NTC).

### Negativas / Riesgos Aceptados (Lo que asumimos):
* Los valores persistidos en `ProtocolosTable` se almacenan como texto decimal exacto (`toPlainString()`), por lo que consultas SQL agregadas futuras sobre esas columnas requieren conversión numérica si se desean promedios en SQL.

---

## 5. Referencias y Enlaces Relacionados

* Motor matemático: [`ElectricalFormulas.kt`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/src/main/kotlin/com/trafoflow/core/utils/ElectricalFormulas.kt)
* Pruebas unitarias: [`ElectricalFormulasTest.kt`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/src/test/kotlin/com/trafoflow/core/utils/ElectricalFormulasTest.kt)
