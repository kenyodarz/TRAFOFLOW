# 💼 Vista Funcional — Qué Necesidades Resuelve TRAFOFLOW

> **Audiencia:** Equipos Funcionales, Analistas de Planta, Jefes de Producción, Calidad y Stakeholders.  
> **Enfoque:** Qué problema operativo y de negocio resuelve esta solución, a quién beneficia y qué reglas funcionales cumple — **en lenguaje claro de negocio, sin código ni jerga técnica**.

---

## 1. ¿Qué Necesidad de Negocio Resuelve?

En una planta de fabricación, reparación y mantenimiento de transformadores eléctricos (como **TrafoFlow Engineering**), la operación diaria exige coordinar con exactitud cuatro frentes críticos: el ingreso físico de equipos en almacén, los ensayos eléctricos de control de calidad en laboratorio, la programación de despachos con sus respectivas remisiones de transporte, y la trazabilidad histórica para clientes de energía eléctrica.

**TRAFOFLOW** centraliza todo el ciclo de vida del transformador desde que llega en vehículo a la planta hasta que regresa certificado al cliente. Elimina los cálculos manuales propensos a errores en protocolos de pruebas, unifica las planillas de ingreso de lotes, automatiza la emisión de certificados oficiales y órdenes de producción, y ofrece visibilidad inmediata sobre qué equipos siguen en planta y cuáles ya fueron entregados.

---

## 2. ¿Quiénes se Benefician? (Actores y Usuarios)

| Actor / Rol | Necesidad Principal | Qué logra usando esta solución |
| :--- | :--- | :--- |
| **Almacén y Recepción** | Registrar rápidamente lotes de transformadores que ingresan por camión y reportar novedades. | Carga masiva ágil (incluso pegando listados desde hojas de cálculo o generando numeración en serie), registro de diferencias de ingreso y emisión inmediata de la Orden de Producción oficial con firmas autorizadas. |
| **Ingeniero de Pruebas / Laboratorio** | Calcular resultados eléctricos normativos con total exactitud y emitir certificados de calidad. | Pre-carga los datos de placa buscando por número de serie, evalúa automáticamente las 5 posiciones del conmutador, verifica pérdidas y eficiencia contra normas técnicas y genera el certificado de protocolo con consecutivo único. |
| **Coordinador de Despachos y Logística** | Agrupar equipos terminados por cliente, asignar causas de falla y controlar la salida de planta. | Prepara despachos por cliente, selecciona transformadores disponibles en planta, registra la causa de falla y servicio de salida, y emite la remisión de transporte (con retorno o sin retorno) actualizando el inventario al instante. |
| **Gerencia, Calidad y Auditoría** | Consultar el estado completo de cualquier transformador y contar con respaldos seguros. | Accede a una sábana de trazabilidad general filtrable por estado, cliente, lote, contrato u orden de producción, exportable para análisis administrativo, además de gestionar catálogos maestros y copias de seguridad. |

---

## 3. Capacidades Principales (Qué Hace el Producto)

1. **Control de Acceso por Estación de Planta:** Permite iniciar sesión con credenciales de operador y recordar el usuario habitual en cada puesto de trabajo para agilizar el turno diario.
2. **Gestión de Lotes y Entrada de Transformadores:** Registra cada ingreso con cliente, ciudad de destino, conductor, placa del vehículo, contrato, orden de producción (O.P.), centro de costos, número de lote y observaciones. Permite ingresar unidades individualmente, generar bloques en serie incrementando automáticamente el número de serie o pegar filas desde hojas de cálculo, conservando historial para deshacer cambios en la tabla.
3. **Control de Diferencias de Almacén y Órdenes de Producción:** Documenta faltantes o novedades detectadas durante la recepción del lote y genera el documento imprimible oficial de Orden de Producción y Entrada de Transformadores con las cinco firmas autorizadas de la compañía.
4. **Laboratorio de Protocolos de Pruebas Eléctricas:** Calcula corrientes nominales primaria y secundaria, tensión de serie, nivel básico de aislamiento (NBA/BIL), grupo de conexión, polaridad, relación de transformación en las cinco posiciones del conmutador, corrección de pérdidas por temperatura, impedancia porcentual, regulación y eficiencia. Compara automáticamente los resultados frente a los valores garantizados por norma y genera el Certificado Oficial de Protocolo.
5. **Preparación de Despachos y Emisión de Remisiones:** Organiza salidas parciales o totales por cliente, vincula cada transformador con su servicio de salida y causa de falla estandarizada, y genera remisiones oficiales para TRAFOFLOW, Consorcio o Medidores en modalidad **Con Retorno** o **Sin Retorno**, permitiendo también anular remisiones cuando sea necesario.
6. **Control Total de Planta (Trazabilidad):** Consolida en una sola vista todos los transformadores ingresados junto con sus datos de entrada y salida, estado actual, remisión y despacho asociados, con búsqueda instantánea y exportación a hoja de cálculo.
7. **Administración de Catálogos Maestros y Respaldos:** Centraliza clientes (con sus ciudades y sedes), conductores, marcas de transformadores, herramientas de consorcio, tensiones frecuentes, líquidos aislantes, referencias de aceite dieléctrico, personal autorizado para firmas y generación de copias de seguridad.

