package dev.jidouka.codegen.feature.entities.naming

import dev.jidouka.codegen.core.aliases.EntityId
import dev.jidouka.codegen.core.messages.GenerationMessages
import dev.jidouka.codegen.core.naming.ConvertToValidKotlinNameUseCase
import dev.jidouka.codegen.core.naming.KotlinName
import dev.jidouka.codegen.feature.entities.naming.models.EntityName
import dev.jidouka.codegen.feature.entities.naming.models.EntityNamesResult
import dev.jidouka.common.network.utils.EntityIdParts

/** Chooses the property name each entity is generated as, and reports names that can't be generated. */
internal class ResolveEntityNamesUseCase(
    private val convertToValidKotlinNameUseCase: ConvertToValidKotlinNameUseCase,
) {
    /**
     * Names the property each entity is generated as, and checks the names within each domain.
     *
     * Automations refer to an entity through a generated property on its domain's entities class: `light.desk_zone`
     * becomes `deskZone` on `LightEntities`. The name comes from the object ID, unless the build script gives one in
     * `entities { propertyNameOverrides }`. Names that are invalid, reserved, or shared within a domain are errors.
     *
     * @param entities Every entity to name, by its split ID
     * @param propertyNameOverrides The property names chosen in the build script, by entity ID, for example
     * `light.tv_surroundings` to `tvSurroundingsMain`. Each replaces the name generated from the object ID and is used
     * as written once it's checked to be a valid Kotlin name
     * @return The property and class names, and every warning and error
     */
    fun resolve(
        entities: List<EntityIdParts>,
        propertyNameOverrides: Map<EntityId, String>
    ): EntityNamesResult {
        val messages = GenerationMessages()
        val entityIds = entities.map { entityIdParts ->
            entityIdParts.entityId
        }.toSet()

        propertyNameOverrides.keys.filterNot { entityId ->
            entityIds.contains(entityId)
        }.forEach { entityId ->
            messages.warning(
                subject = entityId,
                text = "$entityId has a propertyNameOverrides entry but isn't in Home Assistant, or is excluded."
            )
        }

        val entityNames = entities.groupBy { entityIdParts ->
            entityIdParts.domainId
        }.values.flatMap { domainEntityIdParts ->
            val domainEntityNames = domainEntityIdParts.mapNotNull { entityIdParts ->
                propertyName(
                    parts = entityIdParts,
                    propertyNameOverride = propertyNameOverrides[entityIdParts.entityId],
                    messages = messages
                )?.let { propertyName ->
                    entityIdParts.entityId to EntityName(
                        propertyName = propertyName,
                        className = convertToValidKotlinNameUseCase.className(propertyName)
                    )
                }
            }.toMap()

            checkReserved(domainEntityNames, messages)
            checkCollisions(domainEntityNames, messages)

            domainEntityNames.toList()
        }.toMap()

        return EntityNamesResult(
            entityNames = entityNames,
            warnings = messages.warnings,
            errors = messages.errors
        )
    }

    private fun propertyName(
        parts: EntityIdParts,
        propertyNameOverride: String?,
        messages: GenerationMessages
    ): KotlinName? {
        val entityId = parts.entityId

        propertyNameOverride?.let {
            if (KotlinName.isValid(propertyNameOverride)) {
                return KotlinName(propertyNameOverride)
            }

            messages.error(
                subject = entityId,
                text = "$entityId: propertyNameOverrides value '$propertyNameOverride' isn't a valid Kotlin name."
            )

            return null
        }

        val kotlinName = convertToValidKotlinNameUseCase.propertyName(parts.objectId)

        kotlinName ?: run {
            messages.error(
                subject = entityId,
                text = "$entityId: the object ID is an invalid Kotlin property name, so it can't be named. $RENAME_ADVICE."
            )

            return null
        }

        if (kotlinName.startsWithDigit) {
            messages.warning(
                subject = entityId,
                text = "$entityId: name starts with a digit, generated as '${kotlinName.value}'. " +
                        "$RENAME_ADVICE to avoid the underscore."
            )
        }

        return kotlinName
    }

    private fun checkReserved(
        entityNames: Map<EntityId, EntityName>,
        messages: GenerationMessages
    ) {
        entityNames.forEach { (entityId, entityName) ->
            if (entityName.propertyName.value == ALL_PROPERTY) {
                messages.error(
                    entityId,
                    "$entityId: '${entityName.propertyName.value}' is reserved for the domain's list of entities. " +
                            "$RENAME_ADVICE."
                )
            }

            if (entityName.className.value == COMPANION_CLASS) {
                messages.error(
                    entityId,
                    "$entityId: its class would be named $COMPANION_CLASS, which Kotlin uses for companion objects. " +
                            "$RENAME_ADVICE."
                )
            }
        }
    }

    private fun checkCollisions(
        entityNames: Map<EntityId, EntityName>,
        messages: GenerationMessages
    ) {
        entityNames.entries.groupBy({ it.value.propertyName }, { it.key })
            .filterValues { entityIds ->
                entityIds.size > 1
            }.forEach { (propertyName, entityIds) ->
                val sortedIds = entityIds.sorted()
                messages.error(
                    sortedIds.first(),
                    "${joined(sortedIds)} ${if (sortedIds.size == 2) "both" else "all"} generate '${propertyName.value}'. " +
                            if (sortedIds.size == 2) {
                                "Rename one of them in Home Assistant, or set its name with propertyNameOverrides."
                            } else {
                                "Rename all but one in Home Assistant, or set their names with propertyNameOverrides."
                            }
                )
            }

        entityNames.entries
            .groupBy({ it.value.className }, { it.key })
            .filterValues { entityIds -> entityIds.map { entityNames.getValue(it).propertyName }.distinct().size > 1 }
            .forEach { (className, entityIds) ->
                val sorted = entityIds.sorted()
                messages.error(
                    sorted.first(),
                    "${joined(sorted.map { "$it ('${entityNames.getValue(it).propertyName.value}')" })} would ${if (sorted.size == 2) "both" else "all"} generate class '${className.value}'. " +
                            "Add a propertyNameOverrides entry so their names differ by more than the first letter's case."
                )
            }
    }

    private fun joined(items: List<String>): String {
        return if (items.size <= 2) items.joinToString(" and ") else items.dropLast(1)
            .joinToString(", ") + " and " + items.last()
    }


    private companion object {
        /** `XEntities.all`, the domain's list of entities. */
        private const val ALL_PROPERTY = "all"

        /** The default name of a companion object, which a nested class can't share. */
        private const val COMPANION_CLASS = "Companion"

        /** How to fix a name: in Home Assistant, or in the build script. */
        private const val RENAME_ADVICE =
            "Rename the entity in Home Assistant, or set its name with propertyNameOverrides"
    }
}
