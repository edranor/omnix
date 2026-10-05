package org.edranor.omnix.feature.referencedata.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.logging.OmnixLogger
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

    /**
     * Resolves the reference data directory path from custom override, settings, or system default.
     *
     * @param customPath Optional directory override.
     * @return The resolved directory path.
     */
    fun resolveDir(customPath: String? = null): String {
        if (!customPath.isNullOrBlank()) return customPath
        val configured = settingsRepository?.referenceDataLocation?.value
        if (!configured.isNullOrBlank()) return configured
        return launcher.getReferenceDataDir()
    }

    /**
     * Reads all reference data override files, combining user override files on disk
     * in the ReferenceData directory with factory defaults (e.g. colnect_reference_data.json, reference_data.json).
     *
     * @param customPath Optional directory override.
     * @return List of parsed [ReferenceDataOverrides].
     */
    fun getAllOverrides(customPath: String? = null): List<ReferenceDataOverrides> {
        val referenceDir = resolveDir(customPath)
        val files = launcher.listJsonFiles(referenceDir).filter { it.endsWith("_reference_data.json") }
        val defaultFiles =
            listOf(
                "colnect_reference_data.json",
                "reference_data.json",
            )
        val combinedFiles = (files + defaultFiles).distinct()
        return combinedFiles.map { getOverrides(it, customPath) }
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
                var result = parsed
                if (result.locations.isEmpty() && defaultFallback != null && defaultFallback.locations.isNotEmpty()) {
                    result = result.copy(locations = defaultFallback.locations)
                }
                if (result.currencies.isEmpty() && defaultFallback != null && defaultFallback.currencies.isNotEmpty()) {
                    result = result.copy(currencies = defaultFallback.currencies)
                }
                if (result.certificationServices.isEmpty() && defaultFallback != null && defaultFallback.certificationServices.isNotEmpty()) {
                    result = result.copy(certificationServices = defaultFallback.certificationServices)
                }
                if (result.countryGroups.isEmpty() && defaultFallback != null && defaultFallback.countryGroups.isNotEmpty()) {
                    result = result.copy(countryGroups = defaultFallback.countryGroups)
                }
                return result
            } catch (e: Exception) {
                OmnixLogger.w("ReferenceDataOverridesManager", "Failed to parse reference data overrides from $filename: ${e.message}", e)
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
            OmnixLogger.w("ReferenceDataOverridesManager", "Failed to save reference data overrides to $filename: ${e.message}", e)
            false
        }
    }
}
