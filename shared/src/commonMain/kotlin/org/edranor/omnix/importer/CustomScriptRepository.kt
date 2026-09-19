package org.edranor.omnix.importer

import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.settings.data.toDomainModel
import org.edranor.omnix.feature.settings.domain.CustomScriptModel

/**
 * Repository for managing user-defined custom JavaScript import scripts in SQLite.
 */
interface CustomScriptRepository {
    /**
     * Retrieves all saved custom scripts.
     *
     * @return List of [CustomScriptModel] records.
     */
    fun getAllScripts(): List<CustomScriptModel>

    /**
     * Retrieves a single custom script by its database ID.
     *
     * @param id The script ID.
     * @return Matching [CustomScriptModel], or null if not found.
     */
    fun getScriptById(id: Long): CustomScriptModel?

    /**
     * Inserts a new custom script.
     *
     * @param name User-assigned name for the script.
     * @param scriptContent JavaScript source code.
     */
    fun addScript(
        name: String,
        scriptContent: String,
    )

    /**
     * Updates an existing custom script by ID.
     *
     * @param id The script ID.
     * @param name Updated name.
     * @param scriptContent Updated JavaScript source code.
     */
    fun updateScript(
        id: Long,
        name: String,
        scriptContent: String,
    )

    /**
     * Deletes a custom script by its ID.
     *
     * @param id The script ID to delete.
     */
    fun deleteScript(id: Long)
}

/**
 * Concrete implementation of [CustomScriptRepository] backed by SQLDelight queries.
 *
 * @param database The [OmnixDatabase] instance.
 */
class CustomScriptRepositoryImpl(
    private val database: OmnixDatabase,
) : CustomScriptRepository {
    override fun getAllScripts(): List<CustomScriptModel> {
        return database.customScriptsQueries.selectAll().executeAsList().map { it.toDomainModel() }
    }

    override fun getScriptById(id: Long): CustomScriptModel? {
        return database.customScriptsQueries.selectById(id).executeAsOneOrNull()?.toDomainModel()
    }

    override fun addScript(
        name: String,
        scriptContent: String,
    ) {
        database.customScriptsQueries.insertScript(name, scriptContent)
    }

    override fun updateScript(
        id: Long,
        name: String,
        scriptContent: String,
    ) {
        database.customScriptsQueries.updateScript(name, scriptContent, id)
    }

    override fun deleteScript(id: Long) {
        database.customScriptsQueries.deleteScript(id)
    }
}

/**
 * Factory function creating a [CustomScriptRepository] backed by the given database.
 *
 * @param database The [OmnixDatabase] instance.
 * @return A new [CustomScriptRepository] instance.
 */
fun CustomScriptRepository(database: OmnixDatabase): CustomScriptRepository = CustomScriptRepositoryImpl(database)
