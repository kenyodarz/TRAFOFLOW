package com.trafoflow.core.database

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.date
import org.jetbrains.exposed.v1.javatime.datetime

/**
 * Definición tipada de las tablas existentes en la base de datos PostgreSQL de TRAFOFLOW.
 * Se conservan exactamente los nombres de tablas y columnas usados en producción.
 */
object UsuarioTable : Table("usuario") {
    val idUsuario = integer("idusuario").autoIncrement()
    val nombreUsuario = varchar("nombreusuario", 150)
    val pass = varchar("pass", 150)
    val pc = varchar("pc", 150).nullable()
    val recordar = bool("recordar").default(false)

    override val primaryKey = PrimaryKey(idUsuario)
}

object ClienteTable : Table("cliente") {
    val idCliente = integer("idcliente").autoIncrement()
    val nombreCliente = varchar("nombrecliente", 200)
    val nitCliente = varchar("nitcliente", 100).nullable()

    override val primaryKey = PrimaryKey(idCliente)
}

object CiudadTable : Table("ciudad") {
    val idCiudad = integer("idciudad").autoIncrement()
    val nombreCiudad = varchar("nombreciudad", 150)
    val direccionCiudad = varchar("direccionciudad", 250).nullable()
    val telefonoCiudad = varchar("telefonociudad", 100).nullable()

    override val primaryKey = PrimaryKey(idCiudad)
}

object CiudadClienteTable : Table("ciudadcliente") {
    val idCiudad = integer("idciudad").references(CiudadTable.idCiudad)
    val idCliente = integer("idcliente").references(ClienteTable.idCliente)
}

object ConductorTable : Table("conductor") {
    val idConductor = integer("idconductor").autoIncrement()
    val cedulaConductor = varchar("cedulaconductor", 100)
    val nombreConductor = varchar("nombreconductor", 200)

    override val primaryKey = PrimaryKey(idConductor)
}

object MarcaTable : Table("marca") {
    val idMarca = integer("idmarca").autoIncrement()
    val nombreMarca = varchar("nombremarca", 150)

    override val primaryKey = PrimaryKey(idMarca)
}

object HerramientaConsorcioTable : Table("herramientaconsorcio") {
    val idHerramienta = integer("idherramienta").autoIncrement()
    val nombreHerramienta = varchar("nombreherramienta", 200)
    val tipoHerramienta = varchar("tipoherramienta", 150).nullable()
    val codigoHerramienta = varchar("codigoherramienta", 100).nullable()

    override val primaryKey = PrimaryKey(idHerramienta)
}

object TensionesTable : Table("tensiones") {
    val id = integer("id").autoIncrement()
    val primario = varchar("primario", 50)
    val secundario = varchar("secundario", 50)
    val terciario = varchar("terciario", 50)

    override val primaryKey = PrimaryKey(id)
}

object LiquidoAislanteTable : Table("liquidoaislantetransformador") {
    val idLiquidoAislante = integer("id_liquidoaislante").autoIncrement()
    val nombreLiquidoAislante = varchar("nombre_liquidoaislante", 150)

    override val primaryKey = PrimaryKey(idLiquidoAislante)
}

object ReferenciaAceiteTable : Table("referenciadeaceite") {
    val idReferenciaAceite = integer("id_referenciaaceite").autoIncrement()
    val nombreReferenciaAceite = varchar("nombre_referenciaaceite", 150)

    override val primaryKey = PrimaryKey(idReferenciaAceite)
}

object PersonalFirmasTable : Table("personal") {
    val idPersonal = integer("idpersonal").autoIncrement()
    val nombre = varchar("nombre", 200)
    val cargo = varchar("cargo", 150)

    override val primaryKey = PrimaryKey(idPersonal)
}

object DespachoTable : Table("despacho") {
    val idDespacho = integer("iddespacho").autoIncrement()
    val noDespacho = varchar("nodespacho", 100).nullable()
    val fechaDespacho = datetime("fecha_despacho").nullable()
    val idCliente = integer("idcliente").references(ClienteTable.idCliente)
    val estadoDespacho = bool("estado_despacho").default(false)
    val descripcionDespacho = text("descripcion_despacho").nullable()
    val idUsuario = integer("idusuario").references(UsuarioTable.idUsuario).nullable()

    override val primaryKey = PrimaryKey(idDespacho)
}

