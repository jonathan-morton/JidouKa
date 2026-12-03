package dev.jidouka.codegen.feature.entities.naming.models

import dev.jidouka.codegen.core.aliases.EntityId
import dev.jidouka.codegen.core.messages.GenerationMessage

/**
 * What `ResolveEntityNamesUseCase` worked out.
 *
 * @property entityNames The names each entity is generated with, by entity ID, for example `deskZone` and `DeskZone`
 * for `light.desk_zone`. A `propertyNameOverrides` entry is used in place of the generated property name. An entity
 * that can't be named is left out, with an error
 */
internal data class EntityNamesResult(
    val entityNames: Map<EntityId, EntityName>,
    val warnings: List<GenerationMessage>,
    val errors: List<GenerationMessage>,
)
