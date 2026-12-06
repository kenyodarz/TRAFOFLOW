package com.trafoflow.data.repository

import com.trafoflow.core.database.UsuarioTable
import com.trafoflow.domain.model.Usuario
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.net.Inet4Address

/**
 * Gestor reactivo de la sesión del usuario autenticado (equivalente moderno de Sesion.java).
 */
class SessionManager {
    private val _currentUser = MutableStateFlow<Usuario?>(null)
    val currentUser: StateFlow<Usuario?> = _currentUser.asStateFlow()

    val currentUserId: Int?
        get() = _currentUser.value?.idUsuario

    fun setSession(usuario: Usuario) {
        _currentUser.value = usuario
    }

    fun clearSession() {
        _currentUser.value = null
    }
}

/**
 * Repositorio de autenticación y gestión de sesiones por equipo (equivalente moderno de Login.java).
 */
class AuthRepository(
    private val sessionManager: SessionManager
) {

    private fun currentHostName(): String =
        runCatching { Inet4Address.getLocalHost().hostName }.getOrDefault("LOCALHOST")

    /**
     * Busca si el equipo actual tiene un usuario con `recordar = true` en PostgreSQL.
     */
    suspend fun getRememberedCredentials(): Result<Pair<String, String>?> = withContext(Dispatchers.IO) {
        runCatching {
            val host = currentHostName()
            transaction {
                val byHost = UsuarioTable
                    .selectAll()
                    .where { (UsuarioTable.pc eq host) and (UsuarioTable.recordar eq true) }
                    .firstOrNull()

                val target = byHost ?: UsuarioTable
                    .selectAll()
                    .where { UsuarioTable.recordar eq true }
                    .firstOrNull()

                target?.let { row ->
                    row[UsuarioTable.nombreUsuario] to row[UsuarioTable.pass]
                }
            }
        }
    }

    /**
     * Autentica al usuario contra la tabla `usuario` de PostgreSQL.
     */
    suspend fun login(
        nombreUsuarioInput: String,
        passwordInput: String,
        recordarEnEsteEquipo: Boolean
    ): Result<Usuario> = withContext(Dispatchers.IO) {
        runCatching {
            val userClean = nombreUsuarioInput.trim()
            val passClean = passwordInput.trim()
            val host = currentHostName()

            transaction {
                val row = UsuarioTable
                    .selectAll()
                    .where {
                        (UsuarioTable.nombreUsuario eq userClean) and
                            (UsuarioTable.pass eq passClean)
                    }
                    .firstOrNull()
                    ?: error("Usuario o contraseña incorrectos.")

                val id = row[UsuarioTable.idUsuario]

                UsuarioTable.update({ UsuarioTable.idUsuario eq id }) {
                    it[pc] = host
                    it[recordar] = recordarEnEsteEquipo
                }

                val usuario = Usuario(
                    idUsuario = id,
                    nombreUsuario = row[UsuarioTable.nombreUsuario],
                    pc = host,
                    recordar = recordarEnEsteEquipo
                )
                sessionManager.setSession(usuario)
                usuario
            }
        }
    }

    /**
     * Registra un nuevo usuario operador de planta si aún no existe.
     */
    suspend fun registrarUsuario(nombre: String, password: String): Result<Usuario> =
        withContext(Dispatchers.IO) {
            runCatching {
                val userClean = nombre.trim().uppercase()
                val passClean = password.trim()
                val host = currentHostName()

                transaction {
                    val exists = UsuarioTable
                        .selectAll()
                        .where { UsuarioTable.nombreUsuario eq userClean }
                        .count() > 0L

                    if (exists) {
                        error("El usuario '$userClean' ya existe.")
                    }

                    val newId = UsuarioTable.insert {
                        it[nombreUsuario] = userClean
                        it[pass] = passClean
                        it[pc] = host
                        it[recordar] = true
                    }[UsuarioTable.idUsuario]

                    val usuario = Usuario(
                        idUsuario = newId,
                        nombreUsuario = userClean,
                        pc = host,
                        recordar = true
                    )
                    sessionManager.setSession(usuario)
                    usuario
                }
            }
        }

    fun logout() {
        sessionManager.clearSession()
    }
}
