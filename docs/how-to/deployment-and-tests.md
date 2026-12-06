# Cómo Ejecutar Pruebas, Empaquetar Instaladores y Publicar Docs

> **Cuadrante Diátaxis:** Guía Práctica (How-To).  
> **Audiencia:** Desarrolladores encargados de validar cambios, construir binarios instalables y previsualizar/desplegar la documentación en GitHub Pages.

---

## Objetivo

Ejecutar la suite de pruebas automatizadas, generar distribuidores nativos de escritorio (`MSI`/`EXE`/`DEB`) con Compose Desktop y compilar localmente el portal documental de **GitHub Pages**.

---

## 1. Ejecutar Pruebas Automatizadas

La suite de pruebas unitarias valida el motor matemático eléctrico de alta precisión (`ElectricalFormulasTest.kt`):

```powershell
.\gradlew.bat test
```

Para ver el reporte HTML generado por Gradle, abre `build/reports/tests/test/index.html`.

---

## 2. Empaquetar Instaladores Nativos (`jpackage`)

El bloque `compose.desktop.application.nativeDistributions` en `build.gradle.kts` configura los formatos `TargetFormat.Msi`, `TargetFormat.Exe` y `TargetFormat.Deb` con `includeAllModules = true` y `--enable-native-access=ALL-UNNAMED`:

```powershell
# Construir imagen ejecutable portable (sin instalador)
.\gradlew.bat createDistributable

# Generar instalador nativo para el sistema operativo actual (MSI/EXE en Windows, DEB en Linux)
.\gradlew.bat packageDistributionForCurrentOS
```

Los artefactos resultantes se generan en `build/compose/binaries/main/`.

---

## 3. Previsualizar y Publicar Documentación en GitHub Pages

### Vista Previa Local con Material for MkDocs

```powershell
pip install mkdocs-material
mkdocs serve -f mkdocs.gh-pages.yml
```

Abre `http://127.0.0.1:8000` en tu navegador. Para verificar que no existan enlaces rotos ni errores de compilación antes de hacer push:

```powershell
mkdocs build -f mkdocs.gh-pages.yml --strict
```

### Publicación Automática (GitHub Actions)

Al realizar `git push` hacia `master` (o `main`) tocando `docs/**`, `mkdocs.gh-pages.yml` o `.github/workflows/docs-pages.yml`, el workflow **Publish Docs (GitHub Pages)** compila el sitio estático y lo publica en el entorno `github-pages` del repositorio.

!!! tip "Habilitar GitHub Pages en el Repositorio"
    En GitHub, ve a **Settings → Pages → Build and deployment → Source** y selecciona **GitHub Actions** para que el workflow `.github/workflows/docs-pages.yml` publique el portal automáticamente.

---

## Documentación Relacionada

* [Contratos de Repositorios y Motor](../reference/api.md)
* [Arquitectura Interna y Flujos](../explanation/architecture-overview.md)
