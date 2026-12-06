package com.trafoflow.core.database

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.slf4j.LoggerFactory
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Configuración de conexión a PostgreSQL con Pool de Conexiones HikariCP y JetBrains Exposed.
 */
data class DbCredentials(
    val host: String = System.getenv("TRAFOFLOW_DB_HOST") ?: "localhost",
    val port: Int = System.getenv("TRAFOFLOW_DB_PORT")?.toIntOrNull() ?: 5432,
    val databaseName: String = System.getenv("TRAFOFLOW_DB_NAME") ?: "trafoflow",
    val user: String = System.getenv("TRAFOFLOW_DB_USER") ?: "postgres",
    val password: String = System.getenv("TRAFOFLOW_DB_PASS") ?: "postgres"
) {
    val jdbcUrl: String
        get() = "jdbc:postgresql://$host:$port/$databaseName"
}

sealed interface ConnectionStatus {
    data object Idle : ConnectionStatus
    data object Connecting : ConnectionStatus
    data class Connected(val url: String) : ConnectionStatus
    data class Error(val message: String) : ConnectionStatus
}

class DatabaseManager(
    private var credentials: DbCredentials = DbCredentials()
) {
    private val logger = LoggerFactory.getLogger(DatabaseManager::class.java)
    private var dataSource: HikariDataSource? = null
    private var database: Database? = null

    fun currentCredentials(): DbCredentials = credentials

    /**
     * Inicializa el pool de HikariCP, crea las tablas faltantes y siembra datos iniciales si la BD está vacía.
     */
    suspend fun connect(newCredentials: DbCredentials = credentials): ConnectionStatus =
        withContext(Dispatchers.IO) {
            try {
                credentials = newCredentials
                close()

                val creds = newCredentials
                val config = HikariConfig().apply {
                    jdbcUrl = creds.jdbcUrl
                    username = creds.user
                    password = creds.password
                    driverClassName = "org.postgresql.Driver"
                    maximumPoolSize = 10
                    minimumIdle = 2
                    connectionTimeout = 4000
                    validationTimeout = 2000
                    isAutoCommit = false
                    transactionIsolation = "TRANSACTION_READ_COMMITTED"
                    poolName = "TrafoFlow-HikariPool"
                }

                val ds = HikariDataSource(config)
                val db = Database.connect(ds)

                transaction(db) {
                    SchemaUtils.create(
                        UsuarioTable,
                        ClienteTable,
                        CiudadTable,
                        CiudadClienteTable,
                        ConductorTable,
                        MarcaTable,
                        HerramientaConsorcioTable,
                        TensionesTable,
                        LiquidoAislanteTable,
                        ReferenciaAceiteTable,
                        PersonalFirmasTable,
                        DespachoTable,
                        RemisionTable,
                        EntradaTable,
                        DiferenciasEntradaTable,
                        TransformadorTable,
                        ProtocolosTable
                    )
                    seedInitialDataIfEmpty()
                    seedExtraCatalogsIfEmpty()
                    ensureDefaultUsersExist()
                }

                dataSource = ds
                database = db
                logger.info("Conectado exitosamente a PostgreSQL en {}", credentials.jdbcUrl)
                ConnectionStatus.Connected("${credentials.host}:${credentials.port}/${credentials.databaseName}")
            } catch (e: Exception) {
                logger.warn("No se pudo conectar a PostgreSQL ({}): {}", credentials.jdbcUrl, e.message)
                ConnectionStatus.Error(e.message ?: "Error desconocido al conectar a PostgreSQL")
            }
        }

    /**
     * Siembra datos maestros reales de TRAFOFLOW cuando la base de datos local recién creada está vacía.
     */
    private fun seedInitialDataIfEmpty() {
        if (ClienteTable.selectAll().count() > 0L) return

        logger.info("Sembrando catálogo inicial y lote de demostración en la base de datos local trafoflow...")

        val idUser = UsuarioTable.insert {
            it[nombreUsuario] = "ALMACEN TRAFOFLOW"
            it[pass] = "trafoflow"
            it[pc] = "LOCALHOST"
            it[recordar] = true
        }[UsuarioTable.idUsuario]

        // Clientes principales
        val idEpm = ClienteTable.insert {
            it[nombreCliente] = "EMPRESAS PUBLICAS DE MEDELLIN S.A E.S.P"
            it[nitCliente] = "890904996-1"
        }[ClienteTable.idCliente]

        val idAire = ClienteTable.insert {
            it[nombreCliente] = "AIR-E S.A.S E.S.P"
            it[nitCliente] = "901380930-2"
        }[ClienteTable.idCliente]

        val idCaribemar = ClienteTable.insert {
            it[nombreCliente] = "CARIBEMAR DE LA COSTA S.A.S E.S.P"
            it[nitCliente] = "901380949-1"
        }[ClienteTable.idCliente]

        // Ciudades y relación Ciudad-Cliente
        val idMedellin = CiudadTable.insert {
            it[nombreCiudad] = "MEDELLIN"
            it[direccionCiudad] = "BODEGA CENTRAL EPM GUAYABAL"
            it[telefonoCiudad] = "6043808080"
        }[CiudadTable.idCiudad]

        val idBarranquilla = CiudadTable.insert {
            it[nombreCiudad] = "BARRANQUILLA"
            it[direccionCiudad] = "PLANTA NORTE VÍA 40"
            it[telefonoCiudad] = "6053611000"
        }[CiudadTable.idCiudad]

        val idCartagena = CiudadTable.insert {
            it[nombreCiudad] = "CARTAGENA"
            it[direccionCiudad] = "ZONA INDUSTRIAL MAMONAL"
            it[telefonoCiudad] = "6056685500"
        }[CiudadTable.idCiudad]

        CiudadClienteTable.insert {
            it[idCliente] = idEpm
            it[idCiudad] = idMedellin
        }
        CiudadClienteTable.insert {
            it[idCliente] = idAire
            it[idCiudad] = idBarranquilla
        }
        CiudadClienteTable.insert {
            it[idCliente] = idCaribemar
            it[idCiudad] = idCartagena
        }

        // Conductores
        val idConductor1 = ConductorTable.insert {
            it[cedulaConductor] = "72245890"
            it[nombreConductor] = "CARLOS ALBERTO MENDOZA"
        }[ConductorTable.idConductor]

        ConductorTable.insert {
            it[cedulaConductor] = "8490123"
            it[nombreConductor] = "JORGE LUIS PEREZ"
        }

        // Marcas oficiales de transformadores
        listOf("ABB", "SIEMENS", "MAGNETRON", "RYMEL", "TESLA", "SUNTEC", "TRAFOFLOW").forEach { m ->
            MarcaTable.insert {
                it[nombreMarca] = m
            }
        }

        // Tensiones frecuentes
        listOf(
            Triple("13200", "240", "120"),
            Triple("13200", "220", "127"),
            Triple("13800", "240", "120"),
            Triple("34500", "440", "254"),
            Triple("7620", "240", "120")
        ).forEach { (p, s, t) ->
            TensionesTable.insert {
                it[primario] = p
                it[secundario] = s
                it[terciario] = t
            }
        }

        // Herramientas Consorcio
        HerramientaConsorcioTable.insert {
            it[nombreHerramienta] = "EQUIPO DE FILTRADO DE ACEITE DIELECTRICO"
            it[tipoHerramienta] = "MAQUINARIA PLANTA"
            it[codigoHerramienta] = "HC-001"
        }
        HerramientaConsorcioTable.insert {
            it[nombreHerramienta] = "MEGGER MEDIDOR DE AISLAMIENTO 5KV"
            it[tipoHerramienta] = "LABORATORIO"
            it[codigoHerramienta] = "HC-002"
        }

        // Despacho y Remisión inicial de ejemplo
        val idDesp1 = DespachoTable.insert {
            it[noDespacho] = "DESP-2026-001"
            it[fechaDespacho] = LocalDateTime.now()
            it[idCliente] = idEpm
            it[estadoDespacho] = false
            it[descripcionDespacho] = "DESPACHO PARCIAL LOTE EPM-01"
            it[idUsuario] = idUser
        }[DespachoTable.idDespacho]

        val idRem1 = RemisionTable.insert {
            it[idDespacho] = idDesp1
            it[idCliente] = idEpm
            it[numeroRemision] = "TF-1001"
            it[fechaRemision] = LocalDate.now()
            it[fechaCreacion] = LocalDateTime.now()
            it[ciudadRemision] = "MEDELLIN"
            it[destinoRemision] = "BODEGA CENTRAL EPM GUAYABAL"
            it[conductorRemision] = "CARLOS ALBERTO MENDOZA"
            it[cedulaRemision] = "72245890"
            it[placaRemision] = "SXT-842"
            it[telefonoRemision] = "6043808080"
            it[contratoRemision] = "CT-2026-EPM-99"
            it[centroDeCostosRemision] = "CC-010"
            it[tipoRemision] = "CON RETORNO"
            it[empresaRemision] = "TRAFOFLOW"
            it[servicioRemision] = "REPARACION"
            it[facturaNumero] = "FE-9012"
            it[estado] = true
        }[RemisionTable.idRemision]

        // Lote de Entrada inicial con 4 transformadores
        val idEntrada1 = EntradaTable.insert {
            it[idCliente] = idEpm
            it[idCiudad] = idMedellin
            it[idConductor] = idConductor1
            it[idUsuario] = idUser
            it[idEntradaAlmacen] = "EA-2026-01"
            it[nombrePc] = "LOCALHOST"
            it[lote] = "LOTE-001-2026"
            it[contrato] = "CT-2026-EPM-99"
            it[op] = "4501"
            it[centroDeCostos] = "CC-010"
            it[fechaRecepcion] = LocalDate.now()
            it[fechaRegistrado] = LocalDateTime.now()
            it[estado] = true
            it[observacion] = "LOTE INICIAL DE TRANSFORMADORES DE DISTRIBUCIÓN"
            it[placaVehiculo] = "SXT-842"
            it[nuevo] = false
            it[representante] = "ING. ROBERTO GOMEZ"
        }[EntradaTable.idEntrada]

        val trafosSeed = listOf(
            Triple("20261001", "ABB", 15.0 to 1),
            Triple("20261002", "MAGNETRON", 25.0 to 1),
            Triple("20261003", "SIEMENS", 45.0 to 3),
            Triple("20261004", "RYMEL", 75.0 to 3)
        )

        var firstTrafoId = 0
        trafosSeed.forEachIndexed { index, (serie, marcaNombre, kvaFase) ->
            val (kvaVal, faseVal) = kvaFase
            val entregado = index == 0
            val tId = TransformadorTable.insert {
                it[item] = index + 1
                it[numeroEmpresa] = "EPM-${100 + index}"
                it[numeroSerie] = serie
                it[marca] = marcaNombre
                it[kvaEntrada] = kvaVal
                it[kvaSalida] = kvaVal
                it[fase] = faseVal
                it[tpe] = 13200
                it[tse] = 240
                it[tte] = 120
                it[tps] = 13200
                it[tss] = 240
                it[tts] = 120
                it[aat] = "COBRE"
                it[abt] = "COBRE"
                it[hat] = "0"
                it[hbt] = "0"
                it[ci] = true
                it[ce] = true
                it[herraje] = "NORMAL"
                it[ano] = 2022
                it[peso] = (kvaVal * 8).toInt()
                it[aceite] = (kvaVal * 2.5).toInt()
                it[observacionEntrada] = "INGRESO NORMAL A PLANTA"
                it[servicioEntrada] = "REPARACION"
                it[servicioSalida] = "REPARACION"
                it[tipoTrafoEntrada] = "CONVENCIONAL"
                it[tipoTrafoSalida] = "CONVENCIONAL"
                it[estado] = if (entregado) "ENTREGADO" else "EN PLANTA"
                it[idEntrada] = idEntrada1
                it[idDespacho] = if (entregado) idDesp1 else null
                it[idRemision] = if (entregado) idRem1 else null
                it[causaDeFalla] = if (entregado) "SOBRECARGA" else null
            }[TransformadorTable.idTransformador]
            if (index == 0) firstTrafoId = tId
        }

        if (firstTrafoId > 0) {
            ProtocolosTable.insert {
                it[idTransformador] = firstTrafoId
                it[codigo] = "A-0001-26"
                it[frecuencia] = "400"
                it[refrigeracion] = "ONAN"
                it[tensionSerie] = "15/1.2"
                it[nba] = "95/30"
                it[claseAislamiento] = "Ao"
                it[i1] = "1.14"
                it[i2] = "62.50"
                it[temperaturaDeEnsayo] = "30.0"
                it[grupoDeConexion] = "Ii0"
                it[polaridad] = "SUSTRACTIVA"
                it[impedancia] = "3.000"
                it[impedancia85] = "3.15"
                it[reg] = "2.48"
                it[ef] = "97.62"
                it[fechaDeRegistro] = LocalDateTime.now()
                it[estadoServicio] = "REPARACION"
                it[idUsuario] = idUser
            }
        }
    }

    /**
     * Siembra los catálogos técnicos de Líquidos Aislantes, Referencias de Aceite y Personal de Firmas si están vacíos.
     */
    private fun seedExtraCatalogsIfEmpty() {
        if (LiquidoAislanteTable.selectAll().count() == 0L) {
            listOf("ACEITE MINERAL", "ACEITE VEGETAL", "SECO / RESINA").forEach { liq ->
                LiquidoAislanteTable.insert {
                    it[nombreLiquidoAislante] = liq
                }
            }
        }

        if (ReferenciaAceiteTable.selectAll().count() == 0L) {
            listOf("NYNAS NYTRO 10XN", "NYNAS NYTRO IZAR II", "SHELL DIALA S4 ZX-I", "FR3 ENVIROTEMP").forEach { ref ->
                ReferenciaAceiteTable.insert {
                    it[nombreReferenciaAceite] = ref
                }
            }
        }

        if (PersonalFirmasTable.selectAll().count() == 0L) {
            listOf(
                "GERENTE TECNICO" to "ING. CARLOS MARIO RESTREPO",
                "DIRECTOR DE PRODUCCION" to "ING. ANDRES FELIPE SALAZAR",
                "COORDINADORA ADMINISTRATIVA" to "DRA. LAURA VICTORIA GOMEZ",
                "ALMACEN" to "JUAN DAVID MONTOYA",
                "COORDINADORA DEL SIG" to "ING. NATALIA ANDREA OSPINA"
            ).forEach { (cargoVal, nombreVal) ->
                PersonalFirmasTable.insert {
                    it[cargo] = cargoVal
                    it[nombre] = nombreVal
                }
            }
        }
    }

    /**
     * Garantiza que siempre exista al menos un usuario operador en la tabla `usuario` para iniciar sesión.
     */
    private fun ensureDefaultUsersExist() {
        if (UsuarioTable.selectAll().count() == 0L) {
            UsuarioTable.insert {
                it[nombreUsuario] = "ALMACEN TRAFOFLOW"
                it[pass] = "trafoflow"
                it[pc] = "LOCALHOST"
                it[recordar] = true
            }
        }
    }

    fun close() {
        runCatching { dataSource?.close() }
        dataSource = null
        database = null
    }
}
