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

package org.edranor.omnix.core.warehouse

import kotlinx.serialization.Serializable
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.feature.catalog.domain.VisualMatchResult
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemPriceRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.edranor.omnix.feature.catalog.domain.repository.TagRepository
import org.edranor.omnix.feature.catalog.domain.repository.ThemeRepository
import org.edranor.omnix.feature.catalog.domain.repository.TransformationRulesRepository
import org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.notes.domain.repository.ItemNotesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CertificationServicesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository
import org.edranor.omnix.feature.reports.data.ReportsRepository
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository
import org.edranor.omnix.feature.storefront.domain.repository.StorefrontRepository
import org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository
import org.edranor.omnix.importer.CustomScriptRepository
import org.edranor.omnix.importer.ImportResult

/**
 * Execution mode of the active [WarehouseEngine].
 */
@Serializable
enum class WarehouseMode {
    LOCAL,
    REMOTE,
}

/**
 * Health snapshot reported by a [WarehouseEngine].
 */
@Serializable
data class WarehouseHealth(
    val isHealthy: Boolean,
    val mode: WarehouseMode,
    val databaseName: String? = null,
    val schemaVersion: Long = 0L,
    val message: String? = null,
)

/**
 * Capability flags advertised by a [WarehouseEngine].
 */
@Serializable
data class WarehouseCapabilities(
    val mode: WarehouseMode,
    val supportsLocalFilePaths: Boolean,
    val supportsDirectSqliteAccess: Boolean,
    val supportsMultiWarehouse: Boolean,
    val supportsBatchImport: Boolean = true,
    val supportsVisualSearch: Boolean = true,
)

/**
 * Metadata describing a warehouse database available in a workspace.
 */
@Serializable
data class WarehouseWorkspaceInfo(
    val name: String,
    val isActive: Boolean = false,
    val deletionLockReason: String? = null,
)

/**
 * Cohesive catalog & media repository port.
 */
interface CatalogPort {
    val referenceItems: ReferenceItemsRepository
    val variants: VariantsRepository
    val publishers: PublishersRepository
    val savedDatasets: SavedDatasetsRepository
    val collectibleSets: CollectibleSetRepository
    val catalogSections: CatalogSectionRepository
    val tags: TagRepository
    val themes: ThemeRepository
    val transformationRules: TransformationRulesRepository
    val prices: ReferenceItemPriceRepository
    val valuation: ValuationRepository
    val images: ImageRepository
}

/**
 * Cohesive inventory repository port.
 */
interface InventoryPort {
    val inventory: InventoryRepository
}

/**
 * Cohesive reference data repository port.
 */
interface ReferenceDataPort {
    val categories: CategoriesRepository
    val countries: CountriesRepository
    val countryGroups: CountryGroupRepository
    val dataSources: DataSourcesRepository
    val conditions: ConditionsRepository
    val currencies: CurrenciesRepository
    val certificationServices: CertificationServicesRepository
}

/**
 * Cohesive item notes repository port.
 */
interface NotesPort {
    val itemNotes: ItemNotesRepository
}

/**
 * Cohesive storefront / selling repository port.
 */
interface StorefrontPort {
    val storefront: StorefrontRepository
}

/**
 * Cohesive reports & album page-set repository port.
 */
interface ReportsPort {
    val reports: ReportsRepository
    val pageSets: PageSetRepository
}

/**
 * Cohesive database-level settings and custom importer script port.
 */
interface WarehouseSettingsPort {
    val databaseSettings: DatabaseSettingsRepository
    val customScripts: CustomScriptRepository
}

/**
 * Coarse-grained batch commands executed close to SQLite (locally in [LocalWarehouseEngine],
 * or server-side in a future remote daemon) to avoid chatty round-trips.
 */
interface WarehouseBatchCommands {
    /**
     * Imports an Omnix JSON payload into the warehouse.
     */
    suspend fun importJson(
        jsonContent: String,
        onProgress: ((current: Int, total: Int, status: String) -> Unit)? = null,
    ): ImportResult

    /**
     * Imports an Omnix CSV payload into the warehouse.
     */
    suspend fun importCsv(
        csvContent: String,
        onProgress: ((current: Int, total: Int, status: String) -> Unit)? = null,
    ): ImportResult

    /**
     * Executes perceptual-hash visual similarity search against indexed catalog images.
     */
    suspend fun searchSimilarImages(
        queryPhash: Long,
        queryDhash: Long,
        queryAspectRatio: Double? = null,
        queryColorHist: ByteArray? = null,
        queryOrbDescriptors: ByteArray? = null,
        queryCartouchePhash: Long? = null,
        queryCartoucheDhash: Long? = null,
        queryText: String? = null,
        maxDistance: Int = 26,
        limit: Int = 25,
    ): List<VisualMatchResult>
}

/**
 * Optional workspace management port for listing and deleting warehouse databases
 * (including active Storefront listing deletion lock checks).
 */
interface WarehouseWorkspaceService {
    /** Lists all warehouse databases available in the active workspace. */
    suspend fun listWarehouses(): List<WarehouseWorkspaceInfo>

    /** Returns a map of warehouse database filename to deletion lock reason. */
    suspend fun getDeletionLocks(): Map<String, String>

    /** Deletes the named warehouse database if it is not active or locked. */
    suspend fun deleteWarehouse(name: String): Boolean
}

/**
 * Primary boundary port decoupling Omnix GUI/presentation layers from warehouse storage
 * and domain execution.
 *
 * In Local mode this is backed by [LocalWarehouseEngine] over SQLDelight SQLite;
 * in a future Remote mode it can be backed by a network client without altering GUI code.
 */
interface WarehouseEngine {
    val mode: WarehouseMode
    val catalog: CatalogPort
    val inventory: InventoryPort
    val referenceData: ReferenceDataPort
    val notes: NotesPort
    val storefront: StorefrontPort
    val reports: ReportsPort
    val settings: WarehouseSettingsPort
    val commands: WarehouseBatchCommands
    val workspace: WarehouseWorkspaceService?

    /**
     * Opens or initializes the engine and underlying connections.
     */
    suspend fun open()

    /**
     * Closes the engine and releases underlying resources.
     */
    suspend fun close()

    /**
     * Returns current engine health and schema status.
     */
    suspend fun health(): WarehouseHealth

    /**
     * Returns static/dynamic capabilities supported by this engine.
     */
    suspend fun capabilities(): WarehouseCapabilities
}
