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

package org.edranor.omnix.di

import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.usecase.BulkInventoryOperationsUseCase
import org.edranor.omnix.feature.catalog.domain.usecase.CustomToolActionCoordinator
import org.edranor.omnix.feature.catalog.domain.usecase.ExecuteToolUseCase
import org.edranor.omnix.feature.catalog.domain.usecase.ImageManagementUseCases
import org.edranor.omnix.feature.catalog.domain.usecase.LoadItemVariantsUseCase
import org.edranor.omnix.feature.catalog.presentation.CatalogLayoutViewModel
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewModel
import org.edranor.omnix.feature.catalog.presentation.QueryFilterCoordinator
import org.edranor.omnix.feature.inventory.presentation.InventoryLayoutViewModel
import org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNotNull

class AppModuleTest {
    private lateinit var driver: JdbcSqliteDriver

    @BeforeTest
    fun setUp() {
        stopKoin()
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        val database = OmnixDatabase(driver)
        val settings: Settings = MapSettings()

        val testPlatformModule =
            module {
                single<SqlDriver> { driver }
                single { database }
                single<Settings> { settings }
                single<org.edranor.omnix.feature.catalog.domain.PerceptualHashCalculator> {
                    org.edranor.omnix.feature.catalog.domain.JvmPerceptualHashCalculator()
                }
            }

        startKoin {
            modules(testPlatformModule, repositoryModule, appModule)
        }
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        driver.close()
    }

    @Test
    fun testUseCasesAndCoordinatorsResolveSuccessfully() {
        val koin = org.koin.core.context.GlobalContext.get()

        val executeTool = koin.get<ExecuteToolUseCase>()
        assertNotNull(executeTool)

        val coordinator = koin.get<CustomToolActionCoordinator>()
        assertNotNull(coordinator)

        val bulkOps = koin.get<BulkInventoryOperationsUseCase>()
        assertNotNull(bulkOps)

        val queryFilter = koin.get<QueryFilterCoordinator>()
        assertNotNull(queryFilter)

        val imageManagement = koin.get<ImageManagementUseCases>()
        assertNotNull(imageManagement)

        val variantsUseCase = koin.get<LoadItemVariantsUseCase>()
        assertNotNull(variantsUseCase)
    }

    @Test
    fun testViewModelsResolveSuccessfullyWithInjectedDependencies() {
        val koin = org.koin.core.context.GlobalContext.get()

        val catalogVm = koin.get<CatalogViewModel>()
        assertNotNull(catalogVm)

        val itemDetailsVm = koin.get<ItemDetailsViewModel>()
        assertNotNull(itemDetailsVm)

        val inventoryListVm = koin.get<InventoryListViewModel>()
        assertNotNull(inventoryListVm)

        val catalogLayoutVm = koin.get<CatalogLayoutViewModel>()
        assertNotNull(catalogLayoutVm)

        val inventoryLayoutVm = koin.get<InventoryLayoutViewModel>()
        assertNotNull(inventoryLayoutVm)

        val reportsVm = koin.get<org.edranor.omnix.feature.reports.presentation.ReportsViewModel>()
        assertNotNull(reportsVm)

        val savedDatasetsVm = koin.get<org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel>()
        assertNotNull(savedDatasetsVm)

        val setsVm = koin.get<org.edranor.omnix.feature.catalog.presentation.SetsViewModel>()
        assertNotNull(setsVm)

        val addToSetVm = koin.get<org.edranor.omnix.feature.catalog.presentation.AddToSetViewModel>()
        assertNotNull(addToSetVm)

        val sectionsVm = koin.get<org.edranor.omnix.feature.referencedata.presentation.SectionsViewModel>()
        assertNotNull(sectionsVm)

        val countryGroupsVm = koin.get<org.edranor.omnix.feature.referencedata.presentation.CountryGroupsViewModel>()
        assertNotNull(countryGroupsVm)

        val jsonExporter = koin.get<org.edranor.omnix.exporter.JsonExporter>()
        assertNotNull(jsonExporter)

        val jsonImporter = koin.get<org.edranor.omnix.importer.OmnixJsonImporter>()
        assertNotNull(jsonImporter)

        val themesVm = koin.get<org.edranor.omnix.feature.referencedata.presentation.ThemesViewModel>()
        assertNotNull(themesVm)

        val pageSetListVm = koin.get<org.edranor.omnix.feature.reports.presentation.PageSetListViewModel>()
        assertNotNull(pageSetListVm)

        val reportsRepo = koin.get<org.edranor.omnix.feature.reports.data.ReportsRepository>()
        assertNotNull(reportsRepo)

        val valuationRepo = koin.get<org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository>()
        assertNotNull(valuationRepo)

        val valuationToolsVm = koin.get<org.edranor.omnix.feature.valuation.presentation.ValuationToolsViewModel>()
        assertNotNull(valuationToolsVm)

        val generateReportUseCase = koin.get<org.edranor.omnix.feature.reports.domain.GenerateReportUseCase>()
        assertNotNull(generateReportUseCase)

        val vms =
            listOf(
                catalogVm,
                itemDetailsVm,
                inventoryListVm,
                catalogLayoutVm,
                inventoryLayoutVm,
                reportsVm,
                savedDatasetsVm,
                setsVm,
                addToSetVm,
                sectionsVm,
                countryGroupsVm,
                themesVm,
                pageSetListVm,
                valuationToolsVm,
            )
        runBlocking {
            vms.forEach { it.viewModelScope.coroutineContext[Job]?.cancelAndJoin() }
        }
    }
}
