package org.edranor.omnix.importer

/**
 * Represents the result of an import operation.
 */

data class ImportResult(
    val importedCount: Int,
    val errors: List<String> = emptyList(),
    val settingsToImport: Map<String, String>? = null,
    val expectedCount: Int? = null,
    val skippedCount: Int = 0,
)
