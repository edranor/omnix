package org.edranor.timbrix.di

import org.edranor.timbrix.feature.catalog.presentation.CatalogLayoutViewModel
import org.edranor.timbrix.feature.catalog.presentation.CatalogViewModel
import org.edranor.timbrix.feature.catalog.presentation.PublishersViewModel
import org.edranor.timbrix.feature.referencedata.presentation.CategoriesViewModel
import org.edranor.timbrix.feature.referencedata.presentation.ConditionsViewModel
import org.edranor.timbrix.feature.referencedata.presentation.CountriesViewModel
import org.edranor.timbrix.feature.referencedata.presentation.DataSourcesViewModel
import org.edranor.timbrix.feature.referencedata.presentation.DenominationsViewModel
import org.edranor.timbrix.feature.settings.presentation.SettingsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val appModule =
    module {
        factoryOf(::CatalogLayoutViewModel)
        factoryOf(::CatalogViewModel)
        factoryOf(::PublishersViewModel)
        factoryOf(::CategoriesViewModel)
        factoryOf(::ConditionsViewModel)
        factoryOf(::CountriesViewModel)
        factoryOf(::DataSourcesViewModel)
        factoryOf(::DenominationsViewModel)
        factory { SettingsViewModel(get(), get()) }
    }