---

## 4. Reglas de Negocio Clave

* **RN-01 (Estado inicial en planta):** Todo transformador ingresado dentro de un lote nace automáticamente con el estado operativo **`EN PLANTA`**.
* **RN-02 (Transición de salida atómica):** Al asignar un transformador a un despacho en preparación, su estado cambia a **`EN DESPACHO`**; al emitir la remisión correspondiente, cambia a **`ENTREGADO`**. Si un despacho es eliminado antes de concluir, todos sus transformadores retornan automáticamente a **`EN PLANTA`**.
* **RN-03 (Tolerancia de relación de transformación):** Para aprobar la prueba de relación de transformación en cualquiera de las cinco posiciones del conmutador, el valor medido debe ubicarse dentro de un rango estricto de **±0.5 %** respecto a la relación nominal teórica.
* **RN-04 (Tolerancia para equipos reparados vs. nuevos):** En equipos sometidos a reparación o mantenimiento, las normas aplican un margen adicional del **+10 %** sobre los valores garantizados base de corriente de vacío, pérdidas en el hierro y pérdidas en el cobre frente a equipos nuevos o fabricados.
* **RN-05 (Numeración consecutiva de protocolos):** Cada protocolo de pruebas almacenado recibe automáticamente un código único consecutivo con formato **`A-XXXX-YY`**, donde `XXXX` corresponde al consecutivo histórico y `YY` al año de registro.
* **RN-06 (Especificaciones automáticas de tanque por cliente):** Para clientes específicos como EPM / Medellín el color estándar asignado al tanque es **VERDE**, mientras que para otros clientes es **GRIS**; de forma análoga, clientes de zona costera (Caribemar, Caribesol, Air-e) reciben un espesor de recubrimiento de **150 micras**, frente a **110 micras** en el estándar general.
* **RN-07 (Requisito para emitir remisión desde despacho):** No se puede emitir una remisión desde un despacho si no existe al menos un transformador asignado a dicho despacho pendiente de remisionar.

---

## 5. Qué Queda Fuera de Alcance (*Out of Scope*)

Para evitar falsas expectativas, esta solución **NO** cubre:

* Facturación electrónica directa ante autoridades tributarias ni contabilidad financiera general (solo registra el número de factura de referencia en las remisiones).
* Adquisición automática de señales en tiempo real desde bancos de prueba físicos mediante hardware o instrumentación industrial (las mediciones se digitan en la estación de laboratorio).
* Portal web público para consulta externa directa por parte de los clientes finales.
* Gestión de nómina, inventarios de materia prima (cobre, lámina, herrajes) o compras a proveedores.

---

## 6. Glosario de Negocio

| Término | Definición Funcional |
| :--- | :--- |
| **Lote de Entrada** | Conjunto de transformadores recibidos de un cliente en un mismo envío, asociado a un vehículo, conductor, contrato y orden de producción. |
| **Protocolo de Pruebas** | Certificado técnico oficial que recopila los ensayos eléctricos, mecánicos y de aislamiento que garantizan que el transformador cumple las normas vigentes antes de salir de planta. |
| **Conmutador (Taps)** | Selector mecánico del transformador (de 5 posiciones) que ajusta ligeramente la tensión primaria para compensar variaciones en la red eléctrica. |
| **Relación de Transformación ($R_n$)** | Proporción entre el voltaje primario y el voltaje secundario que valida que los devanados fueron conectados y bobinados correctamente. |
| **NBA / BIL** | Nivel Básico de Aislamiento al impulso atmosférico, expresado en kilovoltios (kV), que define la capacidad del equipo para soportar sobretensiones. |
| **Pérdidas en Vacío ($P_o$) y en Carga ($P_{cu85}$)** | Energía disipada en el núcleo magnético sin carga y en los devanados de cobre/aluminio corregida a temperatura de referencia de 85 °C. |
| **Despacho** | Agrupación operativa de uno o varios transformadores listos para salir de planta hacia un cliente específico. |
| **Remisión** | Documento oficial de transporte y entrega que ampara la salida física de equipos desde planta TRAFOFLOW o Consorcio, ya sea **Con Retorno** o **Sin Retorno**. |
