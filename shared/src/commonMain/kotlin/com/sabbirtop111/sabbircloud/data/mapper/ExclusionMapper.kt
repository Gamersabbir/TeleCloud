package com.sabbirtop111.sabbircloud.data.mapper

import com.sabbirtop111.sabbircloud.data.local.entity.ExclusionEntity
import com.sabbirtop111.sabbircloud.domain.model.Exclusion

fun ExclusionEntity.toDomain(): Exclusion = Exclusion(
    id = id,
    type = type,
    value = value,
    enabled = enabled,
    createdAt = createdAt
)
