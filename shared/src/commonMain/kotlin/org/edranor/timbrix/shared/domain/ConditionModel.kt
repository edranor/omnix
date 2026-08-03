package org.edranor.timbrix.shared.domain

import org.edranor.timbrix.shared.db.Condition_grade

data class ConditionModel(
    val id: Long,
    val code: String,
    val description: String?,
)

fun Condition_grade.toDomainModel(): ConditionModel {
    return ConditionModel(
        id = id,
        code = code,
        description = description,
    )
}
