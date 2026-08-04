package org.edranor.timbrix.di

import org.edranor.timbrix.presentation.CatalogLayoutViewModel
import org.edranor.timbrix.presentation.CatalogViewModel
import org.edranor.timbrix.presentation.CatalogsViewModel
import org.edranor.timbrix.presentation.CategoriesViewModel
import org.edranor.timbrix.presentation.ConditionsViewModel
import org.edranor.timbrix.presentation.CountriesViewModel
import org.edranor.timbrix.presentation.DenominationsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val appModule =
    module {
        factoryOf(::CatalogLayoutViewModel)
        factoryOf(::CatalogViewModel)
        factoryOf(::CatalogsViewModel)
        factoryOf(::CategoriesViewModel)
        factoryOf(::ConditionsViewModel)
        factoryOf(::CountriesViewModel)
        factoryOf(::DenominationsViewModel)
    }
