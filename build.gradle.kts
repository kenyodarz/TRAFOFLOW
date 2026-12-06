import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.compose") version "2.4.21"
    id("org.jetbrains.compose") version "1.12.2"
}

group = "com.trafoflow"
version = "1.0.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_25)
        freeCompilerArgs.add("-Xjsr305=strict")
    }
}

dependencies {
    // Compose Multiplatform Desktop + Material 3
    @Suppress("DEPRECATION")
    implementation(compose.desktop.currentOs)
    @Suppress("DEPRECATION")
    implementation(compose.material3)
    @Suppress("DEPRECATION")
    implementation(compose.materialIconsExtended)
    @Suppress("DEPRECATION")
    implementation(compose.components.resources)

    // Lifecycle & ViewModel para Compose Multiplatform
    implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0")

    // Coroutines (Core + Swing/AWT Main Dispatcher para Desktop)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.11.0")

    // Inyección de Dependencias (Koin)
    implementation("io.insert-koin:koin-core:4.2.2")
    implementation("io.insert-koin:koin-compose:4.2.2")
    implementation("io.insert-koin:koin-compose-viewmodel:4.2.2")

    // Base de Datos: JetBrains Exposed 1.6.1 + HikariCP 7.1.0 + PostgreSQL 42.7.15
    val exposedVersion = "1.6.1"
    implementation("org.jetbrains.exposed:exposed-core:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-dao:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-jdbc:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-java-time:$exposedVersion")
    implementation("com.zaxxer:HikariCP:7.1.0")
    implementation("org.postgresql:postgresql:42.7.15")

    // Reportes PDF (OpenPDF 3.0.6) y Excel (Apache POI 6.0.0)
    implementation("com.github.librepdf:openpdf:3.0.6")
    implementation("org.apache.poi:poi:6.0.0")
    implementation("org.apache.poi:poi-ooxml:6.0.0")

    // Logging moderno (SLF4J + Logback 1.6.8)
    implementation("ch.qos.logback:logback-classic:1.6.8")

    // Testing
    testImplementation(kotlin("test"))
}

compose.desktop {
    application {
        mainClass = "com.trafoflow.MainKt"
        javaHome = "C:/Program Files/Amazon Corretto/jdk25.0.4_10"
        jvmArgs += listOf("--enable-native-access=ALL-UNNAMED")

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Deb)
            includeAllModules = true
            packageName = "TrafoFlow"
            packageVersion = "1.0.0"
            description = "Sistema de Gestión de Planta de Transformadores TRAFOFLOW"
            vendor = "TrafoFlow Engineering"

            windows {
                menuGroup = "TrafoFlow Engineering"
                shortcut = true
            }
        }
    }
}
