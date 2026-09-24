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

package org.edranor.omnix.feature.referencedata.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.data.CertificationServicesRepositoryImpl
import org.edranor.omnix.feature.referencedata.domain.repository.CertificationServicesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CertificationServicesViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: CertificationServicesRepository
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var viewModel: CertificationServicesViewModel

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = CertificationServicesRepositoryImpl(database, testDispatcher)
        viewModel = CertificationServicesViewModel(repository, null, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testInitSeedsDefaults() =
        runTest {
            val list = viewModel.services.first()
            assertEquals(14, list.size)
            assertTrue(list.any { it.code == "PSA" })
            assertTrue(list.any { it.code == "ACE" })
        }

    @Test
    fun testValidationErrorsOnSave() =
        runTest {
            // Blank code
            viewModel.processIntent(
                CertificationServicesViewModel.Intent.SaveService(
                    code = "   ",
                    name = "Valid Name",
                    categoryId = null,
                    websiteUrl = null,
                    verificationUrlPattern = null,
                ),
            )
            assertEquals("Certification service code cannot be blank.", viewModel.state.value.appError)

            viewModel.processIntent(CertificationServicesViewModel.Intent.ClearError)
            assertNull(viewModel.state.value.appError)

            // Blank name
            viewModel.processIntent(
                CertificationServicesViewModel.Intent.SaveService(
                    code = "BGS",
                    name = "   ",
                    categoryId = null,
                    websiteUrl = null,
                    verificationUrlPattern = null,
                ),
            )
            assertEquals("Certification service name cannot be blank.", viewModel.state.value.appError)
        }

    @Test
    fun testSaveServiceSuccessful() =
        runTest {
            viewModel.processIntent(
                CertificationServicesViewModel.Intent.SaveService(
                    code = "csg",
                    name = "Certified Sports Guaranty",
                    categoryId = "sports_cards",
                    websiteUrl = "https://www.csgcards.com",
                    verificationUrlPattern = "https://www.csgcards.com/certlookup/{certNumber}",
                ),
            )

            assertNull(viewModel.state.value.appError)
            assertFalse(viewModel.state.value.isAddingService)

            val service = repository.getCertificationServiceByCode("CSG").first()
            assertNotNull(service)
            assertEquals("CSG", service.code)
            assertEquals("Certified Sports Guaranty", service.name)
            assertEquals("sports_cards", service.categoryId)
            assertEquals("https://www.csgcards.com", service.websiteUrl)
            assertEquals("https://www.csgcards.com/certlookup/{certNumber}", service.verificationUrlPattern)
        }

    @Test
    fun testDeleteServiceFlow() =
        runTest {
            val service = repository.getCertificationServiceByCode("PSA").first()
            assertNotNull(service)

            // Attempt delete
            viewModel.processIntent(CertificationServicesViewModel.Intent.AttemptDeleteService(service))
            assertEquals(service, viewModel.state.value.deletingService)

            // Cancel delete
            viewModel.processIntent(CertificationServicesViewModel.Intent.CancelDeleteService)
            assertNull(viewModel.state.value.deletingService)

            // Attempt and confirm delete
            viewModel.processIntent(CertificationServicesViewModel.Intent.AttemptDeleteService(service))
            viewModel.processIntent(CertificationServicesViewModel.Intent.ConfirmDeleteService)

            assertNull(viewModel.state.value.deletingService)
            assertNull(viewModel.state.value.appError)
            assertNull(repository.getCertificationServiceByCode("PSA").first())
        }

    @Test
    fun testDeleteGuardedServiceSetsError() =
        runTest {
            val service = repository.getCertificationServiceByCode("PSA").first()
            assertNotNull(service)

            // Insert inventory usage
            database.collectiblesQueries.insertInventoryItem(
                id = "i1",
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
                inventory_item_id = "i1",
                cert_service = "PSA",
                cert_number = "101",
                cert_grade = "Gem Mint 10",
                cert_url = null,
            )

            viewModel.processIntent(CertificationServicesViewModel.Intent.AttemptDeleteService(service))
            viewModel.processIntent(CertificationServicesViewModel.Intent.ConfirmDeleteService)

            assertNull(viewModel.state.value.deletingService)
            assertNotNull(viewModel.state.value.appError)
            assertTrue(viewModel.state.value.appError?.contains("is used by 1 inventory item(s)") == true)
        }
}
