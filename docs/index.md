# Portal de Documentación — TRAFOFLOW

Bienvenido a la documentación oficial del **Sistema de Gestión de Planta de Transformadores (TRAFOFLOW)**. Elige tu perfil para ir directamente a la información que necesitas:

---

### 💼 1. Vista Funcional *(Equipos de Negocio, Analistas de Planta y Stakeholders)*
* **[Qué Necesidades Resuelve esta Solución](functional/business-overview.md):** Propósito operativo de planta, actores beneficiados (almacén, laboratorio, logística y gerencia), capacidades funcionales, reglas de negocio y glosario del dominio eléctrico en lenguaje claro (sin jerga técnica).

---

### 🧭 2. Vista para Líderes *(Product Owners, Directores y Líderes Técnicos)*
* **[Arquitectura Ejecutiva y Stack Tecnológico](leaders/executive-architecture.md):** Resumen ejecutivo, mapa visual de arquitectura con **`stack-diagram`**, tabla de tecnologías con versiones reales, integraciones y puntos de extensión.
* **[Decisiones de Arquitectura (ADRs)](adr/index.md):** Registro formal de las decisiones técnicas clave (Compose Desktop + MVVM, Exposed + HikariCP, motor eléctrico `BigDecimal DECIMAL128` y reportes nativos OpenPDF/POI).

---

### 🧑‍💻 3. Vista para Pares Técnicos *(Desarrolladores y Mantenedores)*
* 🚀 **[Tutoriales (Onboarding)](tutorials/quickstart-tutorial.md):** Guía paso a paso para levantar la aplicación, inicializar la base de datos y emitir un protocolo de prueba.
* 🛠️ **[Guías Prácticas (How-To)](how-to/local-development.md):** Configuración del entorno de desarrollo local, pruebas automatizadas, empaquetado nativo y compilación de GitHub Pages.
* 📖 **[Referencia Técnica](reference/api.md):** Contratos de repositorios, API del motor matemático eléctrico, variables de entorno y esquema completo de las 17 tablas en PostgreSQL.
* 🏗️ **[Arquitectura Interna y Flujos (`Archify`)](explanation/architecture-overview.md):** Explicación profunda de capas MVVM, diagramas interactivos de secuencia, flujo de proceso y topología del sistema.
