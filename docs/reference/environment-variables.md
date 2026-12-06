# Variables de Entorno, Propiedades JVM y Rutas de Salida

> **Cuadrante:** Referencia (*Consulta exacta de configuración y rutas de ejecución*).

---

## 1. Variables de Entorno de Base de Datos

Leídas por `DbCredentials` en [`DatabaseConfig.kt`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/src/main/kotlin/com/trafoflow/core/database/DatabaseConfig.kt):

| Variable | Tipo | Valor por Defecto | Descripción |
| :--- | :--- | :---: | :--- |
| `TRAFOFLOW_DB_HOST` | String | `localhost` | Dirección IP o nombre de host del servidor PostgreSQL |
| `TRAFOFLOW_DB_PORT` | Int | `5432` | Puerto TCP del servicio PostgreSQL |
| `TRAFOFLOW_DB_NAME` | String | `trafoflow` | Nombre de la base de datos destino |
| `TRAFOFLOW_DB_USER` | String | `postgres` | Usuario de conexión JDBC |
| `TRAFOFLOW_DB_PASS` | String | `postgres` | Contraseña de conexión JDBC |

URL JDBC resultante: `jdbc:postgresql://${TRAFOFLOW_DB_HOST}:${TRAFOFLOW_DB_PORT}/${TRAFOFLOW_DB_NAME}`.

---

## 2. Propiedades de Gradle y JVM

Configuradas en [`gradle.properties`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/gradle.properties) y [`build.gradle.kts`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/build.gradle.kts):

| Parámetro | Valor Configurado | Propósito |
| :--- | :--- | :--- |
| `org.gradle.jvmargs` | `-Xmx4096m -Dfile.encoding=UTF-8` | Memoria máxima para compilación Kotlin/Compose y codificación UTF-8 |
| `org.gradle.java.home` | `C:/Program Files/Amazon Corretto/jdk25.0.4_10` | Ruta al JDK 25 utilizado por el daemon de Gradle |
| `org.gradle.parallel` | `true` | Ejecución paralela de tareas |
| `org.gradle.caching` | `true` | Caché local de compilación |
| `org.gradle.configuration-cache` | `false` | Deshabilitado para compatibilidad con el plugin Compose Desktop |
| `jvmArgs` (Runtime) | `--enable-native-access=ALL-UNNAMED` | Requerido en Java 25 para bibliotecas gráficas nativas de Compose/Skiko |

---

## 3. Parámetros del Pool HikariCP

Configurados en `DatabaseManager.connect()` (`TrafoFlow-HikariPool`):

| Propiedad HikariCP | Valor | Descripción |
| :--- | :---: | :--- |
| `driverClassName` | `org.postgresql.Driver` | Driver JDBC PostgreSQL `42.7.15` |
| `maximumPoolSize` | `10` | Máximo de conexiones simultáneas |
| `minimumIdle` | `2` | Conexiones mínimas en espera |
| `connectionTimeout` | `4000` ms | Tiempo máximo de espera por conexión |
| `validationTimeout` | `2000` ms | Tiempo máximo de validación de salud |
| `isAutoCommit` | `false` | Control transaccional gestionado por Exposed |
| `transactionIsolation` | `TRANSACTION_READ_COMMITTED` | Nivel de aislamiento estándar de PostgreSQL |

---

## 4. Directorios de Salida en Tiempo de Ejecución

Relativos al directorio de trabajo (`System.getProperty("user.dir")`):

| Carpeta | Creador | Contenido Generado |
| :--- | :--- | :--- |
| `PROTOCOLOS PDF/` | `TrafoFlowPdfReportEngine` | `PROTOCOLO_<codigo>_SERIE_<serie>.pdf` |
| `ORDENES PDF/` | `TrafoFlowPdfReportEngine` | `ORDEN_PRODUCCION_<lote>.pdf` |
| `REMISIONES PDF/` | `TrafoFlowPdfReportEngine` | `REMISION_<numero>.pdf` |
| `BK/` | `PostgresBackupManager` | `TRAFOFLOW_<databaseName>_<yyyy-MM-dd_HH-mm-ss>.backup` |
| `%TEMP%` | `ExcelExporter` | Archivos temporales `ENTRADA_TRAFOS_*.xlsx` y `CONTROL_TOTAL_TRAFOFLOW_*.xlsx` |
