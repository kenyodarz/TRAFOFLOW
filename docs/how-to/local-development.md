# Cómo Configurar el Entorno de Desarrollo Local

> **Cuadrante Diátaxis:** Guía Práctica (How-To).  
> **Audiencia:** Desarrolladores que necesitan configurar su estación de trabajo, PostgreSQL, copias de seguridad y flujo diario de desarrollo.

---

## Objetivo

Configurar una estación Windows o Linux con JDK 25, PostgreSQL local, utilidades de respaldo `pg_dump` y conexión rápida sin editar archivos de código fuente.

## Requisitos Previos

* [x] **JDK 25** instalado (ej. Amazon Corretto `25.0.4_10`).
* [x] **PostgreSQL 15, 16 o 17** en ejecución local o en red.
* [x] **Git** y acceso al repositorio `TRAFOFLOW`.

---

## Pasos a Seguir

### Paso 1: Configurar la Ruta del JDK 25 en Gradle

El proyecto fija el toolchain de Java 25 en `gradle.properties` y `build.gradle.kts`. Si tu instalación de JDK 25 está en una ruta distinta a `C:/Program Files/Amazon Corretto/jdk25.0.4_10`, ajusta temporalmente `ORG_GRADLE_JAVA_HOME` o `JAVA_HOME` en tu terminal sin modificar archivos rastreados si trabajas en otro sistema operativo:

```powershell
$env:JAVA_HOME = "C:\Program Files\Amazon Corretto\jdk25.0.4_10"
```

### Paso 2: Configurar Variables de Entorno de Base de Datos

`DbCredentials` (`DatabaseConfig.kt`) lee automáticamente las variables de entorno `TRAFOFLOW_DB_*` al iniciar:

```powershell
$env:TRAFOFLOW_DB_HOST = "localhost"
$env:TRAFOFLOW_DB_PORT = "5432"
$env:TRAFOFLOW_DB_NAME = "trafoflow"
$env:TRAFOFLOW_DB_USER = "postgres"
$env:TRAFOFLOW_DB_PASS = "tu_password"
```

### Paso 3: Habilitar Copias de Seguridad (`pg_dump.exe`)

Para usar el botón de copia de seguridad en **Catálogos y Config -> Firmas y Backup BD**, `PostgresBackupManager.findPgDumpExecutable()` busca automáticamente el binario en:

```text
C:\Program Files\PostgreSQL\<versión>\bin\pg_dump.exe
```

Ordenando por la versión numérica mayor instalada (por ejemplo `17`, `16`, `15`). Los respaldos se guardan en formato `custom` dentro de `./BK/CDM_<db>_<timestamp>.backup`.

### Paso 4: Ejecutar la Aplicación

```powershell
.\gradlew.bat run
```

O mediante el lanzador directo en Windows:

```cmd
iniciar_trafoflow.bat
```

---

## Solución de Problemas Frecuentes (Troubleshooting)

| Síntoma / Error | Causa Probable | Solución |
| :--- | :--- | :--- |
| `JavaToolchain` no encuentra JDK 25 | Ruta `org.gradle.java.home` en `gradle.properties` no coincide con tu equipo | Instala Amazon Corretto JDK 25 o exporta `JAVA_HOME` hacia tu JDK 25 local. |
| Badge rojo `PostgreSQL desconectado` | Servicio PostgreSQL detenido, base `trafoflow` inexistente o credenciales distintas | Inicia el servicio PostgreSQL, crea la BD `trafoflow` y haz clic en el badge para reconectar. |
| `No se encontró pg_dump.exe en C:\Program Files\PostgreSQL\*\bin` | PostgreSQL Client Tools no está instalado en la ruta estándar de Windows | Instala las herramientas de cliente PostgreSQL en `C:\Program Files\PostgreSQL\<ver>\bin`. |
| Error al abrir PDF/Excel automáticamente | El entorno headless/SO no soporta `Desktop.getDesktop().open()` | El archivo igual se genera en `PROTOCOLOS PDF/`, `ORDENES PDF/`, `REMISIONES PDF/` o `%TEMP%`. |

---

## Documentación Relacionada

* [Variables de Entorno y Rutas](../reference/environment-variables.md)
* [Empaquetado, Pruebas y Docs](deployment-and-tests.md)
