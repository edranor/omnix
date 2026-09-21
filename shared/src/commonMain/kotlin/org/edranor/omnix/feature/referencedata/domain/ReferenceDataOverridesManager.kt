package org.edranor.omnix.feature.referencedata.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.utils.ExternalToolsLauncher

/**
 * Manager handling the reading and writing of reference data overrides (e.g. `*_reference_data.json`)
 * to the disk layouts directory.
 */
class ReferenceDataOverridesManager(
    private val settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
) {
    private val jsonParser = Json { ignoreUnknownKeys = true }
    private val jsonSerializer =
        Json {
            encodeDefaults = true
            prettyPrint = true
        }
    private val launcher = ExternalToolsLauncher()

    private fun resolveDir(customPath: String?): String {
        if (!customPath.isNullOrBlank()) return customPath
        val configured = settingsRepository?.referenceDataLocation?.value
        if (!configured.isNullOrBlank()) return configured
        return launcher.getReferenceDataDir()
    }

    /**
     * Reads and parses a reference data overrides JSON file from the layouts directory or custom path.
     *
     * @param filename Filename to load (defaults to "reference_data.json").
     * @param customPath Optional directory override.
     * @return The parsed [ReferenceDataOverrides] or an empty instance if file is missing or invalid.
     */
    fun getOverrides(
        filename: String = "reference_data.json",
        customPath: String? = null,
    ): ReferenceDataOverrides {
        val referenceDir = resolveDir(customPath)
        val externalJson = launcher.readTextFile(referenceDir, filename)
        if (!externalJson.isNullOrBlank()) {
            try {
                val parsed = jsonParser.decodeFromString<ReferenceDataOverrides>(externalJson)
                val defaultFallback = SysReferenceDataDefaults.getDefaultOverrides(filename)
                return if (parsed.locations.isEmpty() && defaultFallback != null && defaultFallback.locations.isNotEmpty()) {
                    parsed.copy(locations = defaultFallback.locations)
                } else {
                    parsed
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return SysReferenceDataDefaults.getDefaultOverrides(filename) ?: ReferenceDataOverrides()
    }

    /**
     * Serializes and writes reference data overrides to a file on disk.
     *
     * @param overrides The overrides model to serialize.
     * @param filename Destination filename.
     * @param customPath Optional directory override.
     * @return `true` if file write succeeded; `false` otherwise.
     */
    fun saveOverrides(
        overrides: ReferenceDataOverrides,
        filename: String,
        customPath: String? = null,
    ): Boolean {
        val referenceDir = resolveDir(customPath)
        return try {
            val jsonString = jsonSerializer.encodeToString(overrides)
            launcher.writeTextFile(referenceDir, filename, jsonString)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
