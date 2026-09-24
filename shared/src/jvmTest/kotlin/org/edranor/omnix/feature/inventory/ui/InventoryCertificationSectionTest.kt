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

package org.edranor.omnix.feature.inventory.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.edranor.omnix.feature.referencedata.domain.CertificationServiceModel
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class InventoryCertificationSectionTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleServices =
        listOf(
            CertificationServiceModel(
                code = "PSA",
                name = "Professional Sports Authenticator",
                categoryId = null,
                websiteUrl = "https://www.psacard.com",
                verificationUrlPattern = "https://www.psacard.com/cert/{certNumber}",
            ),
            CertificationServiceModel(
                code = "ACE",
                name = "Ace Grading",
                categoryId = null,
                websiteUrl = "https://acegrading.com",
                verificationUrlPattern = "https://acegrading.com/lookup/{certNumber}",
            ),
        )

    @Test
    fun testCertificationSection_rendersDropdownWithAllOptions_whenNoInitialValue() {
        var selectedService = ""
        var selectedCertNumber = ""
        var selectedGrade = ""
        var selectedUrl = ""

        composeTestRule.setContent {
            MaterialTheme {
                var service by remember { mutableStateOf(selectedService) }
                var number by remember { mutableStateOf(selectedCertNumber) }
                var grade by remember { mutableStateOf(selectedGrade) }
                var url by remember { mutableStateOf(selectedUrl) }

                InventoryCertificationSection(
                    certService = service,
                    onCertServiceChange = {
                        service = it
                        selectedService = it
                    },
                    certNumber = number,
                    onCertNumberChange = {
                        number = it
                        selectedCertNumber = it
                    },
                    certGrade = grade,
                    onCertGradeChange = {
                        grade = it
                        selectedGrade = it
                    },
                    certUrl = url,
                    onCertUrlChange = {
                        url = it
                        selectedUrl = it
                    },
                    certificationServices = sampleServices,
                )
            }
        }

        // Dropdown text field is displayed
        composeTestRule.onNodeWithText("Certification Service").assertIsDisplayed()

        // Open the dropdown menu
        composeTestRule.onNodeWithText("Certification Service").performClick()

        // Full list should be displayed including None, PSA, and ACE
        composeTestRule.onNodeWithText("None").assertIsDisplayed()
        composeTestRule.onNodeWithText("PSA").assertIsDisplayed()
        composeTestRule.onNodeWithText("ACE").assertIsDisplayed()

        // Select ACE
        composeTestRule.onNodeWithText("ACE").performClick()
        assertEquals("ACE", selectedService)
    }

    @Test
    fun testCertificationSection_rendersFullList_evenWhenValueAlreadySelected() {
        var selectedService = "PSA"
        var selectedCertNumber = ""
        var selectedGrade = ""
        var selectedUrl = ""

        composeTestRule.setContent {
            MaterialTheme {
                var service by remember { mutableStateOf(selectedService) }
                var number by remember { mutableStateOf(selectedCertNumber) }
                var grade by remember { mutableStateOf(selectedGrade) }
                var url by remember { mutableStateOf(selectedUrl) }

                InventoryCertificationSection(
                    certService = service,
                    onCertServiceChange = {
                        service = it
                        selectedService = it
                    },
                    certNumber = number,
                    onCertNumberChange = {
                        number = it
                        selectedCertNumber = it
                    },
                    certGrade = grade,
                    onCertGradeChange = {
                        grade = it
                        selectedGrade = it
                    },
                    certUrl = url,
                    onCertUrlChange = {
                        url = it
                        selectedUrl = it
                    },
                    certificationServices = sampleServices,
                )
            }
        }

        // Value textfield should show formatted service
        composeTestRule.onNodeWithText("PSA - Professional Sports Authenticator").assertIsDisplayed()

        // Open the dropdown menu
        composeTestRule.onNodeWithText("PSA - Professional Sports Authenticator").performClick()

        // CRITICAL BUG FIX CHECK: ACE must still be visible in the dropdown even when PSA is selected
        composeTestRule.onNodeWithText("ACE").assertIsDisplayed()
        composeTestRule.onNodeWithText("None").assertIsDisplayed()

        // Select ACE to change it
        composeTestRule.onNodeWithText("ACE").performClick()
        assertEquals("ACE", selectedService)
    }

    @Test
    fun testCertificationSection_autoGeneratesVerificationUrlOnCertNumberEntry() {
        var selectedService = "ACE"
        var selectedCertNumber = ""
        var selectedGrade = ""
        var selectedUrl = ""

        composeTestRule.setContent {
            MaterialTheme {
                var service by remember { mutableStateOf(selectedService) }
                var number by remember { mutableStateOf(selectedCertNumber) }
                var grade by remember { mutableStateOf(selectedGrade) }
                var url by remember { mutableStateOf(selectedUrl) }

                InventoryCertificationSection(
                    certService = service,
                    onCertServiceChange = {
                        service = it
                        selectedService = it
                    },
                    certNumber = number,
                    onCertNumberChange = {
                        number = it
                        selectedCertNumber = it
                    },
                    certGrade = grade,
                    onCertGradeChange = {
                        grade = it
                        selectedGrade = it
                    },
                    certUrl = url,
                    onCertUrlChange = {
                        url = it
                        selectedUrl = it
                    },
                    certificationServices = sampleServices,
                )
            }
        }

        // Enter cert number
        composeTestRule.onNodeWithText("Cert Number").performTextInput("123456")

        assertEquals("123456", selectedCertNumber)
        assertEquals("https://acegrading.com/lookup/123456", selectedUrl)
    }
}
