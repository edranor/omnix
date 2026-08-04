package org.edranor.timbrix.feature.referencedata.domain

import org.edranor.timbrix.database.Condition_grade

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
