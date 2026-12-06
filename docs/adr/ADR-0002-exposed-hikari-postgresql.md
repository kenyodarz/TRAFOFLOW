# ADR-0002: Usar JetBrains Exposed + HikariCP Preservando el Esquema PostgreSQL de Producción

* **Fecha:** 2026-12-01
* **Estado:** Aceptado
* **Autor(es):** Equipo de Ingeniería TRAFOFLOW
* **Aprobadores:** Dirección Técnica TrafoFlow Engineering

---

## 1. Contexto y Planteamiento del Problema

En el código legado Java Swing se construían sentencias SQL concatenadas manualmente sobre JDBC directo, lo que exponía consultas a errores de sintaxis e inyección SQL y abría conexiones sin pool controlado. Al mismo tiempo, la planta ya opera sobre un esquema PostgreSQL real con tablas y nombres de columnas consolidados (`usuario`, `entrada`, `transformador`, `protocolos`, `despacho`, `remision`, etc.) que no deben romperse.

---

## 2. Opciones Evaluadas

| Opción | Ventajas | Desventajas |
| :--- | :--- | :--- |
| **Opción A:** JDBC crudo con `PreparedStatement` | Cero dependencias ORM. | Código repetitivo, mapeo manual propenso a errores y sin tipado en compilación para columnas/joins. |
| **Opción B:** JPA / Hibernate | Estándar extendido en Java Enterprise. | Pesado para aplicación desktop, proxies/reflexión complejos y configuración extensa para mapeos legados. |
| **Opción C:** JetBrains Exposed 1.6.1 (DSL tipado) + HikariCP 7.1.0 | Consultas 100% parametrizadas y verificadas por el compilador Kotlin, transacciones explícitas, pool eficiente y `SchemaUtils.create(...)` para auto-inicializar BD vacías. | Menor adopción que Hibernate fuera del ecosistema Kotlin. |

---

## 3. Decisión Adoptada

**Vamos a** utilizar **JetBrains Exposed 1.6.1** (`exposed-core`, `exposed-dao`, `exposed-jdbc`, `exposed-java-time`) sobre un pool **HikariCP 7.1.0** configurado en `DatabaseManager` (`DatabaseConfig.kt`), mapeando en `TrafoFlowTables.kt` los nombres exactos de tablas y columnas usados en producción.

### Racional / Justificación:
Exposed ofrece seguridad contra inyección SQL mediante DSL tipado en Kotlin con una huella mínima de memoria, mientras que `SchemaUtils.create` + `seedInitialDataIfEmpty()` garantizan que un desarrollador nuevo pueda levantar el sistema en segundos contra una base de datos vacía sin scripts manuales.

---

## 4. Consecuencias y Compromisos

### Positivas (Lo que ganamos):
* Compatibilidad directa con bases de datos PostgreSQL existentes de TRAFOFLOW sin migraciones destructivas.
* Pool de conexiones resiliente (`maximumPoolSize = 10`, `minimumIdle = 2`, `TRANSACTION_READ_COMMITTED`) con reconexión en caliente desde la UI.
* Transacciones atómicas para guardado de lotes completos, eliminación de despachos y emisión de remisiones.

### Negativas / Riesgos Aceptados (Lo que asumimos):
* `SchemaUtils.create` crea tablas faltantes, pero cambios futuros de columnas sobre BD productivas existentes requerirán scripts `ALTER TABLE` o herramienta de migración como Flyway/Liquibase.

---

## 5. Referencias y Enlaces Relacionados

* Definición de tablas: [`TrafoFlowTables.kt`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/src/main/kotlin/com/trafoflow/core/database/TrafoFlowTables.kt)
* Gestor de pool y seed: [`DatabaseConfig.kt`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/src/main/kotlin/com/trafoflow/core/database/DatabaseConfig.kt)
