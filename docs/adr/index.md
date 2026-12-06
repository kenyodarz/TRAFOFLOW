# 📚 Índice de Decisiones de Arquitectura (ADRs)

Este registro recopila los **Architecture Decision Records (ADRs)** que explican el *por qué* de las elecciones tecnológicas y de diseño fundamentales de **TRAFOFLOW**.

| ID | Título | Estado | Fecha | Impacto Principal |
| :--- | :--- | :---: | :---: | :--- |
| **[ADR-0001](ADR-0001-compose-desktop-mvvm.md)** | Adoptar Kotlin + Compose Multiplatform Desktop con MVVM y Koin DI | 🟢 Aceptado | 2026-12-01 | Presentación, productividad UI, empaquetado nativo |
| **[ADR-0002](ADR-0002-exposed-hikari-postgresql.md)** | Usar JetBrains Exposed + HikariCP preservando nombres de esquema PostgreSQL | 🟢 Aceptado | 2026-12-01 | Persistencia, seguridad SQL, compatibilidad con BD existente |
| **[ADR-0003](ADR-0003-bigdecimal-decimal128-electrical-engine.md)** | Implementar el motor eléctrico con `BigDecimal` (`MathContext.DECIMAL128`) | 🟢 Aceptado | 2026-12-01 | Exactitud matemática NTC/IEEE en protocolos de prueba |
| **[ADR-0004](ADR-0004-openpdf-native-reports.md)** | Reemplazar reportes `.jasper` legados por OpenPDF 3.0.6 y Apache POI 6.0.0 | 🟢 Aceptado | 2026-12-01 | Cero binarios compilados, mantenibilidad de certificados PDF y Excel |
