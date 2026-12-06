# 🏛️ Visión General de Arquitectura y Stack Tecnológico

> **Cuadrante Diátaxis:** Explicación (*Orientado al entendimiento conceptual de la arquitectura, topología y flujos del sistema*)

---

## 1. Propósito del Componente

**TRAFOFLOW** es la aplicación de escritorio central para operar la planta de transformadores de **TrafoFlow Engineering S.A.S.** Consolida en una sola interfaz Material 3 el ingreso de lotes, el cálculo eléctrico normativo de laboratorio (NTC/IEEE/RETIE), la logística de despachos y remisiones, la trazabilidad de planta y los catálogos maestros sobre PostgreSQL.

---

## 2. Topología de Arquitectura y Stack (`stack-diagram`)

El diagrama de topología muestra el entorno de ejecución desktop JVM 25, la pila Kotlin/Compose, la persistencia en PostgreSQL vía HikariCP/Exposed, los motores de exportación/backup y la publicación documental en GitHub Pages:

> 🌐 **[Abrir diagrama interactivo autocontenido (`stack-architecture.html`)](../diagrams/stack-architecture.html)** *(100% autocontenido, funciona offline con modo claro y oscuro)*.

---

## 3. Arquitectura Interna por Capas (`Archify`)

La aplicación sigue el patrón **MVVM (Model-View-ViewModel)** con flujo unidireccional de datos e inyección de dependencias mediante **Koin (`AppModule.kt`)**:

1. **Capa de Presentación (`com.trafoflow.ui.*`):** `Main.kt` inicializa el `Window` de Compose Desktop y el contenedor `KoinApplication`. `MainShell` gestiona la sesión de usuario (`LoginScreen`), el selector de credenciales PostgreSQL, el tema claro/oscuro (`TrafoFlowTheme`) y un `NavigationRail` con 6 destinos (`LOTES`, `DESPACHOS`, `REMISIONES`, `PROTOCOLOS`, `CONTROL_TOTAL`, `CATALOGOS`). Cada pantalla observa un `StateFlow<UiState>` inmutable emitido por su `ViewModel`.
2. **Capa de Dominio y Motores Puros (`com.trafoflow.domain.model` y `com.trafoflow.core.*`):** Contiene modelos inmutables (`LoteResumen`, `TransformadorRow`, `ProtocoloCalculationInput`, `ProtocoloCalculationResult`, `DespachoItem`, `RemisionItem`, `ControlTotalItem`) y el motor puro `ElectricalFormulas` (`BigDecimal` con `MathContext.DECIMAL128`), además de `TrafoFlowPdfReportEngine` (OpenPDF), `ExcelExporter` (Apache POI) y `PostgresBackupManager`.
3. **Capa de Datos (`com.trafoflow.data.repository` y `com.trafoflow.core.database`):** Los 5 repositorios (`AuthRepository`, `LotesRepository`, `ProtocolosRepository`, `LogisticaRepository`, `CatalogRepository`) ejecutan sus consultas tipadas en **JetBrains Exposed 1.6.1** dentro de bloques `withContext(Dispatchers.IO)` sobre el pool **HikariCP** administrado por `DatabaseManager`.

* 🏗️ **[Capas Internas Interactivas (`architecture_layers.html`)](../diagrams/architecture_layers.html)**

---

## 4. Flujos y Secuencias Interactivas (`Archify`)

Los siguientes diagramas interactivos cuentan con trazado animado, vistas curadas por enfoque, buscador y modo claro/oscuro:

| Flujo / Proceso | Tipo de Diagrama | Estado | Enlace Interactivo |
| :--- | :--- | :---: | :--- |
| **Capas Internas y Motores MVVM** | Arquitectura (`architecture`) | 🟢 Generado (9/9) | [architecture_layers.html](../diagrams/architecture_layers.html) |
| **Laboratorio de Protocolos y Emisión PDF** | Secuencia (`sequence`) | 🟢 Generado (9/9) | [sequence_main.html](../diagrams/sequence_main.html) |
| **Ciclo de Vida del Transformador en Planta** | Workflow (`workflow`) | 🟢 Generado (9/9) | [workflow_main.html](../diagrams/workflow_main.html) |

!!! note "Idioma de controles del visor Archify"
    El contenido, nodos, mensajes y tarjetas de explicación de los diagramas Archify están redactados en **español**. Los controles fijos de la barra de herramientas del visor HTML (zoom, búsqueda y exportación) se muestran en inglés por defecto del motor de renderizado.

---

## 5. Decisiones Arquitectónicas Relacionadas (ADRs)

Consulta el registro histórico de decisiones técnicas en el **[Índice de ADRs](../adr/index.md)**.
