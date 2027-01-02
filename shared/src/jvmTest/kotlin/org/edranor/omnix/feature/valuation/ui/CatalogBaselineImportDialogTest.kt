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

package org.edranor.omnix.feature.valuation.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorResponse
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreferences
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreviewRow
import org.edranor.omnix.feature.valuation.domain.BaselineImportRowStatus
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineImportPreview
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsUiState
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CatalogBaselineImportDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun scanMode_importAndScanNext_staysOpenRebindsBridgeAndContinuesNextPage() {
        var photoCallback: ((ByteArray, String) -> Unit)? = null
        var bindCount = 0
        val committedBatches = mutableListOf<List<BaselineImportPreviewRow>>()
        val capturedRequests = mutableListOf<BaselineExtractorRequest>()
        var dismissed = false

        val state =
            ValuationToolsUiState(
                baseCurrency = "GBP",
                cameraBridgeUrl = "http://192.168.1.10:8765/camera",
                baselineImportPrefs = BaselineImportPreferences(scanMode = true),
            )

        composeTestRule.setContent {
            MaterialTheme {
                CatalogBaselineImportDialog(
                    state = state,
                    initialCatalogSource = "Stanley Gibbons 2026",
                    initialEditionYear = 2026,
                    initialCurrency = "GBP",
                    callbacks =
                        BaselineImportDialogCallbacks(
                            onReadFile = { null },
                            onExtractFromImage = { req ->
                                capturedRequests.add(req)
                                val code = if (capturedRequests.size == 1) "465" else "466"
                                BaselineExtractorResponse(
                                    status = "success",
                                    format = "csv",
                                    content = "catalog_code,mint\n$code,1.50",
                                )
                            },
                            onBindPhotoBridge = { cb ->
                                bindCount += 1
                                photoCallback = cb
                            },
                            onUnbindPhotoBridge = { photoCallback = null },
                            onPreview = { content, _ ->
                                val code = if (content.contains("465")) "465" else "466"
                                CatalogBaselineImportPreview(
                                    matchedRows =
                                        listOf(
                                            BaselineImportPreviewRow(
                                                rowKey = "ref-$code|mint_unhinged",
                                                referenceItemId = "ref-$code",
                                                title = "Stamp $code",
                                                matchedCatalogCode = code,
                                                rawCatalogCode = code,
                                                marketState = "mint_unhinged",
                                                catalogSource = "Stanley Gibbons 2026",
                                                editionYear = 2026,
                                                currencyCode = "GBP",
                                                oldValue = null,
                                                newValue = 1.50,
                                                status = BaselineImportRowStatus.NEW,
                                            ),
                                        ),
                                    unmatchedRows = emptyList(),
                                    parseWarnings = emptyList(),
                                )
                            },
                            onCommit = { rows -> committedBatches.add(rows) },
                            onDismiss = { dismissed = true },
                        ),
                )
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(1, bindCount)
        assertNotNull(photoCallback)
        composeTestRule.onNodeWithText("Extract & Preview").assertIsNotEnabled()

        // 1. Phone sends first page photo
        composeTestRule.runOnIdle {
            photoCallback?.invoke(byteArrayOf(1, 2, 3, 4), "page1.jpg")
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Extract & Preview").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        // 2. Preview shows both Import & Scan Next and Import & Close, and allows inline price correction
        composeTestRule.onNodeWithText("1.50").performTextReplacement("7.50")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("(Edited)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import & Close").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import 1 & Scan Next").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // 3. Committed batch 1 with edited value 7.50, stayed open, cleared old image, rebound photo bridge, showed banner
        assertEquals(1, committedBatches.size)
        assertEquals("465", committedBatches[0].single().matchedCatalogCode)
        assertEquals(7.50, committedBatches[0].single().newValue)
        assertFalse(dismissed, "Dialog must remain open after Import & Scan Next")
        assertEquals(2, bindCount, "Photo bridge must be re-bound for the next page photo")
        assertNotNull(photoCallback)
        composeTestRule
            .onNodeWithText("Imported 1 baseline. Ready for the next page photo.")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Done").assertIsDisplayed()
        composeTestRule.onNodeWithText("Extract & Preview").assertIsNotEnabled()

        // 4. Phone sends second page photo; continuationParentCode is preserved from page 1
        composeTestRule.runOnIdle {
            photoCallback?.invoke(byteArrayOf(5, 6, 7, 8), "page2.jpg")
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Extract & Preview").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()
        assertEquals("465", capturedRequests[1].continuationParentCode)

        // 5. Import & Close commits batch 2 and dismisses the dialog
        composeTestRule.onNodeWithText("Import & Close").performClick()
        composeTestRule.waitForIdle()

        assertEquals(2, committedBatches.size)
        assertEquals("466", committedBatches[1].single().matchedCatalogCode)
        assertTrue(dismissed, "Import & Close must dismiss the dialog")
    }

    @Test
    fun scanMode_savePhonePhotoAppliesOnlyToPhoneAndUsesCleanCatalogName() {
        var photoCallback: ((ByteArray, String) -> Unit)? = null
        val capturedRequests = mutableListOf<BaselineExtractorRequest>()

        val state =
            ValuationToolsUiState(
                baseCurrency = "GBP",
                defaultImportDir = "/tmp/imports",
                catalogScansDir = "/tmp/catalog_scans",
                cameraBridgeUrl = "http://192.168.1.10:8765/camera",
                publishers = listOf(PublisherModel(id = "pub-sg", code = "SG", name = "Stanley Gibbons")),
                countries = listOf(CountryModel(id = "co-gb", name = "Great Britain", displayName = "GB")),
                baselineImportPrefs =
                    BaselineImportPreferences(
                        publisherId = "pub-sg",
                        countryId = "co-gb",
                        editionYear = "2026",
                        scanMode = true,
                        savePhoneImage = true,
                    ),
            )

        composeTestRule.setContent {
            MaterialTheme {
                CatalogBaselineImportDialog(
                    state = state,
                    initialCatalogSource = "Stanley Gibbons 2026",
                    initialEditionYear = 2026,
                    initialCurrency = "GBP",
                    callbacks =
                        BaselineImportDialogCallbacks(
                            onSelectFile = { _, _, onSelected -> onSelected("/tmp/local_scan.jpg") },
                            onReadFile = { null },
                            onExtractFromImage = { req ->
                                capturedRequests.add(req)
                                BaselineExtractorResponse(
                                    status = "success",
                                    format = "csv",
                                    content = "catalog_code,mint\n509,7.50",
                                    savedImagePath = req.saveImagePath,
                                )
                            },
                            onBindPhotoBridge = { cb -> photoCallback = cb },
                            onUnbindPhotoBridge = { photoCallback = null },
                            onPreview = { _, _ ->
                                CatalogBaselineImportPreview(
                                    matchedRows =
                                        listOf(
                                            BaselineImportPreviewRow(
                                                rowKey = "ref-509|mint_unhinged",
                                                referenceItemId = "ref-509",
                                                title = "2s.6d. yellow-green",
                                                matchedCatalogCode = "509",
                                                rawCatalogCode = "509",
                                                marketState = "mint_unhinged",
                                                catalogSource = "Stanley Gibbons 2026",
                                                editionYear = 2026,
                                                currencyCode = "GBP",
                                                oldValue = null,
                                                newValue = 7.50,
                                                status = BaselineImportRowStatus.NEW,
                                            ),
                                        ),
                                    unmatchedRows = emptyList(),
                                    parseWarnings = emptyList(),
                                )
                            },
                            onCommit = {},
                            onDismiss = {},
                        ),
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Phone sends photo with ugly mobile-reverse filename -> replaced with clean timestamped catalog name
        composeTestRule.runOnIdle {
            photoCallback?.invoke(byteArrayOf(1, 2, 3, 4), "mobile-reverse---back-1796850125519.jpg")
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Ready to extract: SG 2026 GB — ", substring = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithText("mobile-reverse", substring = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Page 1", substring = true).assertCountEquals(0)

        // Extract -> saveImagePath IS populated for phone photo using timestamp (no page number)
        composeTestRule.onNodeWithText("Extract & Preview").performClick()
        composeTestRule.waitForIdle()

        val savedPath = assertNotNull(capturedRequests[0].saveImagePath)
        assertTrue(
            Regex("^/tmp/catalog_scans/sg_2026_gb_\\d{8}_\\d{6}\\.jpg$").matches(savedPath),
            "Expected timestamped catalog photo path in catalogScansDir, got: $savedPath",
        )
        composeTestRule.onNodeWithText("Saved phone photo: $savedPath").assertIsDisplayed()

        // 2. Return to input and pick a local file -> saveImagePath MUST be null (phone-only)
        composeTestRule.onNodeWithText("Back").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Choose Image...").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Extract & Preview").performClick()
        composeTestRule.waitForIdle()

        assertEquals(null, capturedRequests[1].saveImagePath)
    }

    @Test
    fun scanStep_openCodeProviderWithoutApiKeyShowsPreconditionAndSkipsFetch() {
        var fetchCalls = 0
        val state =
            ValuationToolsUiState(
                hasOpenCodeApiKey = false,
                defaultOpenCodeUrl = "https://opencode.ai/zen/go/v1",
            )
        var form =
            CatalogPageScanFormState(
                aiProvider = BaselineExtractorRequest.PROVIDER_OPENCODE,
                aiModel = "kimi-k2.5",
                opencodeUrl = "https://opencode.ai/zen/go/v1",
                showQrCode = false,
            )

        composeTestRule.setContent {
            MaterialTheme {
                CatalogPageScanStep(
                    state = state,
                    scanForm = form,
                    onUpdateScanForm = { form = it(form) },
                    onBindPhotoBridge = null,
                    onUnbindPhotoBridge = null,
                    onPickImageFile = null,
                    onViewImage = {},
                    onFetchOpenCodeModels = {
                        fetchCalls += 1
                        Result.success(listOf("kimi-k2.5"))
                    },
                )
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(0, fetchCalls)
        composeTestRule.onNodeWithContentDescription("Select OpenCode model").performClick()
        composeTestRule.waitForIdle()
        composeTestRule
            .onNodeWithText("OpenCode unavailable (Add OpenCode API key in Settings)")
            .assertIsDisplayed()
    }

    @Test
    fun scanStep_openCodeProviderWithApiKeyFetchesViaCallbackAndSelectsModel() {
        var fetchedUrl: String? = null
        val state =
            ValuationToolsUiState(
                hasOpenCodeApiKey = true,
                defaultOpenCodeUrl = "https://opencode.ai/zen/go/v1",
            )
        var form =
            CatalogPageScanFormState(
                aiProvider = BaselineExtractorRequest.PROVIDER_OPENCODE,
                aiModel = "kimi-k2.5",
                opencodeUrl = "https://opencode.ai/zen/go/v1",
                showQrCode = false,
            )

        composeTestRule.setContent {
            MaterialTheme {
                CatalogPageScanStep(
                    state = state,
                    scanForm = form,
                    onUpdateScanForm = { form = it(form) },
                    onBindPhotoBridge = null,
                    onUnbindPhotoBridge = null,
                    onPickImageFile = null,
                    onViewImage = {},
                    onFetchOpenCodeModels = { url ->
                        fetchedUrl = url
                        Result.success(listOf("kimi-k2.5", "glm-5"))
                    },
                )
            }
        }
        composeTestRule.waitForIdle()

        assertEquals("https://opencode.ai/zen/go/v1", fetchedUrl)
        composeTestRule.onNodeWithContentDescription("Select OpenCode model").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("glm-5").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals("glm-5", form.aiModel)
    }
}
