package dev.jidouka.codegen.feature.entities.snapshot.models

import dev.jidouka.codegen.core.aliases.EntityId

/**
 * One entity as observed. Until memory exists, it's built straight from this run's `StateData`.
 *
 * @property entityId The entity ID, for example `light.desk_zone`
 */
internal data class ObservedEntity(
    val entityId: EntityId,
)
