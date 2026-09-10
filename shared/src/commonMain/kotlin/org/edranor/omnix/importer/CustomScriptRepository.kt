package org.edranor.omnix.importer

import org.edranor.omnix.database.Custom_script as CustomScript
import org.edranor.omnix.database.OmnixDatabase

class CustomScriptRepository(
    private val database: OmnixDatabase,
) {
    fun getAllScripts(): List<CustomScript> {
        return database.customScriptsQueries.selectAll().executeAsList()
    }

    fun getScriptById(id: Long): CustomScript? {
        return database.customScriptsQueries.selectById(id).executeAsOneOrNull()
    }

    fun addScript(
        name: String,
        scriptContent: String,
    ) {
        database.customScriptsQueries.insertScript(name, scriptContent)
    }

    fun updateScript(
        id: Long,
        name: String,
        scriptContent: String,
    ) {
        database.customScriptsQueries.updateScript(name, scriptContent, id)
    }

    fun deleteScript(id: Long) {
        database.customScriptsQueries.deleteScript(id)
    }
}
