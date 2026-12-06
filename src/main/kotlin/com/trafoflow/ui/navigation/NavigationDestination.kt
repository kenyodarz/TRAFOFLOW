package com.trafoflow.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Secciones principales del sistema TRAFOFLOW (equivalente moderno de MENU_NUEVO).
 */
enum class NavigationDestination(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    LOTES(
        title = "Lotes y Entrada",
        subtitle = "Recepción de transformadores, lotes de producción y hojas de trabajo",
        icon = Icons.Outlined.Inventory2
    ),
    DESPACHOS(
        title = "Despachos",
        subtitle = "Preparación de despachos, asignación y seguimiento de entregas",
        icon = Icons.Outlined.LocalShipping
    ),
    REMISIONES(
        title = "Remisiones",
        subtitle = "Remisiones TRAFOFLOW y Consorcio (con y sin retorno) e impresión",
        icon = Icons.Outlined.Description
    ),
    PROTOCOLOS(
        title = "Protocolos",
        subtitle = "Protocolos de pruebas técnicas, fórmulas eléctricas y certificados",
        icon = Icons.Outlined.Verified
    ),
    CONTROL_TOTAL(
        title = "Control Total",
        subtitle = "Consulta general de planta, informes de producción y trazabilidad",
        icon = Icons.Outlined.Assessment
    ),
    CATALOGOS(
        title = "Catálogos y Config",
        subtitle = "Clientes, choferes, marcas, tensiones, herramientas, líquidos y firmas",
        icon = Icons.Outlined.Settings
    )
}
