# 🧭 Vista para Líderes — Arquitectura Ejecutiva, Stack Tecnológico y ADRs

> **Audiencia:** Product Owners (POs), Directores de Planta, Líderes Técnicos y Arquitectos de Solución.  
> **Enfoque:** Visión de alto nivel de **TRAFOFLOW**, mapa tecnológico con **`stack-diagram`**, inventario de tecnologías y versiones, integraciones y **Decisiones Arquitectónicas (ADRs)**.

---

## 1. Resumen Ejecutivo de la Solución

**TRAFOFLOW** es la modernización integral del sistema de gestión de planta de **TrafoFlow Engineering S.A.S.** hacia una aplicación de escritorio JVM de alto rendimiento construida sobre **Kotlin 2.4.21**, **Compose Multiplatform Desktop 1.12.2 (Material 3)** y **Java 25 (Amazon Corretto)**. Su arquitectura desacopla la interfaz reactiva (MVVM con `StateFlow` e inyección vía Koin 4.2.2) de la persistencia transaccional en **PostgreSQL** mediante **JetBrains Exposed 1.6.1** y **HikariCP 7.1.0**, garantizando precisión matemática IEEE 754R de 34 dígitos (`BigDecimal DECIMAL128`) en ensayos eléctricos y generación nativa sin dependencias externas de certificados PDF (**OpenPDF 3.0.6**) y reportes Excel (**Apache POI 6.0.0**).

---

## 2. Mapa de Arquitectura y Stack Tecnológico (`stack-diagram`)

El siguiente diagrama ilustra la topología del sistema de escritorio, sus capas de ejecución sobre JVM 25, la conexión transaccional a PostgreSQL, los motores de exportación/respaldo y la automatización documental en GitHub Pages:

> 🌐 **[Abrir diagrama interactivo autocontenido (`stack-architecture.html`)](../diagrams/stack-architecture.html)** *(100% autocontenido, funciona offline con selector de modo claro y oscuro)*.

!!! info "Nota sobre exportación estática"
    El diagrama `stack-architecture.html` incluye fuentes tipográficas (`Geist`, `JetBrains Mono`) y logos oficiales embebidos en Base64 para visualización inmediata sin conexión a internet en el portal de GitHub Pages.

---

## 3. Tecnologías Utilizadas en la Solución

| Categoría | Tecnología / Librería | Versión | Rol en la Solución |
| :--- | :--- | :---: | :--- |
| **Lenguaje / Runtime** | Kotlin JVM + Amazon Corretto JDK | `2.4.21` / `25` | Lenguaje principal de tipado estático y máquina virtual de ejecución desktop |
| **Framework UI Desktop** | JetBrains Compose Multiplatform (Material 3) | `1.12.2` | Interfaz gráfica nativa de escritorio, navegación lateral (`NavigationRail`) y tema Claro/Oscuro |
| **Estado y Ciclo de Vida** | Lifecycle ViewModel Compose + Kotlinx Coroutines | `2.11.0` / `1.11.0` | Patrón MVVM reactivo con `StateFlow` y despacho asíncrono fuera del hilo UI (`Dispatchers.IO`) |
| **Inyección de Dependencias** | Koin Core / Compose / ViewModel | `4.2.2` | Contenedor ligero de DI en `AppModule.kt` para singletons y 7 ViewModels |
| **ORM / Acceso a Datos** | JetBrains Exposed (`core`, `dao`, `jdbc`, `java-time`) | `1.6.1` | Definición tipada de las 17 tablas PostgreSQL y consultas parametrizadas |
| **Pool de Conexiones y BD** | HikariCP + PostgreSQL JDBC Driver | `7.1.0` / `42.7.15` | Pool de conexiones (`TrafoFlow-HikariPool`, hasta 10 conexiones) y auto-DDL inicial |
| **Reportes Documentales** | OpenPDF + Apache POI (`poi-ooxml`) | `3.0.6` / `6.0.0` | Generación vectorial de PDFs oficiales y exportación/importación Excel `.xlsx` / TSV |
| **Observabilidad / Logs** | SLF4J + Logback Classic | `1.6.8` | Trazas estructuradas de conexión, siembra inicial y errores de operación |
| **Build y Empaquetado** | Gradle Wrapper (`packageDistributionForCurrentOS`) | `9.9.2` | Compilación, pruebas (`kotlin-test`) y empaquetado de instaladores nativos `.msi`, `.exe` y `.deb` |

---

## 4. Integraciones y Dependencias del Ecosistema

| Sistema / Recurso Externo | Dirección | Protocolo / Mecanismo | Propósito de Negocio |
| :--- | :---: | :---: | :--- |
| **PostgreSQL (`trafoflow`)** | Bidireccional | JDBC / TCP (`5432`) vía HikariCP | Persistencia centralizada de usuarios, catálogos, lotes, transformadores, protocolos, despachos y remisiones |
| **Utilidad `pg_dump.exe`** | Salida | Subproceso OS (`ProcessBuilder`) | Generación de copias de seguridad binarias (`.backup` formato `custom`) en la carpeta local `BK/` |
| **Hojas de Cálculo (Excel)** | Bidireccional | Portapapeles TSV + Apache POI `.xlsx` | Pegado masivo de filas en recepción de lotes y exportación de sábanas de Control Total / Entrada |
| **Visor PDF del Sistema** | Salida | `java.awt.Desktop.open()` | Apertura automática de certificados de protocolo, órdenes de producción y remisiones PDF |
| **GitHub Pages (Docs)** | Salida (CI/CD) | GitHub Actions (`docs-pages.yml`) | Publicación continua del portal documental Diátaxis y diagramas interactivos |

---

## 5. Decisiones de Arquitectura Clave (ADRs)

Las decisiones técnicas con impacto en mantenibilidad, precisión de cálculo, portabilidad y evolución están registradas formalmente en los **Architecture Decision Records (ADRs)**:

| ADR | Decisión | Estado | Enlace |
| :---: | :--- | :---: | :--- |
| **ADR-0001** | Adoptar Compose Multiplatform Desktop + MVVM con Koin DI frente a Java Swing legado | 🟢 Aceptado | [Ver ADR-0001](../adr/ADR-0001-compose-desktop-mvvm.md) |
| **ADR-0002** | Usar JetBrains Exposed + HikariCP preservando el esquema PostgreSQL de producción | 🟢 Aceptado | [Ver ADR-0002](../adr/ADR-0002-exposed-hikari-postgresql.md) |
| **ADR-0003** | Implementar el motor eléctrico con `BigDecimal` (`MathContext.DECIMAL128`) | 🟢 Aceptado | [Ver ADR-0003](../adr/ADR-0003-bigdecimal-decimal128-electrical-engine.md) |
| **ADR-0004** | Reemplazar plantillas binarias `.jasper` por OpenPDF nativo y Apache POI | 🟢 Aceptado | [Ver ADR-0004](../adr/ADR-0004-openpdf-native-reports.md) |

> 📚 **[Ir al Índice Completo de ADRs](../adr/index.md)**  
> 🧑‍💻 *¿Necesitas el detalle técnico de cómo levantar la app, contratos o diagramas de secuencia?* Consulta la sección de **[Pares Técnicos](../explanation/architecture-overview.md)**.
