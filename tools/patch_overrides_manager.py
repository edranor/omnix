import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/domain/ReferenceDataOverridesManager.kt", "r") as f:
    content = f.read()

replacement = """package org.edranor.omnix.feature.referencedata.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.utils.ExternalToolsLauncher

class ReferenceDataOverridesManager {
    private val jsonParser = Json { ignoreUnknownKeys = true }
    private val jsonSerializer = Json { encodeDefaults = true; prettyPrint = true }
    private val launcher = ExternalToolsLauncher()

    fun getOverrides(
        filename: String = "reference_data.json",
        customPath: String? = null,
    ): ReferenceDataOverrides {
        val blueprintsDir = if (customPath.isNullOrBlank()) launcher.getLayoutsDir() else customPath
        val externalJson = launcher.readTextFile(blueprintsDir, filename)
        if (!externalJson.isNullOrBlank()) {
            try {
                return jsonParser.decodeFromString<ReferenceDataOverrides>(externalJson)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return ReferenceDataOverrides()
    }

    fun saveOverrides(
        overrides: ReferenceDataOverrides,
        filename: String,
        customPath: String? = null,
    ): Boolean {
        val blueprintsDir = if (customPath.isNullOrBlank()) launcher.getLayoutsDir() else customPath
        return try {
            val jsonString = jsonSerializer.encodeToString(overrides)
            launcher.writeTextFile(blueprintsDir, filename, jsonString)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
"""

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/domain/ReferenceDataOverridesManager.kt", "w") as f:
    f.write(replacement)
