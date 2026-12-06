package com.trafoflow.di

import com.trafoflow.core.database.DatabaseManager
import com.trafoflow.data.repository.AuthRepository
import com.trafoflow.data.repository.CatalogRepository
import com.trafoflow.data.repository.LogisticaRepository
import com.trafoflow.data.repository.LotesRepository
import com.trafoflow.data.repository.ProtocolosRepository
import com.trafoflow.data.repository.SessionManager
import com.trafoflow.ui.navigation.MainShellViewModel
import com.trafoflow.ui.screens.catalogos.CatalogosViewModel
import com.trafoflow.ui.screens.control.ControlTotalViewModel
import com.trafoflow.ui.screens.despachos.DespachosViewModel
import com.trafoflow.ui.screens.lotes.LotesViewModel
import com.trafoflow.ui.screens.protocolos.ProtocolosViewModel
import com.trafoflow.ui.screens.remisiones.RemisionesViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Módulo principal de Inyección de Dependencias (Koin).
 */
val appModule = module {
    single { DatabaseManager() }
    singleOf(::SessionManager)
    singleOf(::AuthRepository)
    singleOf(::CatalogRepository)
    singleOf(::LotesRepository)
    singleOf(::ProtocolosRepository)
    singleOf(::LogisticaRepository)

    viewModelOf(::MainShellViewModel)
    viewModelOf(::CatalogosViewModel)
    viewModelOf(::LotesViewModel)
    viewModelOf(::ProtocolosViewModel)
    viewModelOf(::DespachosViewModel)
    viewModelOf(::RemisionesViewModel)
    viewModelOf(::ControlTotalViewModel)
}
