package com.trafoflow.core.utils

import com.trafoflow.core.database.DbCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Gestor moderno de copias de seguridad de PostgreSQL (`pg_dump.exe`) en Kotlin.
 * Corrige el bug de Backup.java (que usaba la versión del driver JDBC 42.x como ruta de carpeta)
 * buscando dinámicamente la instalación real de PostgreSQL (17, 16, 15, etc.) en el sistema.
 */
object PostgresBackupManager {

    fun findPgDumpExecutable(): File? {
        val pgBaseDir = File("C:\\Program Files\\PostgreSQL")
        if (pgBaseDir.exists() && pgBaseDir.isDirectory) {
            val found = pgBaseDir.listFiles()
                ?.filter { it.isDirectory }
                ?.sortedByDescending { it.name.toIntOrNull() ?: 0 }
                ?.map { File(it, "bin\\pg_dump.exe") }
                ?.firstOrNull { it.exists() }
            if (found != null) return found
        }
        return null
    }

    suspend fun generarBackup(credentials: DbCredentials): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val pgDump = findPgDumpExecutable()
                ?: error("No se encontró pg_dump.exe en C:\\Program Files\\PostgreSQL\\*\\bin")

            val backupDir = File(System.getProperty("user.dir"), "BK")
            if (!backupDir.exists()) {
                backupDir.mkdirs()
            }

            val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"))
            val outputFile = File(backupDir, "TRAFOFLOW_${credentials.databaseName}_$timestamp.backup")

            val pb = ProcessBuilder(
                pgDump.absolutePath,
                "--host", credentials.host,
                "--port", credentials.port.toString(),
                "--username", credentials.user,
                "--no-password",
                "--format", "custom",
                "--blobs",
                "--file", outputFile.absolutePath,
                credentials.databaseName
            )
            pb.environment()["PGPASSWORD"] = credentials.password
            pb.redirectErrorStream(true)

            val process = pb.start()
            val outputLog = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()

            if (exitCode != 0) {
                error("pg_dump finalizó con código $exitCode: $outputLog")
            }

            outputFile
        }
    }
}
