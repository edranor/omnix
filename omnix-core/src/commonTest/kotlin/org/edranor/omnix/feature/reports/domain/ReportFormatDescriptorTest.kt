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

import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.ToolHook
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReportFormatDescriptorTest {
    @Test
    fun testFromCoreDescriptor() {
        val desc = ReportFormatDescriptor.fromCore(ReportOutputFormat.HTML)
        assertEquals("HTML", desc.id)
        assertEquals("Standalone HTML", desc.displayName)
        assertEquals(".html", desc.extension)
        assertEquals(ReportFormatCategory.DOCUMENT_PRINT, desc.category)
        assertEquals(ReportOutputFormat.HTML, desc.coreFormat)
        assertFalse(desc.isPlugin)
        assertNull(desc.pluginId)
        assertNull(desc.pluginTool)
    }

    @Test
    fun testFromPluginDescriptor() {
        val tool =
            CustomTool(
                id = "builtin_react_exporter",
                name = "React TSX Component",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "node",
                arguments = "export_react.js",
                hook = ToolHook.REPORT_EXPORTER,
                outputExtension = ".tsx",
            )
        val desc = ReportFormatDescriptor.fromPlugin(tool)
        assertEquals("PLUGIN:builtin_react_exporter", desc.id)
        assertEquals("React TSX Component", desc.displayName)
        assertEquals(".tsx", desc.extension)
        assertEquals(ReportFormatCategory.PLUGIN_EXPORTER, desc.category)
        assertNull(desc.coreFormat)
        assertTrue(desc.isPlugin)
        assertEquals("builtin_react_exporter", desc.pluginId)
        assertEquals(tool, desc.pluginTool)
    }

    @Test
    fun testBuildAllAvailableFiltersOnlyReportExporters() {
        val exporterTool =
            CustomTool(
                id = "react_exp",
                name = "React Exporter",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "node",
                arguments = "export.js",
                hook = ToolHook.REPORT_EXPORTER,
                outputExtension = ".tsx",
            )
        val nonExporterTool =
            CustomTool(
                id = "lookup_tool",
                name = "Lookup Tool",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "python3",
                arguments = "lookup.py",
                hook = ToolHook.MANUAL,
                outputExtension = null,
            )

        val all = ReportFormatDescriptor.buildAllAvailable(listOf(exporterTool, nonExporterTool))

        // PLUGIN core format enum should never be included in core formats
        assertFalse(all.any { it.id == "PLUGIN" && it.coreFormat == ReportOutputFormat.PLUGIN })

        // Standard core formats must be present
        assertTrue(all.any { it.id == "PDF" })
        assertTrue(all.any { it.id == "HTML" })
        assertTrue(all.any { it.id == "CSV" })
        assertTrue(all.any { it.id == "JSON" })
        assertTrue(all.any { it.id == "MARKDOWN" })
        assertTrue(all.any { it.id == "TEXT" })

        // Exporter tool must be present under PLUGIN: prefix
        assertTrue(all.any { it.id == "PLUGIN:react_exp" && it.isPlugin })

        // Non-exporter tool must NOT be present
        assertFalse(all.any { it.pluginId == "lookup_tool" })
    }

    @Test
    fun testExtractAndInjectSupportedFormatKeys() {
        val initialSchema = "{\"title\": \"Sample Schema\", \"type\": \"object\"}"
        val keys = listOf("HTML", "CSV", "PLUGIN:builtin_react_exporter")

        val injected = injectSupportedFormatKeys(initialSchema, keys)
        val extracted = extractSupportedFormatKeys(injected)

        assertEquals(keys, extracted)
        assertTrue(injected.contains("\"title\":\"Sample Schema\"") || injected.contains("\"title\": \"Sample Schema\""))

        // Round-trip with empty schema
        val emptyInjected = injectSupportedFormatKeys(null, listOf("PDF"))
        val emptyExtracted = extractSupportedFormatKeys(emptyInjected)
        assertEquals(listOf("PDF"), emptyExtracted)

        // Clearing formats
        val cleared = injectSupportedFormatKeys(injected, emptyList())
        assertEquals(emptyList(), extractSupportedFormatKeys(cleared))
    }

    @Test
    fun testResolveEffectiveFormatDescriptorsWithConfiguredPlugins() {
        val exporterTool =
            CustomTool(
                id = "react_exp",
                name = "React Exporter",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "node",
                arguments = "export.js",
                hook = ToolHook.REPORT_EXPORTER,
                outputExtension = ".tsx",
            )
        val schema = injectSupportedFormatKeys("{}", listOf("HTML", "PLUGIN:react_exp"))

        val report =
            ReportDefinitionModel(
                id = "test_rep",
                name = "Test Report",
                reportType = ReportType.CUSTOM,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.HTML,
                templateContent = "report title=\"Test\"\n",
                parametersSchema = schema,
            )

        val resolved = report.resolveEffectiveFormatDescriptors(listOf(exporterTool))
        assertEquals(2, resolved.size)
        assertEquals("HTML", resolved[0].id)
        assertEquals("PLUGIN:react_exp", resolved[1].id)
        assertTrue(resolved[1].isPlugin)
    }

    @Test
    fun testResolveEffectiveFormatDescriptorsDefaultsWhenEmpty() {
        val report =
            ReportDefinitionModel(
                id = "test_rep_default",
                name = "Test Default Report",
                reportType = ReportType.CUSTOM,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.CSV,
                templateContent = "report title=\"Default\"\n",
                parametersSchema = "{}",
            )

        val resolved = report.resolveEffectiveFormatDescriptors(emptyList())
        assertEquals(1, resolved.size)
        assertEquals("CSV", resolved[0].id)
        assertFalse(resolved[0].isPlugin)
    }
}
