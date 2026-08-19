/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.timbrix.di

import org.edranor.timbrix.data.repository.DatabaseSettingsRepository
import org.edranor.timbrix.data.repository.SettingsRepository
import org.edranor.timbrix.feature.catalog.data.PublishersRepository
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.catalog.domain.TransformationRulesManager
import org.edranor.timbrix.feature.catalog.presentation.CatalogLayoutViewModel
import org.edranor.timbrix.feature.catalog.presentation.CatalogViewModel
import org.edranor.timbrix.feature.catalog.presentation.PublishersViewModel
import org.edranor.timbrix.feature.catalog.presentation.TransformationRulesViewModel
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.data.ConditionsRepository
import org.edranor.timbrix.feature.referencedata.data.CountriesRepository
import org.edranor.timbrix.feature.referencedata.data.DataSourcesRepository
import org.edranor.timbrix.feature.referencedata.presentation.CategoriesViewModel
import org.edranor.timbrix.feature.referencedata.presentation.ConditionsViewModel
import org.edranor.timbrix.feature.referencedata.presentation.CountriesViewModel
import org.edranor.timbrix.feature.referencedata.presentation.DataSourcesViewModel
import org.edranor.timbrix.feature.referencedata.presentation.DenominationsViewModel
import org.edranor.timbrix.feature.reports.data.AlbumRepository
import org.edranor.timbrix.feature.settings.presentation.SettingsViewModel
import org.koin.dsl.module

/**
 * Koin module containing all ViewModel factories shared across platforms.
 *
 * We use explicit `factory { }` lambdas instead of `factoryOf(::ViewModel)` because on
 * Kotlin/Native (iOS), `factoryOf` generates `get<T?>()` calls for nullable constructor
 * parameters. Koin registers definitions under the non-nullable KType, so `get<T?>()` finds
 * no matching definition and throws `NoBeanDefFoundException`. On JVM/Android this is masked
 * by type erasure, but on Native it is a fatal unhandled exception.
 *
 * Fix: use `getOrNull<T>()` (non-nullable T) for nullable params — it resolves the
 * non-nullable registered factory and returns null only if the factory truly isn't registered.
 */
val appModule =
    module {
        factory { org.edranor.timbrix.exporter.CsvExporter(get(), get(), get(), get(), get()) }
        factory { org.edranor.timbrix.exporter.JsonExporter(get(), get(), get(), get(), get(), get()) }
        factory { CatalogLayoutViewModel(getOrNull(), getOrNull(), getOrNull(), getOrNull()) }
        factory { CatalogViewModel(getOrNull(), getOrNull(), getOrNull(), getOrNull(), getOrNull()) }
        factory { org.edranor.timbrix.feature.catalog.presentation.AddToAlbumViewModel(get(), get()) }
        factory { PublishersViewModel(getOrNull()) }
        factory { CategoriesViewModel(getOrNull(), getOrNull(), getOrNull()) }
        factory { ConditionsViewModel(getOrNull(), getOrNull()) }
        factory { CountriesViewModel(getOrNull(), getOrNull(), getOrNull()) }
        // DataSourcesViewModel and DenominationsViewModel take non-nullable params — use get()
        factory { DataSourcesViewModel(get()) }
        factory { DenominationsViewModel(get(), get(), get()) }
        factory { SettingsViewModel(get(), get(), get()) }
        factory { org.edranor.timbrix.feature.catalog.presentation.ItemDetailsViewModel(get(), getOrNull(), getOrNull()) }
        factory { TransformationRulesViewModel(get(), get(), get(), get()) }
        factory { org.edranor.timbrix.feature.inventory.presentation.InventoryAllocationViewModel(get(), get()) }
        factory { org.edranor.timbrix.feature.inventory.presentation.LocationManagementViewModel(get()) }
        factory { org.edranor.timbrix.exporter.InventoryExporter() }
        factory {
            org.edranor.timbrix.feature.inventory.presentation.InventoryListViewModel(
                getOrNull(),
                getOrNull(),
                getOrNull(),
                getOrNull(),
            )
        }
        factory {
            org.edranor.timbrix.feature.inventory.presentation.InventoryLayoutViewModel(
                getOrNull(),
                getOrNull(),
                getOrNull(),
                getOrNull(),
            )
        }
        factory { org.edranor.timbrix.feature.reports.domain.AlbumEasyRunner() }
        factory { org.edranor.timbrix.feature.reports.domain.AlbumEasyGenerator(get(), get()) }
        factory { org.edranor.timbrix.feature.reports.presentation.TemplateManagementViewModel(get(), get(), get()) }
        factory { org.edranor.timbrix.feature.reports.presentation.AlbumListViewModel(get(), getOrNull()) }
        factory { org.edranor.timbrix.feature.reports.presentation.AlbumEditorViewModel(get(), get(), get(), get()) }
        factory { org.edranor.timbrix.feature.reports.domain.AlbumAutoLayoutEngine(get()) }
        factory {
            org.edranor.timbrix.feature.reports.presentation.PageEditorViewModel(
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
            )
        }
    }

/**
 * Koin module containing all repository factories.
 * Repositories depend on a platform-provided [org.edranor.timbrix.database.TimbrixDatabase]
 * and [com.russhwolf.settings.Settings] singleton, which must be provided by a platform module.
 */
val repositoryModule =
    module {
        factory { AlbumRepository(get()) }
        factory { ReferenceItemsRepository(get(), get()) }
        factory { org.edranor.timbrix.feature.inventory.data.InventoryRepository(get(), get()) }
        factory { CategoriesRepository(get()) }
        factory { PublishersRepository(get()) }
        factory { CountriesRepository(get()) }
        factory { DataSourcesRepository(get()) }
        single { SettingsRepository(get()) }
        single {
            val dbRepo = DatabaseSettingsRepository(get())
            dbRepo.migrateLegacySettings(get())
            dbRepo
        }
        factory { ConditionsRepository(get()) }
        factory { org.edranor.timbrix.feature.catalog.domain.BulkImageImportUseCase(get()) }
        single { TransformationRulesManager(get()) }
    }
