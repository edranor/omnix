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

package org.edranor.omnix.feature.catalog.domain.usecase

import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

/**
 * Coordinates external custom tool execution lifecycle, status reporting, and result notifications
 * across catalog and inventory screens.
 *
 * @param executeToolUseCase The underlying use case executing tools against items.
 */
class CustomToolActionCoordinator(
    private val executeToolUseCase: ExecuteToolUseCase,
) {
    /**
     * Executes a tool on a single item.
     *
     * @param tool Custom tool to execute.
     * @param item Target reference item.
     * @param onStatusChange Callback updating running tool status name.
     * @param onMessage Callback emitting user-facing result or error messages.
     * @param onVisualSearchResults Callback emitting visual search results.
     * @param onAiIdentification Optional callback emitting AI stamp identification results.
     * @return True if the item was updated, false otherwise.
     */
    suspend fun executeTool(
        tool: CustomTool,
        item: ReferenceItemModel,
        onStatusChange: (String?) -> Unit,
        onMessage: suspend (String) -> Unit,
        onVisualSearchResults: ((org.edranor.omnix.feature.catalog.domain.VisualSearchPayload) -> Unit)? = null,
        onAiIdentification: ((org.edranor.omnix.core.domain.tools.AiIdentificationData, String?) -> Unit)? = null,
    ): Boolean {
        onStatusChange(tool.name)
        try {
            val result = executeToolUseCase.execute(tool, item)
            result.errorMessage?.let { onMessage("Error: $it") }
            result.displayMessage?.let { onMessage(it) }
            if (result.triggeredReports.isNotEmpty()) {
                onMessage("Triggered reports: ${result.triggeredReports.joinToString(", ")}")
            }
            result.visualSearchPayload?.let { onVisualSearchResults?.invoke(it) }
            result.aiIdentification?.let { onAiIdentification?.invoke(it, result.aiQueryImageBase64) }
            return result.updatedItem != null
        } finally {
            onStatusChange(null)
        }
    }

    /**
     * Executes a tool across multiple items.
     *
     * @param tool Custom tool to execute.
     * @param items List of target reference items.
     * @param onStatusChange Callback updating running tool status name.
     * @param onMessage Callback emitting user-facing result or error messages.
     * @param onVisualSearchResults Callback emitting visual search results.
     * @param onAiIdentification Optional callback emitting AI stamp identification results.
     * @return True if one or more items were updated, false otherwise.
     */
    suspend fun executeToolOnMultiple(
        tool: CustomTool,
        items: List<ReferenceItemModel>,
        onStatusChange: (String?) -> Unit,
        onMessage: suspend (String) -> Unit,
        onVisualSearchResults: ((org.edranor.omnix.feature.catalog.domain.VisualSearchPayload) -> Unit)? = null,
        onAiIdentification: ((org.edranor.omnix.core.domain.tools.AiIdentificationData, String?) -> Unit)? = null,
    ): Boolean {
        onStatusChange(tool.name)
        try {
            val result = executeToolUseCase.executeBulk(tool, items)
            result.errorMessage?.let { onMessage("Error: $it") }
            result.displayMessage?.let { onMessage(it) }
            if (result.triggeredReports.isNotEmpty()) {
                onMessage("Triggered reports: ${result.triggeredReports.joinToString(", ")}")
            }
            result.visualSearchPayload?.let { onVisualSearchResults?.invoke(it) }
            result.aiIdentification?.let { onAiIdentification?.invoke(it, result.aiQueryImageBase64) }
            if (result.updatedCount > 0) {
                onMessage("Updated ${result.updatedCount} items")
                return true
            }
            return false
        } finally {
            onStatusChange(null)
        }
    }

    /**
     * Repeats a visual similarity search using the stored visual search payload.
     *
     * @param payload The existing [org.edranor.omnix.feature.catalog.domain.VisualSearchPayload].
     * @return Updated [org.edranor.omnix.feature.catalog.domain.VisualSearchPayload] with newly ranked candidate matches.
     */
    fun repeatVisualSearch(
        payload: org.edranor.omnix.feature.catalog.domain.VisualSearchPayload,
    ): org.edranor.omnix.feature.catalog.domain.VisualSearchPayload? {
        return executeToolUseCase.repeatVisualSearch(payload)
    }
}
