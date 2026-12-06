# ADR-0001: Adoptar Kotlin + Compose Multiplatform Desktop con MVVM y Koin DI

* **Fecha:** 2026-12-01
* **Estado:** Aceptado
* **Autor(es):** Equipo de Ingeniería TRAFOFLOW
* **Aprobadores:** Dirección Técnica TrafoFlow Engineering

---

## 1. Contexto y Planteamiento del Problema

La aplicación histórica de planta fue construida en **Java Swing** (`MENU_NUEVO`, `EntradaDeTrafos`, `PROTOCOLO`, `DespachoARemision2`), acoplando la lógica de negocio, las consultas SQL y los eventos de interfaz directamente en formularios monolíticos. Esto dificultaba el mantenimiento, impedía pruebas unitarias aisladas, generaba bloqueos en el hilo gráfico durante consultas pesadas y limitaba la experiencia visual (sin soporte moderno de tema claro/oscuro ni estado reactivo).

---

## 2. Opciones Evaluadas

| Opción | Ventajas | Desventajas |
| :--- | :--- | :--- |
| **Opción A:** Mantener y refactorizar Java Swing | Cero curva de aprendizaje inicial; compatibilidad directa con formularios actuales. | UI imperativa difícil de escalar, alto acoplamiento, apariencia obsoleta y mantenimiento costoso. |
| **Opción B:** Aplicación Web SPA + Backend REST | Acceso desde navegador sin instalador local. | Requiere desplegar/mantener servidor HTTP intermedio y complica integración directa con portapapeles TSV, visor PDF nativo y `pg_dump.exe` local. |
| **Opción C:** Kotlin JVM + Compose Multiplatform Desktop + MVVM + Koin | UI declarativa Material 3, estado reactivo con `StateFlow`, corrutinas `Dispatchers.IO`, interoperabilidad total con JVM/Windows (`Desktop.open`, `Toolkit`, `ProcessBuilder`) e instaladores nativos `.msi`/`.exe`/`.deb`. | Requiere JDK 25 en entorno de build/empaquetado. |

---

## 3. Decisión Adoptada

**Vamos a** construir la aplicación sobre **Kotlin 2.4.21**, **JetBrains Compose Multiplatform Desktop 1.12.2 (Material 3)**, **ViewModels con `StateFlow`**, **Coroutines (`kotlinx-coroutines-swing`)** e inyección de dependencias con **Koin 4.2.2** (`AppModule.kt`).

### Racional / Justificación:
Permite conservar la ejecución local en puestos de planta con acceso nativo a impresoras/visores PDF y respaldos `pg_dump`, mientras moderniza por completo la arquitectura separando pantallas (`ui/screens/`), estado (`ViewModel`), dominio (`domain/model/`), utilidades puras (`core/utils/`) y acceso a datos (`data/repository/`).

---

## 4. Consecuencias y Compromisos

### Positivas (Lo que ganamos):
* Separación clara de responsabilidades bajo MVVM y `StateFlow` inmutables.
* Operaciones de I/O aisladas en `Dispatchers.IO` sin congelar la interfaz durante consultas de cientos de transformadores.
* Empaquetado nativo auto-contenido con `includeAllModules = true` para Windows (`MSI`/`EXE`) y Linux (`DEB`).

### Negativas / Riesgos Aceptados (Lo que asumimos):
* El binario instalable incluye el runtime de Java 25, incrementando el peso del instalador frente a una app web ligera.
* La actualización del software en planta requiere distribuir el nuevo instalador o ejecutar vía Gradle en estaciones de desarrollo.

---

## 5. Referencias y Enlaces Relacionados

* Entry point y configuración DI: [`Main.kt`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/src/main/kotlin/com/trafoflow/Main.kt), [`AppModule.kt`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/src/main/kotlin/com/trafoflow/di/AppModule.kt)
* Configuración de empaquetado: [`build.gradle.kts`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/build.gradle.kts)
