package org.edranor.omnix.feature.referencedata.domain

import kotlinx.serialization.json.Json
import org.edranor.omnix.core.utils.ExternalToolsLauncher

class ReferenceDataOverridesManager {
    private val jsonParser = Json { ignoreUnknownKeys = true }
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
}
