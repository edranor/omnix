package org.edranor.timbrix.feature.referencedata.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.referencedata.domain.ConditionModel
import org.edranor.timbrix.feature.referencedata.domain.toDomainModel

/**
 * Repository for managing item condition reference data in the database.
 * This class handles CRUD operations related to conditions.
 */
class ConditionsRepository(
    private val database: TimbrixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    /**
     * Retrieves a paginated flow of all conditions.
     *
     * @param limit The maximum number of records to retrieve (default is 1000).
     * @param offset The number of records to skip (default is 0).
     * @return A [Flow] emitting a list of [ConditionModel] objects.
     */
    fun getAllConditions(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<ConditionModel>> {
        return queries.getAllConditions(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    /**
     * Adds a new condition to the database.
     *
     * @param code The unique short code for the condition (e.g., "MNH", "VG").
     * @param description An optional full description of the condition.
     * @param categoryId An optional category ID associated with the condition.
     */
    fun addCondition(
        code: String,
        description: String?,
        categoryId: String?,
    ) {
        queries.insertCondition(code, description, categoryId)
    }

    /**
     * Updates an existing condition in the database.
     *
     * @param id The internal ID of the condition to update.
     * @param code The new code for the condition.
     * @param description The new description for the condition.
     * @param categoryId An optional category ID associated with the condition.
     */
    fun updateCondition(
        id: Long,
        code: String,
        description: String?,
        categoryId: String?,
    ) {
        queries.updateCondition(code, description, categoryId, id)
    }

    /**
     * Deletes a condition from the database by its ID.
     *
     * @param id The ID of the condition to delete.
     */
    fun deleteCondition(id: Long) {
        queries.deleteCondition(id)
    }

    /**
     * Counts the number of items associated with a specific condition.
     *
     * @param conditionId The ID of the condition.
     * @return The number of items linked to this condition.
     */
    fun countConditionItems(conditionId: Long): Long {
        return queries.countConditionItems(conditionId).executeAsOne()
    }
}
