package com.trafoflow.domain.model

data class Usuario(
    val idUsuario: Int,
    val nombreUsuario: String,
    val pc: String? = null,
    val recordar: Boolean = false
)

data class Cliente(
    val idCliente: Int,
    val nombreCliente: String,
    val nitCliente: String
)

data class Ciudad(
    val idCiudad: Int,
    val nombreCiudad: String,
    val direccionCiudad: String,
    val telefonoCiudad: String
)

data class Conductor(
    val idConductor: Int,
    val cedulaConductor: String,
    val nombreConductor: String
)

data class Marca(
    val idMarca: Int,
    val nombreMarca: String
)

data class HerramientaConsorcio(
    val idHerramienta: Int,
    val nombreHerramienta: String,
    val tipoHerramienta: String,
    val codigoHerramienta: String
)

data class TensionCatalogo(
    val id: Int,
    val primario: String,
    val secundario: String,
    val terciario: String
) {
    val formatted: String
        get() = "$primario/$secundario/$terciario"
}

data class LiquidoAislante(
    val idLiquido: Int,
    val nombreLiquido: String
)

data class ReferenciaAceite(
    val idReferencia: Int,
    val nombreReferencia: String
)

data class PersonalFirma(
    val idPersonal: Int,
    val nombre: String,
    val cargo: String
)
