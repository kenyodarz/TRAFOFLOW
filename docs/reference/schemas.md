# Modelos de Datos y Esquema PostgreSQL (Referencia Técnica)

> **Cuadrante:** Referencia (*Esquema exacto de las 17 tablas definidas en [`TrafoFlowTables.kt`](https://github.com/kenyodarz/TRAFOFLOW/blob/master/src/main/kotlin/com/trafoflow/core/database/TrafoFlowTables.kt) y modelos de dominio en `com.trafoflow.domain.model`*).

---

## 1. Diagrama Entidad-Relación (Núcleo Operativo)

```mermaid
erDiagram
    cliente ||--o{ ciudadcliente : "asocia"
    ciudad ||--o{ ciudadcliente : "ubica"
    cliente ||--o{ entrada : "envia"
    ciudad ||--o{ entrada : "origina"
    conductor ||--o{ entrada : "transporta"
    usuario ||--o{ entrada : "registra"
    entrada ||--o{ diferenciasentrada : "reporta"
    entrada ||--o{ transformador : "contiene"
    despacho ||--o{ transformador : "agrupa"
    remision ||--o{ transformador : "entrega"
    cliente ||--o{ despacho : "recibe"
    cliente ||--o{ remision : "destinatario"
    transformador ||--o{ protocolos : "certifica"
    usuario ||--o{ protocolos : "elabora"
```

---

## 2. Tablas de Catálogos y Seguridad (`TrafoFlowTables.kt`)

| Objeto Exposed | Tabla SQL | Clave Primaria | Columnas Clave |
| :--- | :--- | :--- | :--- |
| `UsuarioTable` | `usuario` | `idusuario` | `nombreusuario`, `pass`, `pc`, `recordar` |
| `ClienteTable` | `cliente` | `idcliente` | `nombrecliente`, `nitcliente` |
| `CiudadTable` | `ciudad` | `idciudad` | `nombreciudad`, `direccionciudad`, `telefonociudad` |
| `CiudadClienteTable` | `ciudadcliente` | — (FK compuestas) | `idciudad` $\rightarrow$ `ciudad`, `idcliente` $\rightarrow$ `cliente` |
| `ConductorTable` | `conductor` | `idconductor` | `cedulaconductor`, `nombreconductor` |
| `MarcaTable` | `marca` | `idmarca` | `nombremarca` |
| `HerramientaConsorcioTable` | `herramientaconsorcio` | `idherramienta` | `nombreherramienta`, `tipoherramienta`, `codigoherramienta` |
| `TensionesTable` | `tensiones` | `id` | `primario`, `secundario`, `terciario` |
| `LiquidoAislanteTable` | `liquidoaislantetransformador` | `id_liquidoaislante` | `nombre_liquidoaislante` |
| `ReferenciaAceiteTable` | `referenciadeaceite` | `id_referenciaaceite` | `nombre_referenciaaceite` |
| `PersonalFirmasTable` | `personal` | `idpersonal` | `nombre`, `cargo` |

---

## 3. Tablas Transaccionales de Planta y Laboratorio

### `entrada` (`EntradaTable`)
Registra la cabecera de cada lote recibido en planta.
* **PK:** `identrada`
* **FKs:** `idcliente`, `idciudad`, `idconductor`, `idusuario` (nullable)
* **Campos principales:** `lote`, `contrato`, `op`, `centrodecostos`, `identradaalmacen`, `placavehiculo`, `representante`, `fecharecepcion`, `fecharegistrado`, `fechaactualizado`, `fechaliberado`, `estado` (`boolean`), `nuevo` (`boolean`), `observacion`, `nombrepc`.

### `diferenciasentrada` (`DiferenciasEntradaTable`)
* **PK:** `iddiferencia` · **FK:** `identrada` $\rightarrow$ `entrada`
* **Campos:** `descripcion` (`text`).

### `transformador` (`TransformadorTable`)
Unidad física individual rastreada desde ingreso hasta entrega.
* **PK:** `idtransformador`
* **FKs:** `identrada` $\rightarrow$ `entrada`, `iddespacho` $\rightarrow$ `despacho` (nullable), `idremision` $\rightarrow$ `remision` (nullable)
* **Datos de placa/entrada-salida:** `item`, `numeroempresa`, `numeroserie`, `marca`, `kvaentrada`, `kvasalida`, `fase`, `tpe`/`tse`/`tte`, `tps`/`tss`/`tts`, `aat`/`abt`/`hat`/`hbt`, `ci`/`ce`, `herraje`, `ano`, `peso`, `aceite`, `servicioentrada`, `serviciosalida`, `tipotrafoentrada`, `tipotrafosalida`, `estado` (`"EN PLANTA"`, `"EN DESPACHO"`, `"ENTREGADO"`), `causadefalla`.

### `despacho` (`DespachoTable`)
* **PK:** `iddespacho` · **FKs:** `idcliente`, `idusuario`
* **Campos:** `nodespacho`, `fecha_despacho`, `estado_despacho` (`boolean`), `descripcion_despacho`.

### `remision` (`RemisionTable`)
* **PK:** `idremision` · **FK:** `idcliente` (y referencia `iddespacho` nullable)
* **Campos:** `numero_remision`, `fecha_remision`, `fechacreacion`, `ciudad_remision`, `destino_remision`, `conductor_remision`, `cedula_remision`, `placa_remision`, `telefono_remision`, `contrato_remision`, `centrodecostos_remision`, `tipo_remision` (`"CON RETORNO"` / `"SIN RETORNO"`), `empresa_remision` (`"TRAFOFLOW"` / `"CONSORCIO"` / `"MEDIDORES"`), `servicio_remision`, `factura_numero`, `estado` (`boolean`).

### `protocolos` (`ProtocolosTable`)
Almacena los 67 campos técnicos de ensayos eléctricos, resistencias, pérdidas, dimensiones y norma.
* **PK:** `idprotocolo` · **FKs:** `idtransformador` $\rightarrow$ `transformador`, `idusuario` $\rightarrow$ `usuario`
* **Campos destacados:** `codigo` (`A-XXXX-YY`), `frecuencia`, `refrigeracion`, `tensionserie`, `nba`, `claseaislamiento`, `i1`, `i2`, `temperaturadeensayo`, `conmutador`, `grupodeconexion`, `polaridad`, `resuv`/`resvw`/`reswu`/`proresuno`, `resxy`/`resyz`/`reszx`/`proresdos`, `iu`/`iv`/`iw`/`promedioi`, `pomedido`, `vcc`, `pcu`, `pcua85`, `i2r`, `i2ra85`, `impedancia`, `impedancia85`, `reg`, `ef`, `largotanque`/`anchotanque`/`altotanque`, `color`, `espesor`, `radiadores`, `fechaderegistro`, `estadoservicio`, `garantia`.

---

## 4. Constantes Oficiales del Dominio (`TrafoFlowConstants` y `CausasFalla`)

* **Servicios (`TrafoFlowConstants.SERVICIOS`):** `REPARACION`, `FABRICACION`, `MANTENIMIENTO`, `DADO DE BAJA`, `GARANTIA`, `DEVOLUCION`, `REVISION`, `RECONSTRUIDO`, `NUEVO`.
* **Tipos de Transformador (`TrafoFlowConstants.TIPOS_TRAFO`):** `CONVENCIONAL`, `CONV. - REPOT.`, `AUTOPROTEGIDO`, `SECO`, `PAD MOUNTED`, `POTENCIA`, `CONV. - VEGETAL`.
* **Causas de Falla (`CausasFalla.LISTA`):** 10 causales estandarizadas desde `"SIN FALLA / OPERATIVO"` hasta `"SOBRETENSION DE ORIGEN ATMOSFERICO O MANIOBRA"`.
