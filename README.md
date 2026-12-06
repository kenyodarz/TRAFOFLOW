# TRAFOFLOW — Gestión de Planta de Transformadores

[![Publish Docs (GitHub Pages)](https://github.com/kenyodarz/TRAFOFLOW/actions/workflows/docs-pages.yml/badge.svg)](https://kenyodarz.github.io/TRAFOFLOW/)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Compose Multiplatform](https://img.shields.io/badge/Compose%20Desktop-1.12.2-4285F4?logo=jetpackcompose&logoColor=white)
![Java](https://img.shields.io/badge/Java-25%20LTS-ED8B00?logo=openjdk&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Exposed%201.6.1%20%2B%20HikariCP-336791?logo=postgresql&logoColor=white)

> Sistema de escritorio multiplataforma para la gestión integral de planta de transformadores eléctricos en **TrafoFlow Engineering**: controla la recepción de lotes, pruebas de laboratorio eléctrico bajo norma NTC/IEEE/RETIE con precisión decimal de 34 dígitos (`BigDecimal` `DECIMAL128`), logística de despachos, remisiones, generación nativa de PDFs y trazabilidad total de planta.

🌐 **Documentación Online (GitHub Pages):** https://kenyodarz.github.io/TRAFOFLOW/

---

## ⚡ Quickstart (Menos de 30 Segundos)

Sigue estos pasos para clonar, conectar PostgreSQL y ejecutar la aplicación de escritorio localmente:

### Requisitos Previos
* **Java JDK:** Versión `25` (ej. Amazon Corretto `jdk25.0.4_10`).
* **Kotlin / Compose:** Configurados vía Gradle Wrapper (`Kotlin 2.4.21`, `Compose Multiplatform 1.12.2`).
* **PostgreSQL:** Instancia local o en red (puerto por defecto `5432`, base de datos `trafoflow`). Opcionalmente `pg_dump.exe` para copias de seguridad.

### Puesta en Marcha Inmediata

```powershell
# 1. Clonar el repositorio
git clone https://github.com/kenyodarz/TRAFOFLOW.git
cd TRAFOFLOW

# 2. (Opcional) Configurar variables de conexión si no usas localhost:5432/trafoflow (postgres/postgres)
$env:TRAFOFLOW_DB_HOST = "localhost"
$env:TRAFOFLOW_DB_PORT = "5432"
$env:TRAFOFLOW_DB_NAME = "trafoflow"
$env:TRAFOFLOW_DB_USER = "postgres"
$env:TRAFOFLOW_DB_PASS = "postgres"

# 3. Compilar y ejecutar pruebas unitarias
.\gradlew.bat test

# 4. Iniciar la aplicación Compose Desktop
.\gradlew.bat run
```

En Windows también puedes hacer doble clic en [`iniciar_trafoflow.bat`](iniciar_trafoflow.bat).

Al iniciar por primera vez contra una base de datos `trafoflow` vacía, `DatabaseManager` crea automáticamente las **17 tablas** en PostgreSQL y siembra catálogos maestros, un lote de demostración y el usuario por defecto (`ALMACEN TRAFOFLOW` / `trafoflow`).

---

## 📂 Estructura del Proyecto

```text
TRAFOFLOW/
├── src/main/kotlin/com/trafoflow/
│   ├── Main.kt                  # Punto de entrada Compose Desktop + KoinApplication
│   ├── di/AppModule.kt          # Grafo de dependencias Koin (DatabaseManager, repos, ViewModels)
│   ├── core/
│   │   ├── database/            # DatabaseConfig.kt (HikariCP + DDL/Seed) y TrafoFlowTables.kt (17 tablas)
│   │   ├── reports/             # TrafoFlowPdfReportEngine.kt (OpenPDF 3.0.6: Protocolos, Órdenes, Remisiones)
│   │   └── utils/               # ElectricalFormulas.kt (DECIMAL128), ExcelExporter.kt, PostgresBackupManager.kt
│   ├── domain/model/            # Modelos de dominio (Lotes, Protocolos, Logística, Catálogos)
│   ├── data/repository/         # Repositorios JetBrains Exposed en Dispatchers.IO
│   └── ui/                      # Pantallas Compose Material 3, ViewModels, NavigationRail y TrafoFlowTheme
├── src/test/kotlin/com/trafoflow/     # Suite de pruebas unitarias (ElectricalFormulasTest)
├── docs/                        # Portal documental multi-audiencia (Diátaxis + stack-diagram + Archify)
├── mkdocs.gh-pages.yml          # Configuración de publicación en GitHub Pages (Material puro)
├── mkdocs.yml                   # Configuración compatible con Backstage TechDocs
└── .github/workflows/docs-pages.yml
```

---

## 🔐 Variables de Entorno

| Variable | Descripción | Valor por Defecto | Obligatoria |
| :--- | :--- | :--- | :---: |
| `TRAFOFLOW_DB_HOST` | Host del servidor PostgreSQL | `localhost` | No |
| `TRAFOFLOW_DB_PORT` | Puerto TCP de PostgreSQL | `5432` | No |
| `TRAFOFLOW_DB_NAME` | Nombre de la base de datos | `trafoflow` | No |
| `TRAFOFLOW_DB_USER` | Usuario de conexión a PostgreSQL | `postgres` | No |
| `TRAFOFLOW_DB_PASS` | Contraseña del usuario PostgreSQL | `postgres` | No |

*(Las credenciales también pueden ajustarse en caliente desde la interfaz haciendo clic en el badge de estado de PostgreSQL en la barra superior).*

---

## 🧩 Módulos Principales

* **Autenticación y Sesión:** Login contra `usuario` en PostgreSQL con opción *"Recordar en este equipo"* y trazabilidad automática de `idusuario` en lotes, despachos y protocolos.
* **Lotes y Entrada de Transformadores:** Maestro-detalle de recepción, pegado masivo desde Excel (TSV), generación en serie, pila de deshacer (`Ctrl+Z`), registro de diferencias de almacén, exportación `.xlsx` (con cálculo de aceite en galones) y **PDF de Orden de Producción** con firmas.
* **Protocolos de Laboratorio (`DECIMAL128`):** Cálculos eléctricos con 34 dígitos de precisión (`BigDecimal`), tabla de 5 posiciones del conmutador ($\pm 0.5\%$), comparativa **Medido vs Garantizado (NTC)**, carga por N° de serie y **Certificado Oficial en PDF**.
* **Despachos y Remisiones:** Preparación de despachos, asignación de transformadores, registro de causa de falla, emisión de remisiones (**TRAFOFLOW / Consorcio / Medidores**, **Con / Sin Retorno**) y **Remisión Oficial en PDF**.
* **Control Total e Informes:** Sabana global de trazabilidad (21 columnas), exportación a Excel y dashboard de KPIs por servicio, fases y cliente.
* **Catálogos y Configuración:** Clientes y ciudades, conductores, marcas, herramientas consorcio, tensiones, líquidos aislantes, referencias de aceite, personal de firmas y **Backup de PostgreSQL (`pg_dump`)**.

---

## 🧪 Pruebas Automatizadas y Empaquetado

```powershell
# Ejecutar pruebas unitarias del motor eléctrico
.\gradlew.bat test

# Generar ejecutable portable nativo de Windows (TrafoFlow.exe con runtime Java 25 embebido)
.\gradlew.bat createDistributable

# Generar paquete instalable nativo (MSI / EXE en Windows, DEB en Linux)
.\gradlew.bat packageDistributionForCurrentOS
```

El ejecutable portable de Windows se genera en `build\compose\binaries\main\app\TrafoFlow\TrafoFlow.exe`.

---

## 📖 Documentación Completa (3 Audiencias) y Diagramas

La documentación completa está organizada por audiencias bajo el marco **Diátaxis** y publicada en **[GitHub Pages](https://kenyodarz.github.io/TRAFOFLOW/)**:

* 🌐 **[Portal Principal de Documentación](docs/index.md)**
* 💼 **Funcionales:** [Qué Necesidades Resuelve TRAFOFLOW](docs/functional/business-overview.md)
* 🧭 **Líderes y POs:** [Arquitectura Ejecutiva y Stack](docs/leaders/executive-architecture.md) · [ADRs](docs/adr/index.md)
* 🧑‍💻 **Pares Técnicos:** [Tutorial de Onboarding](docs/tutorials/quickstart-tutorial.md) · [Guías How-To](docs/how-to/local-development.md) · [Contratos y Esquemas](docs/reference/schemas.md)
* 🧩 **Diagramas Interactivos:**
  * [Topología y Stack (`stack-architecture.html`)](docs/diagrams/stack-architecture.html)
  * [Capas Internas (`architecture_layers.html`)](docs/diagrams/architecture_layers.html)
  * [Secuencia Principal de Laboratorio (`sequence_main.html`)](docs/diagrams/sequence_main.html)
  * [Ciclo de Vida del Transformador (`workflow_main.html`)](docs/diagrams/workflow_main.html)

Para previsualizar el sitio de GitHub Pages localmente:
```powershell
pip install mkdocs-material
mkdocs serve -f mkdocs.gh-pages.yml
```
Disponible en `http://127.0.0.1:8000`.