object RemisionTable : Table("remision") {
    val idRemision = integer("idremision").autoIncrement()
    val idDespacho = integer("iddespacho").nullable()
    val idCliente = integer("idcliente").references(ClienteTable.idCliente)
    val numeroRemision = varchar("numero_remision", 100).nullable()
    val fechaRemision = date("fecha_remision").nullable()
    val fechaCreacion = datetime("fechacreacion").nullable()
    val ciudadRemision = varchar("ciudad_remision", 150).nullable()
    val destinoRemision = varchar("destino_remision", 250).nullable()
    val conductorRemision = varchar("conductor_remision", 200).nullable()
    val cedulaRemision = varchar("cedula_remision", 100).nullable()
    val placaRemision = varchar("placa_remision", 100).nullable()
    val telefonoRemision = varchar("telefono_remision", 100).nullable()
    val contratoRemision = varchar("contrato_remision", 150).nullable()
    val centroDeCostosRemision = varchar("centrodecostos_remision", 150).nullable()
    val tipoRemision = varchar("tipo_remision", 100).nullable()
    val empresaRemision = varchar("empresa_remision", 100).nullable()
    val servicioRemision = varchar("servicio_remision", 100).nullable()
    val facturaNumero = varchar("factura_numero", 100).nullable()
    val estado = bool("estado").default(true)

    override val primaryKey = PrimaryKey(idRemision)
}

object EntradaTable : Table("entrada") {
    val idEntrada = integer("identrada").autoIncrement()
    val idCliente = integer("idcliente").references(ClienteTable.idCliente)
    val idCiudad = integer("idciudad").references(CiudadTable.idCiudad)
    val idConductor = integer("idconductor").references(ConductorTable.idConductor)
    val idUsuario = integer("idusuario").references(UsuarioTable.idUsuario).nullable()
    val idEntradaAlmacen = varchar("identradaalmacen", 100).nullable()
    val nombrePc = varchar("nombrepc", 150).nullable()
    val lote = varchar("lote", 150)
    val contrato = varchar("contrato", 150).nullable()
    val op = varchar("op", 100).nullable()
    val centroDeCostos = varchar("centrodecostos", 150).nullable()
    val fechaRecepcion = date("fecharecepcion").nullable()
    val fechaRegistrado = datetime("fecharegistrado").nullable()
    val fechaActualizado = datetime("fechaactualizado").nullable()
    val fechaLiberado = datetime("fechaliberado").nullable()
    val estado = bool("estado").default(false)
    val observacion = text("observacion").nullable()
    val placaVehiculo = varchar("placavehiculo", 100).nullable()
    val nuevo = bool("nuevo").default(false)
    val representante = varchar("representante", 200).nullable()

    override val primaryKey = PrimaryKey(idEntrada)
}

object DiferenciasEntradaTable : Table("diferenciasentrada") {
    val idDiferencia = integer("iddiferencia").autoIncrement()
    val idEntrada = integer("identrada").references(EntradaTable.idEntrada)
    val descripcion = text("descripcion")

    override val primaryKey = PrimaryKey(idDiferencia)
}

object TransformadorTable : Table("transformador") {
    val idTransformador = integer("idtransformador").autoIncrement()
    val item = integer("item").default(1)
    val numeroEmpresa = varchar("numeroempresa", 100).nullable()
    val numeroSerie = varchar("numeroserie", 100)
    val marca = varchar("marca", 150).nullable()
    val kvaEntrada = double("kvaentrada").default(0.0)
    val kvaSalida = double("kvasalida").default(0.0)
    val fase = integer("fase").default(1)
    val tpe = integer("tpe").default(0)
    val tse = integer("tse").default(0)
    val tte = integer("tte").default(0)
    val tps = integer("tps").default(0)
    val tss = integer("tss").default(0)
    val tts = integer("tts").default(0)
    val aat = varchar("aat", 100).nullable()
    val abt = varchar("abt", 100).nullable()
    val hat = varchar("hat", 100).nullable()
    val hbt = varchar("hbt", 100).nullable()
    val ci = bool("ci").default(false)
    val ce = bool("ce").default(false)
    val herraje = varchar("herraje", 100).nullable()
    val ano = integer("ano").default(0)
    val peso = integer("peso").default(0)
    val aceite = integer("aceite").default(0)
    val observacionEntrada = text("observacionentrada").nullable()
    val observacionSalida = text("observacionsalida").nullable()
    val servicioEntrada = varchar("servicioentrada", 100).nullable()
    val servicioSalida = varchar("serviciosalida", 100).nullable()
    val tipoTrafoEntrada = varchar("tipotrafoentrada", 100).nullable()
    val tipoTrafoSalida = varchar("tipotrafosalida", 100).nullable()
    val estado = varchar("estado", 100).default("EN PLANTA")
    val idEntrada = integer("identrada").references(EntradaTable.idEntrada)
    val idDespacho = integer("iddespacho").references(DespachoTable.idDespacho).nullable()
    val idRemision = integer("idremision").references(RemisionTable.idRemision).nullable()
    val causaDeFalla = text("causadefalla").nullable()

