package dev.jidouka.codegen.feature.entities.snapshot.models

import dev.jidouka.codegen.core.aliases.EntityId

/**
 * One entity.
 *
 * @property entityId For example `light.desk_zone`
 * @property objectId For example `desk_zone`
 * @property propertyName Its property on the domain's entities class, for example `deskZone`
 * @property className Its class in the domain's state class, for example `DeskZone` in `LightState.DeskZone`
 */
internal data class HaEntity(
    val entityId: EntityId,
    val objectId: String,
    val propertyName: String,
    val className: String,
)
