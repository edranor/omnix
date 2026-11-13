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

package org.edranor.omnix.feature.reports.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.camelToSnakeCase
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.data.InventoryRepositoryImpl
import org.edranor.omnix.feature.inventory.domain.CertificationDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.referencedata.data.CurrenciesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReportFieldsContractTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var useCase: GenerateReportUseCase

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val dispatcher = UnconfinedTestDispatcher()
        val inventoryRepo = InventoryRepositoryImpl(database, dispatcher, driver)
        val referenceRepo = ReferenceItemsRepository(database, driver, dispatcher)
        val datasetsRepo = org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository(database, dispatcher)
        val currenciesRepo = CurrenciesRepository(database, dispatcher)
        val imageRepo = ImageRepository(database, dispatcher)
        val pageSetRepo = org.edranor.omnix.feature.reports.data.PageSetRepository(database)

        useCase =
            GenerateReportUseCase(
                inventoryRepository = inventoryRepo,
                referenceItemsRepository = referenceRepo,
                savedDatasetsRepository = datasetsRepo,
                currenciesRepository = currenciesRepo,
                imageRepository = imageRepo,
                pageSetRepository = pageSetRepo,
                externalToolsLauncher = ExternalToolsLauncher(),
                dispatcher = dispatcher,
            )
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testAllItemFieldsInReportFieldsJsonAreProvidedByGenerateReportUseCase() {
        val itemFields =
            ReportFieldDefinition.DEFAULT_REPORT_FIELDS.filter {
                it.group == "item" && it.name != "details"
            }

        val dummyRef =
            ReferenceItemModel(
                id = "ref_test",
                title = "2d Orange",
                categoryName = "Stamps",
                countryName = "Great Britain",
                issueYear = 1937L,
                faceValue = "2d",
                additionalText = "First Issue",
                catalogCode = "SG 465",
                details = mapOf("Watermark" to "Crown", "Perforation" to "14 x 14.5"),
            )

        val dummyInv =
            InventoryItemModel(
                id = "inv_test",
                referenceItemId = "ref_test",
                conditionId = 1L,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                conditionCode = "MNH",
                conditionName = "Mint Never Hinged",
                acquisitionDate = "2024-01-01",
                acquiredFrom = "Stanley Gibbons",
                soldDate = "2024-06-01",
                soldTo = "John Doe",
                dispositionNotes = "Private sale",
                locationQuantities =
                    listOf(
                        org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel(
                            locationId = "loc_1",
                            locationName = "Safe Deposit Box Alpha",
                            quantity = 1,
                        ),
                    ),
                financialDetails =
                    org.edranor.omnix.feature.inventory.domain.FinancialDetails(
                        purchasePrice = 15.0,
                        currentValue = 28.5,
                        costAdditional = 3.5,
                        soldPrice = 35.0,
                        realizedGainLoss = 16.5,
                        unrealizedGainLoss = 10.0,
                    ),
                certification =
                    CertificationDetails(
                        service = "PCGS",
                        certNumber = "123456",
                        grade = "MS 65",
                        url = "https://example.com/cert",
                    ),
            )

        val dummyDetails =
            InventoryItemDetailsModel(
                inventoryItem = dummyInv,
                referenceItem = dummyRef,
            )

        val contextMap =
            useCase.mapInventoryItemToContext(
                details = dummyDetails,
                defaultCategoryName = "Stamps",
                redactFinancials = false,
                redactLocations = false,
                redactCertNumbers = false,
                redactPrivateNotes = false,
            )

        for (field in itemFields) {
            val key = field.name
            assertTrue(
                contextMap.containsKey(key),
                "GenerateReportUseCase context map is missing documented report field '$key' (snippet: '${field.snippet}')",
            )
            assertTrue(
                contextMap.containsKey(field.effectiveInternalName),
                "GenerateReportUseCase context map is missing internal_name '${field.effectiveInternalName}'",
            )
            assertTrue(
                contextMap.containsKey(field.effectiveExternalName),
                "GenerateReportUseCase context map is missing external_name '${field.effectiveExternalName}'",
            )
        }

        assertEquals("1937 Twopence", contextMap["derivedTitle"])
        assertEquals("Twopence", contextMap["faceValueInscription"])
        assertEquals("First Issue", contextMap["additionalText"])

        val refContextMap = useCase.mapReferenceItemToContext(dummyRef, "Stamps")
        assertEquals("1937 Twopence", refContextMap["derivedTitle"])
        assertEquals("1937 Twopence", refContextMap["derived_title"])
        assertEquals("Twopence", refContextMap["faceValueInscription"])
        assertEquals("Twopence", refContextMap["face_value_inscription"])
        assertEquals("First Issue", refContextMap["additionalText"])
        assertEquals("First Issue", refContextMap["additional_text"])
    }

    @Test
    fun testAllSummaryFieldsInReportFieldsJsonAreProvidedByGenerateReportUseCase() {
        val summaryFields =
            ReportFieldDefinition.DEFAULT_REPORT_FIELDS.filter {
                it.group == "report" && it.name.startsWith("summary.")
            }

        val dummyItems =
            listOf(
                mapOf(
                    "quantity" to 1,
                    "purchasePrice" to 10.0,
                    "currentValue" to 15.0,
                    "soldPrice" to null,
                    "realizedGainLoss" to null,
                    "costAdditional" to 0.0,
                    "status" to "OWNED",
                    "referenceId" to "ref_1",
                ),
            )

        val summaryMap = useCase.computeSummary(dummyItems, redactFinancials = false)

        for (field in summaryFields) {
            val key = field.name.removePrefix("summary.")
            assertTrue(
                summaryMap.containsKey(key),
                "GenerateReportUseCase computeSummary map is missing documented summary field '$key' (snippet: '${field.snippet}')",
            )
            val internalName = field.internal_name ?: key
            val externalName = field.external_name ?: key.camelToSnakeCase()
            assertTrue(
                summaryMap.containsKey(internalName),
                "computeSummary map is missing internal_name '$internalName'",
            )
            assertTrue(
                summaryMap.containsKey(externalName),
                "computeSummary map is missing external_name '$externalName'",
            )
        }
    }
}