    override val primaryKey = PrimaryKey(idTransformador)
}

object ProtocolosTable : Table("protocolos") {
    val idProtocolo = integer("idprotocolo").autoIncrement()
    val idTransformador = integer("idtransformador").references(TransformadorTable.idTransformador)
    val codigo = varchar("codigo", 100)
    val frecuencia = varchar("frecuencia", 50).nullable()
    val refrigeracion = varchar("refrigeracion", 50).nullable()
    val tensionSerie = varchar("tensionserie", 50).nullable()
    val nba = varchar("nba", 50).nullable()
    val calentamientoDevanado = varchar("calentamientodevanado", 50).nullable()
    val claseAislamiento = varchar("claseaislamiento", 50).nullable()
    val alturaDiseno = varchar("alturadiseno", 50).nullable()
    val derivacionPrimaria = varchar("derivacionprimaria", 50).nullable()
    val i1 = varchar("i1", 50).nullable()
    val i2 = varchar("i2", 50).nullable()
    val temperaturaDeEnsayo = varchar("temperaturadeensayo", 50).nullable()
    val conmutador = varchar("conmutador", 50).nullable()
    val liquidoAislante = varchar("liquidoaislante", 100).nullable()
    val referenciaDeAceite = varchar("referenciadeaceite", 100).nullable()
    val tensionDeRuptura = varchar("tensionderuptura", 50).nullable()
    val metodo = varchar("metodo", 100).nullable()
    val tiempoRalt = varchar("tiemporalt", 50).nullable()
    val tensionDePrueba = varchar("tensiondeprueba", 50).nullable()
    val atContraBt = varchar("atcontrabt", 50).nullable()
    val atContraTierra = varchar("atcontratierra", 50).nullable()
    val btContraTierra = varchar("btcontratierra", 50).nullable()
    val grupoDeConexion = varchar("grupodeconexion", 50).nullable()
    val polaridad = varchar("polaridad", 50).nullable()
    val resUv = varchar("resuv", 50).nullable()
    val resVw = varchar("resvw", 50).nullable()
    val resWu = varchar("reswu", 50).nullable()
    val proResUno = varchar("proresuno", 50).nullable()
    val materialConductorAlta = varchar("materialconductoralta", 50).nullable()
    val resXy = varchar("resxy", 50).nullable()
    val resYz = varchar("resyz", 50).nullable()
    val resZx = varchar("reszx", 50).nullable()
    val proResDos = varchar("proresdos", 50).nullable()
    val materialConductorBaja = varchar("materialconductorbaja", 50).nullable()
    val iu = varchar("iu", 50).nullable()
    val iv = varchar("iv", 50).nullable()
    val iw = varchar("iw", 50).nullable()
    val promedioI = varchar("promedioi", 50).nullable()
    val ioGarantizado = varchar("iogarantizado", 50).nullable()
    val poMedido = varchar("pomedido", 50).nullable()
    val poGarantizado = varchar("pogarantizado", 50).nullable()
    val vcc = varchar("vcc", 50).nullable()
    val pcu = varchar("pcu", 50).nullable()
    val pcuA85 = varchar("pcua85", 50).nullable()
    val pcuGarantizado = varchar("pcugarantizado", 50).nullable()
    val i2r = varchar("i2r", 50).nullable()
    val i2rA85 = varchar("i2ra85", 50).nullable()
    val impedancia = varchar("impedancia", 50).nullable()
    val impedancia85 = varchar("impedancia85", 50).nullable()
    val impedanciaGarantizada = varchar("impedanciagarantizada", 50).nullable()
    val reg = varchar("reg", 50).nullable()
    val ef = varchar("ef", 50).nullable()
    val largoTanque = varchar("largotanque", 50).nullable()
    val anchoTanque = varchar("anchotanque", 50).nullable()
    val altoTanque = varchar("altotanque", 50).nullable()
    val color = varchar("color", 50).nullable()
    val espesor = varchar("espesor", 50).nullable()
    val radiadores = varchar("radiadores", 50).nullable()
    val largoRadiador = varchar("largoradiador", 50).nullable()
    val altoRadiador = varchar("altoradiador", 50).nullable()
    val observaciones = text("observaciones").nullable()
    val fechaDeRegistro = datetime("fechaderegistro").nullable()
    val estadoServicio = varchar("estadoservicio", 100).nullable()
    val garantia = bool("garantia").default(false)
    val idUsuario = integer("idusuario").references(UsuarioTable.idUsuario).nullable()

    override val primaryKey = PrimaryKey(idProtocolo)
}
