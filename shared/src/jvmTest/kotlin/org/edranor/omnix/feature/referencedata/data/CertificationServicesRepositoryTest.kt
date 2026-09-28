@file:Suppress("ktlint:standard:max-line-length")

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

package org.edranor.omnix.feature.referencedata.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.domain.CertificationServiceModel
import org.edranor.omnix.feature.referencedata.domain.repository.CertificationServicesRepository
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CertificationServicesRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: CertificationServicesRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = CertificationServicesRepositoryImpl(database, testDispatcher)
    }

    @Test
    fun testDefaultEmptyAndSeedDefaults() =
        runTest {
            val initial = repository.getAllCertificationServices().first()
            assertTrue(initial.isEmpty())

            repository.seedDefaultsIfEmpty()

            val seeded = repository.getAllCertificationServices().first()
            assertEquals(14, seeded.size)
            val codes = seeded.map { it.code }
            // US services
            assertTrue(codes.contains("PSA"))
            assertTrue(codes.contains("PCGS"))
            assertTrue(codes.contains("NGC"))
            assertTrue(codes.contains("PMG"))
            assertTrue(codes.contains("CGC"))
            assertTrue(codes.contains("ANACS"))
            assertTrue(codes.contains("CAC"))
            assertTrue(codes.contains("SGC"))
            // UK services
            assertTrue(codes.contains("ACE"))
            assertTrue(codes.contains("LCGS"))
            assertTrue(codes.contains("BPA"))
            assertTrue(codes.contains("RPSL"))
            assertTrue(codes.contains("MGC"))
            assertTrue(codes.contains("TRM"))

            // Calling seed again should be a no-op
            repository.seedDefaultsIfEmpty()
            val afterSecondSeed = repository.getAllCertificationServices().first()
            assertEquals(14, afterSecondSeed.size)
        }

    @Test
    fun testSeedDefaultsIfEmpty_addsMissingServicesToExistingDatabase() =
        runTest {
            // Simulate an existing database that was seeded previously with only PSA and PCGS
            repository.upsertCertificationService(
                CertificationServiceModel(code = "PSA", name = "PSA Custom", websiteUrl = "https://psa.com"),
            )
            repository.upsertCertificationService(
                CertificationServiceModel(code = "PCGS", name = "PCGS Custom", websiteUrl = "https://pcgs.com"),
            )
            val initial = repository.getAllCertificationServices().first()
            assertEquals(2, initial.size)

            // Calling seedDefaultsIfEmpty should seamlessly add the remaining missing default services (including UK)
            repository.seedDefaultsIfEmpty()

            val afterSeed = repository.getAllCertificationServices().first()
            assertEquals(14, afterSeed.size)
            // Existing custom entries should not have been overwritten
            val psa = afterSeed.find { it.code == "PSA" }
            assertNotNull(psa)
            assertEquals("PSA Custom", psa.name)
            // UK services should now be present
            val ace = afterSeed.find { it.code == "ACE" }
            assertNotNull(ace)
            assertEquals("Ace Grading", ace.name)
            val lcgs = afterSeed.find { it.code == "LCGS" }
            assertNotNull(lcgs)
            assertEquals("London Coin Grading Service", lcgs.name)
        }

    @Test
    fun testUpsertAndGetCertificationService() =
        runTest {
            val model =
                CertificationServiceModel(
                    code = "BGS",
                    name = "Beckett Grading Services",
                    categoryId = null,
                    websiteUrl = "https://www.beckett.com/grading",
                    verificationUrlPattern = "https://www.beckett.com/grading/card-lookup?item_type=BGS&item_id={certNumber}",
                )

            repository.upsertCertificationService(model)

            val fetched = repository.getCertificationServiceByCode("BGS").first()
            assertNotNull(fetched)
            assertEquals("BGS", fetched.code)
            assertEquals("Beckett Grading Services", fetched.name)
            assertEquals("https://www.beckett.com/grading", fetched.websiteUrl)
            assertEquals(
                "https://www.beckett.com/grading/card-lookup?item_type=BGS&item_id={certNumber}",
                fetched.verificationUrlPattern,
            )

            // Update existing
            val updated = model.copy(name = "Beckett Grading Services (Updated)")
            repository.upsertCertificationService(updated)

            val reFetched = repository.getCertificationServiceByCode("BGS").first()
            assertNotNull(reFetched)
            assertEquals("Beckett Grading Services (Updated)", reFetched.name)
        }

    @Test
    fun testCategoryFiltering() =
        runTest {
            // Universal service (categoryId = null)
            repository.upsertCertificationService(
                CertificationServiceModel(code = "PSA", name = "PSA", categoryId = null),
            )
            // Category-specific service for coins
            repository.upsertCertificationService(
                CertificationServiceModel(code = "PCGS", name = "PCGS", categoryId = "coins"),
            )
            // Category-specific service for comics
            repository.upsertCertificationService(
                CertificationServiceModel(code = "CGC", name = "CGC", categoryId = "comics"),
            )

            // Category "coins" should return PSA (universal) and PCGS (coins), but not CGC
            val coinServices = repository.getCertificationServicesForCategory("coins").first()
            val coinCodes = coinServices.map { it.code }
            assertEquals(2, coinServices.size)
            assertTrue(coinCodes.contains("PSA"))
            assertTrue(coinCodes.contains("PCGS"))

            // Null or blank category should return all services
            val allServices = repository.getCertificationServicesForCategory(null).first()
            assertEquals(3, allServices.size)
        }

    @Test
    fun testDeleteCertificationServiceSuccess() =
        runTest {
            repository.upsertCertificationService(
                CertificationServiceModel(code = "TEST", name = "Test Service"),
            )
            assertNotNull(repository.getCertificationServiceByCode("TEST").first())

            val result = repository.deleteCertificationService("TEST")
            assertTrue(result.isSuccess)
            assertNull(repository.getCertificationServiceByCode("TEST").first())
        }

    @Test
    fun testDeleteCertificationServiceGuardedWhenUsedInInventory() =
        runTest {
            repository.upsertCertificationService(
                CertificationServiceModel(code = "PSA", name = "PSA"),
            )

            database.collectiblesQueries.insertInventoryItem(
                id = "item_cert_1",
                reference_item_id = null,
                condition_id = null,
                status = "OWNED",
                custom_attributes = "{}",
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )
            database.collectiblesQueries.insertInventoryItemCertification(
                inventory_item_id = "item_cert_1",
                cert_service = "PSA",
                cert_number = "12345678",
                cert_grade = "10",
                cert_url = "https://www.psacard.com/cert/12345678",
            )

            val result = repository.deleteCertificationService("PSA")
            assertTrue(result.isFailure)
            val msg = result.exceptionOrNull()?.message
            assertTrue(msg?.contains("is used by 1 inventory item(s)") == true)

            // Item still exists
            assertNotNull(repository.getCertificationServiceByCode("PSA").first())
        }

    @Test
    fun testCertificationServicesJsonLoadsAndMatchesFallback() {
        val rawJson = CertificationServicesRepositoryImpl.loadCertificationServicesJson()
        assertTrue(rawJson.isNotBlank())

        val parsedServices = CertificationServicesRepositoryImpl.parseCertificationServicesJson(rawJson)
        val defaultServices = CertificationServicesRepositoryImpl.DEFAULT_SERVICES
        val fallbackServices = CertificationServicesRepositoryImpl.FALLBACK_DEFAULT_SERVICES

        assertEquals(14, parsedServices.size)
        assertEquals(14, defaultServices.size)
        assertEquals(14, fallbackServices.size)

        assertEquals(fallbackServices, parsedServices)
        assertEquals(fallbackServices, defaultServices)
    }

    @Test
    fun testParseCertificationServicesJson_malformedFallback() {
        val result = CertificationServicesRepositoryImpl.parseCertificationServicesJson("invalid json")
        assertEquals(14, result.size)
        assertEquals(CertificationServicesRepositoryImpl.FALLBACK_DEFAULT_SERVICES, result)
    }

    @Test
    fun testParseCertificationServicesJson_blankFallback() {
        val emptyResult = CertificationServicesRepositoryImpl.parseCertificationServicesJson("")
        val whitespaceResult = CertificationServicesRepositoryImpl.parseCertificationServicesJson("   \n\t  ")
        assertEquals(CertificationServicesRepositoryImpl.FALLBACK_DEFAULT_SERVICES, emptyResult)
        assertEquals(CertificationServicesRepositoryImpl.FALLBACK_DEFAULT_SERVICES, whitespaceResult)
    }

    @Test
    fun testParseCertificationServicesJson_unknownKeysIgnored() {
        val jsonWithUnknownKeys =
            """
            [
              {
                "code": "TEST",
                "name": "Test Service",
                "unknownField": 12345,
                "anotherUnknown": { "subField": true }
              }
            ]
            """.trimIndent()
        val result = CertificationServicesRepositoryImpl.parseCertificationServicesJson(jsonWithUnknownKeys)
        assertEquals(1, result.size)
        assertEquals("TEST", result[0].code)
        assertEquals("Test Service", result[0].name)
        assertNull(result[0].categoryId)
        assertNull(result[0].websiteUrl)
        assertNull(result[0].verificationUrlPattern)
    }

    @Test
    fun testParseCertificationServicesJson_validCustomServices() {
        val customJson =
            """
            [
              {
                "code": "XYZ",
                "name": "XYZ Grading",
                "categoryId": "coins",
                "websiteUrl": "https://xyz.com",
                "verificationUrlPattern": "https://xyz.com/verify/{certNumber}"
              }
            ]
            """.trimIndent()
        val result = CertificationServicesRepositoryImpl.parseCertificationServicesJson(customJson)
        assertEquals(1, result.size)
        val service = result[0]
        assertEquals("XYZ", service.code)
        assertEquals("XYZ Grading", service.name)
        assertEquals("coins", service.categoryId)
        assertEquals("https://xyz.com", service.websiteUrl)
        assertEquals("https://xyz.com/verify/{certNumber}", service.verificationUrlPattern)
    }
}
