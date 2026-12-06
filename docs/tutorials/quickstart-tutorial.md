# 🚀 Tutorial de Onboarding: Primeros Pasos con TRAFOFLOW

> **Cuadrante Diátaxis:** Tutorial (*Aprender haciendo paso a paso con resultado exitoso garantizado*).  
> **Audiencia:** Desarrolladores que se incorporan al proyecto y desean ejecutar y probar la aplicación por primera vez.

---

## Objetivo

Al finalizar este tutorial habrás levantado **TRAFOFLOW** localmente conectado a PostgreSQL, iniciado sesión con el usuario sembrado por defecto, consultado un lote de demostración y emitido tu primer **Certificado PDF de Protocolo de Pruebas**.

---

## 1. Verificar Prerrequisitos

Asegúrate de tener instalados:
1. **Java JDK 25** (el proyecto apunta a `C:/Program Files/Amazon Corretto/jdk25.0.4_10` en `gradle.properties` y `build.gradle.kts`).
2. **PostgreSQL** ejecutándose localmente en el puerto `5432` con una base de datos vacía llamada `trafoflow` (o credenciales configuradas).

Verifica Java y Gradle en tu terminal PowerShell:

```powershell
java -version
.\gradlew.bat --version
```

---

## 2. Preparar la Base de Datos PostgreSQL

Crea la base de datos `trafoflow` (no necesitas ejecutar ningún script DDL manual; `DatabaseManager.connect()` crea las 17 tablas y siembra los datos iniciales automáticamente):

```sql
CREATE DATABASE trafoflow;
```

---

## 3. Compilar, Correr Pruebas y Arrancar la App

```powershell
# 1. Ejecutar las pruebas unitarias del motor eléctrico
.\gradlew.bat test

# 2. Lanzar la aplicación Compose Desktop
.\gradlew.bat run
```

Al abrirse la ventana **TRAFOFLOW — Gestión de Planta de Transformadores**, observa la barra superior:
* El badge de estado cambiará de **Conectando a PostgreSQL...** a verde: **`PostgreSQL: localhost:5432/trafoflow`**.
* Si tu PostgreSQL usa otro puerto o contraseña, haz clic sobre el badge para abrir el diálogo **Configurar Servidor PostgreSQL Local**, ingresa tus credenciales y presiona **Conectar y Crear Tablas**.

---

## 4. Iniciar Sesión y Explorar el Lote de Demostración

1. En la pantalla de inicio de sesión (`LoginScreen`), el sistema pre-carga las credenciales sembradas por `DatabaseManager.seedInitialDataIfEmpty()`:
   * **Usuario:** `ALMACEN TRAFOFLOW`
   * **Contraseña:** `trafoflow`
2. Haz clic en **Ingresar**.
3. En la barra lateral (`NavigationRail`), quedarás ubicado en **Lotes y Entrada**:
   * Verás el lote inicial **`LOTE-001-2026`** perteneciente a `EMPRESAS PUBLICAS DE MEDELLIN S.A E.S.P` con **4 transformadores** (series `20261001` a `20261004`).
   * Ábrelo para inspeccionar la tabla tipo Excel y probar el botón **Generar PDF Orden de Producción**, que creará el archivo en `ORDENES PDF/ORDEN_PRODUCCION_LOTE-001-2026.pdf`.

---

## 5. Emitir un Protocolo de Laboratorio

1. Selecciona **Protocolos** en el `NavigationRail`.
2. En el campo de búsqueda por serie, escribe **`20261001`** (o `20261002`) y presiona buscar. Los datos de placa (`kVA`, `fase`, `Vp`, `Vs`, `cliente`, `marca`, `lote`) se cargarán automáticamente desde PostgreSQL.
3. Modifica cualquier medición (por ejemplo `Po`, `Pcu` o `Vcc`) y observa cómo **ElectricalFormulas** recalcula en tiempo real $I_1$, $I_2$, factor $K$, $P_{cu85}$, $Z_{85}\%$, $\text{REG}\%$, $\text{EF}\%$ y la tabla de las **5 posiciones del conmutador**.
4. Haz clic en **Guardar Protocolo** (se registrará con código consecutivo `A-0002-26`) y luego en **Generar PDF Protocolo**. El certificado se guardará en `PROTOCOLOS PDF/` y se abrirá automáticamente.

---

## Próximos Pasos

* Revisa la guía **[Desarrollo Local](../how-to/local-development.md)** para ajustar variables de entorno y herramientas de backup.
* Explora la **[Arquitectura Interna y Flujos](../explanation/architecture-overview.md)** para comprender cómo interactúan ViewModels, Koin y Exposed.
