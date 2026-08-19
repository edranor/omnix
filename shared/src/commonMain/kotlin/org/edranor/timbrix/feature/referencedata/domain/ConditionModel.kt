package org.edranor.timbrix.feature.referencedata.domain

import org.edranor.timbrix.database.Condition_grade

/**
 * Domain model representing a condition grade for a collectible.
 *
 * @property id The unique identifier of the condition.
 * @property code The code representing the condition grade.
 * @property description A description of the condition grade.
 */
data class ConditionModel(
    val id: Long,
    val code: String,
    val description: String?,
    val categoryId: String?,
)

/**
 * Converts a database Condition_grade entity to a domain ConditionModel.
 *
 * @return The domain representation of the condition grade.
 */
fun Condition_grade.toDomainModel(): ConditionModel {
    return ConditionModel(
        id = id,
        code = code,
        description = description,
        categoryId = category_id,
    )
}
