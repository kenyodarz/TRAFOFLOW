package com.trafoflow.data.repository

import com.trafoflow.core.database.*
import com.trafoflow.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

/**
 * Repositorio unificado de Catálogos Maestros y Usuarios usando JetBrains Exposed 1.6.1.
 * Todas las operaciones son parametrizadas (seguras contra inyección SQL) y corren en Dispatchers.IO.
 */
class CatalogRepository {

    // ===================== CLIENTES Y CIUDADES =====================

    suspend fun getClientes(): Result<List<Cliente>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                ClienteTable
                    .selectAll()
                    .orderBy(ClienteTable.nombreCliente to SortOrder.ASC)
                    .map { row ->
                        Cliente(
                            idCliente = row[ClienteTable.idCliente],
                            nombreCliente = row[ClienteTable.nombreCliente],
                            nitCliente = row[ClienteTable.nitCliente].orEmpty()
                        )
                    }
            }
        }
    }

    suspend fun addCliente(nombre: String, nit: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                ClienteTable.insert {
                    it[nombreCliente] = nombre.trim().uppercase()
                    it[nitCliente] = nit.trim()
                }[ClienteTable.idCliente]
            }
        }
    }

    suspend fun updateCliente(cliente: Cliente): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                ClienteTable.update({ ClienteTable.idCliente eq cliente.idCliente }) {
                    it[nombreCliente] = cliente.nombreCliente.trim().uppercase()
                    it[nitCliente] = cliente.nitCliente.trim()
                }
            }
        }
    }

    suspend fun getCiudadesByCliente(idCliente: Int): Result<List<Ciudad>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                (CiudadTable innerJoin CiudadClienteTable)
                    .selectAll()
                    .where { CiudadClienteTable.idCliente eq idCliente }
                    .orderBy(CiudadTable.nombreCiudad to SortOrder.ASC)
                    .map { row ->
                        Ciudad(
                            idCiudad = row[CiudadTable.idCiudad],
                            nombreCiudad = row[CiudadTable.nombreCiudad],
                            direccionCiudad = row[CiudadTable.direccionCiudad].orEmpty(),
                            telefonoCiudad = row[CiudadTable.telefonoCiudad].orEmpty()
                        )
                    }
            }
        }
    }

    suspend fun addCiudadForCliente(
        idCliente: Int,
        nombre: String,
        direccion: String,
        telefono: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                val newCiudadId = CiudadTable.insert {
                    it[nombreCiudad] = nombre.trim().uppercase()
                    it[direccionCiudad] = direccion.trim().uppercase()
                    it[telefonoCiudad] = telefono.trim()
                }[CiudadTable.idCiudad]

                CiudadClienteTable.insert {
                    it[CiudadClienteTable.idCiudad] = newCiudadId
                    it[CiudadClienteTable.idCliente] = idCliente
                }
                newCiudadId
            }
        }
    }

    // ===================== CONDUCTORES (CHOFERES) =====================

    suspend fun getConductores(): Result<List<Conductor>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                ConductorTable
                    .selectAll()
                    .orderBy(ConductorTable.nombreConductor to SortOrder.ASC)
                    .map { row ->
                        Conductor(
                            idConductor = row[ConductorTable.idConductor],
                            cedulaConductor = row[ConductorTable.cedulaConductor],
                            nombreConductor = row[ConductorTable.nombreConductor]
                        )
                    }
            }
        }
    }

    suspend fun addConductor(cedula: String, nombre: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                ConductorTable.insert {
                    it[cedulaConductor] = cedula.trim()
                    it[nombreConductor] = nombre.trim().uppercase()
                }[ConductorTable.idConductor]
            }
        }
    }

    suspend fun deleteConductor(idConductor: Int): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                ConductorTable.deleteWhere { ConductorTable.idConductor eq idConductor }
            }
        }
    }

    // ===================== MARCAS DE TRANSFORMADORES =====================

    suspend fun getMarcas(): Result<List<Marca>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                MarcaTable
                    .selectAll()
                    .orderBy(MarcaTable.nombreMarca to SortOrder.ASC)
                    .map { row ->
                        Marca(
                            idMarca = row[MarcaTable.idMarca],
                            nombreMarca = row[MarcaTable.nombreMarca]
                        )
                    }
            }
        }
    }

    suspend fun addMarca(nombre: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                MarcaTable.insert {
                    it[nombreMarca] = nombre.trim().uppercase()
                }[MarcaTable.idMarca]
            }
        }
    }

    suspend fun deleteMarca(idMarca: Int): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                MarcaTable.deleteWhere { MarcaTable.idMarca eq idMarca }
            }
        }
    }

    // ===================== HERRAMIENTAS CONSORCIO =====================

    suspend fun getHerramientas(): Result<List<HerramientaConsorcio>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                HerramientaConsorcioTable
                    .selectAll()
                    .orderBy(HerramientaConsorcioTable.nombreHerramienta to SortOrder.ASC)
                    .map { row ->
                        HerramientaConsorcio(
                            idHerramienta = row[HerramientaConsorcioTable.idHerramienta],
                            nombreHerramienta = row[HerramientaConsorcioTable.nombreHerramienta],
                            tipoHerramienta = row[HerramientaConsorcioTable.tipoHerramienta].orEmpty(),
                            codigoHerramienta = row[HerramientaConsorcioTable.codigoHerramienta].orEmpty()
                        )
                    }
            }
        }
    }

    suspend fun addHerramienta(nombre: String, tipo: String, codigo: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                transaction {
                    HerramientaConsorcioTable.insert {
                        it[nombreHerramienta] = nombre.trim().uppercase()
                        it[tipoHerramienta] = tipo.trim().uppercase()
                        it[codigoHerramienta] = codigo.trim().uppercase()
                    }[HerramientaConsorcioTable.idHerramienta]
                }
            }
        }

    suspend fun deleteHerramienta(idHerramienta: Int): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                HerramientaConsorcioTable.deleteWhere { HerramientaConsorcioTable.idHerramienta eq idHerramienta }
            }
        }
    }

    // ===================== TENSIONES, LÍQUIDOS AISLANTES Y REFERENCIAS DE ACEITE =====================

    suspend fun getTensiones(): Result<List<TensionCatalogo>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                TensionesTable
                    .selectAll()
                    .orderBy(TensionesTable.id to SortOrder.ASC)
                    .map { row ->
                        TensionCatalogo(
                            id = row[TensionesTable.id],
                            primario = row[TensionesTable.primario],
                            secundario = row[TensionesTable.secundario],
                            terciario = row[TensionesTable.terciario]
                        )
                    }
            }
        }
    }

    suspend fun addTension(primario: String, secundario: String, terciario: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                transaction {
                    TensionesTable.insert {
                        it[TensionesTable.primario] = primario.trim()
                        it[TensionesTable.secundario] = secundario.trim()
                        it[TensionesTable.terciario] = terciario.trim().ifBlank { "0" }
                    }[TensionesTable.id]
                }
            }
        }

    suspend fun deleteTension(id: Int): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                TensionesTable.deleteWhere { TensionesTable.id eq id }
            }
        }
    }

    suspend fun getLiquidosAislantes(): Result<List<LiquidoAislante>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                LiquidoAislanteTable
                    .selectAll()
                    .orderBy(LiquidoAislanteTable.nombreLiquidoAislante to SortOrder.ASC)
                    .map { row ->
                        LiquidoAislante(
                            idLiquido = row[LiquidoAislanteTable.idLiquidoAislante],
                            nombreLiquido = row[LiquidoAislanteTable.nombreLiquidoAislante]
                        )
                    }
            }
        }
    }

    suspend fun addLiquidoAislante(nombre: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                LiquidoAislanteTable.insert {
                    it[nombreLiquidoAislante] = nombre.trim().uppercase()
                }[LiquidoAislanteTable.idLiquidoAislante]
            }
        }
    }

    suspend fun deleteLiquidoAislante(idLiquido: Int): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                LiquidoAislanteTable.deleteWhere { LiquidoAislanteTable.idLiquidoAislante eq idLiquido }
            }
        }
    }

    suspend fun getReferenciasAceite(): Result<List<ReferenciaAceite>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                ReferenciaAceiteTable
                    .selectAll()
                    .orderBy(ReferenciaAceiteTable.nombreReferenciaAceite to SortOrder.ASC)
                    .map { row ->
                        ReferenciaAceite(
                            idReferencia = row[ReferenciaAceiteTable.idReferenciaAceite],
                            nombreReferencia = row[ReferenciaAceiteTable.nombreReferenciaAceite]
                        )
                    }
            }
        }
    }

    suspend fun addReferenciaAceite(nombre: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                ReferenciaAceiteTable.insert {
                    it[nombreReferenciaAceite] = nombre.trim().uppercase()
                }[ReferenciaAceiteTable.idReferenciaAceite]
            }
        }
    }

    suspend fun deleteReferenciaAceite(idReferencia: Int): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                ReferenciaAceiteTable.deleteWhere { ReferenciaAceiteTable.idReferenciaAceite eq idReferencia }
            }
        }
    }

    // ===================== PERSONAL DE FIRMAS AUTORIZADAS =====================

    suspend fun getPersonalFirmas(): Result<List<PersonalFirma>> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                PersonalFirmasTable
                    .selectAll()
                    .orderBy(PersonalFirmasTable.idPersonal to SortOrder.ASC)
                    .map { row ->
                        PersonalFirma(
                            idPersonal = row[PersonalFirmasTable.idPersonal],
                            nombre = row[PersonalFirmasTable.nombre],
                            cargo = row[PersonalFirmasTable.cargo]
                        )
                    }
            }
        }
    }

    suspend fun addOrUpdatePersonalFirma(cargo: String, nombre: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                transaction {
                    val existing = PersonalFirmasTable
                        .selectAll()
                        .where { PersonalFirmasTable.cargo eq cargo.trim().uppercase() }
                        .firstOrNull()

                    if (existing != null) {
                        val id = existing[PersonalFirmasTable.idPersonal]
                        PersonalFirmasTable.update({ PersonalFirmasTable.idPersonal eq id }) {
                            it[PersonalFirmasTable.nombre] = nombre.trim().uppercase()
                        }
                        id
                    } else {
                        PersonalFirmasTable.insert {
                            it[PersonalFirmasTable.cargo] = cargo.trim().uppercase()
                            it[PersonalFirmasTable.nombre] = nombre.trim().uppercase()
                        }[PersonalFirmasTable.idPersonal]
                    }
                }
            }
        }

    suspend fun deletePersonalFirma(idPersonal: Int): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            transaction {
                PersonalFirmasTable.deleteWhere { PersonalFirmasTable.idPersonal eq idPersonal }
            }
        }
    }
}
