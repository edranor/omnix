package org.edranor.timbrix.shared.domain

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.timbrix.shared.db.TimbrixDatabase

class ConditionsRepository(
    private val database: TimbrixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    fun getAllConditions(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<ConditionModel>> {
        return queries.getAllConditions(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun addCondition(
        code: String,
        description: String?,
    ) {
        queries.insertCondition(code, description)
    }

    fun updateCondition(
        id: Long,
        code: String,
        description: String?,
    ) {
        queries.updateCondition(code, description, id)
    }

    fun deleteCondition(id: Long) {
        queries.deleteCondition(id)
    }

    fun countConditionItems(conditionId: Long): Long {
        return queries.countConditionItems(conditionId).executeAsOne()
    }
}
