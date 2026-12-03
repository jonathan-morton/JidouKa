package dev.jidouka.codegen.feature.entities.naming.models

import dev.jidouka.codegen.core.naming.KotlinName

/**
 * The names an entity is generated with.
 *
 * @property propertyName Its property on the domain's entities class, for example `deskZone`
 * @property className Its class in the domain's state class, for example `DeskZone` in `LightState.DeskZone`. It comes
 * from [propertyName], so a `propertyNameOverrides` name carries over
 */
internal data class EntityName(
    val propertyName: KotlinName,
    val className: KotlinName,
)
