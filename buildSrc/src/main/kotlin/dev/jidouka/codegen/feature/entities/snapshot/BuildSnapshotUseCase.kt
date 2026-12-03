package dev.jidouka.codegen.feature.entities.snapshot

import dev.jidouka.codegen.core.messages.GenerationMessages
import dev.jidouka.codegen.core.naming.ConvertToValidKotlinNameUseCase
import dev.jidouka.codegen.feature.entities.naming.ResolveEntityNamesUseCase
import dev.jidouka.codegen.feature.entities.naming.models.EntityNamesResult
import dev.jidouka.codegen.feature.entities.snapshot.models.DomainSummary
import dev.jidouka.codegen.feature.entities.snapshot.models.HaEntity
import dev.jidouka.codegen.feature.entities.snapshot.models.ObservedEntity
import dev.jidouka.codegen.feature.entities.snapshot.models.Snapshot
import dev.jidouka.codegen.feature.entities.snapshot.models.SnapshotConfiguration
import dev.jidouka.codegen.feature.entities.snapshot.models.SnapshotResult
import dev.jidouka.common.network.utils.EntityIdParts

/** Turns the entities Home Assistant reports into the snapshot that code is generated from. */
internal class BuildSnapshotUseCase(
    private val resolveEntityNamesUseCase: ResolveEntityNamesUseCase,
    private val convertToValidKotlinNameUseCase: ConvertToValidKotlinNameUseCase,
) {

    /**
     * Builds the snapshot: drops excluded domains and entities, groups the rest by domain, sorts, then names them.
     *
     * An entity ID that isn't `domain.object_id` is skipped with a warning, and so is an exclude pattern that matches
     * no entity.
     *
     * @param entities The entities as observed
     * @param configuration The settings that shape the snapshot
     * @return The snapshot, with every warning and error from building it
     */
    fun build(
        entities: List<ObservedEntity>,
        configuration: SnapshotConfiguration
    ): SnapshotResult {
        val messages = GenerationMessages()

        val splitEntities = entities.mapNotNull { entity ->
            split(entity, messages)
        }

        configuration.excludedEntityPatterns.filter { pattern ->
            splitEntities.none { pattern.matches(it.observed.entityId) }
        }.forEach { pattern ->
            messages.warning(pattern.text, "entities { exclude(\"$pattern\") } matches no entity in Home Assistant.")
        }

        val includedSplitEntities = splitEntities.filter { splitEntity ->
            configuration.excludedDomains.contains(splitEntity.parts.domainId).not()
                    && configuration.excludedEntityPatterns.none { it.matches(splitEntity.observed.entityId) }
        }

        val splitEntitiesByDomain = includedSplitEntities.groupBy {
            it.parts.domainId
        }.toSortedMap()

        val entityNamesResult = resolveEntityNamesUseCase.resolve(
            entities = includedSplitEntities.map { it.parts },
            propertyNameOverrides = configuration.propertyNameOverrides
        )

        val domainSummary = splitEntitiesByDomain.map { (domainId, entityMembers) ->
            buildDomainSummary(
                domainId = domainId,
                entityMembers = entityMembers,
                entityNamesResult = entityNamesResult
            )
        }

        return SnapshotResult(
            snapshot = Snapshot(domainSummary),
            warnings = messages.warnings + entityNamesResult.warnings,
            errors = messages.errors + entityNamesResult.errors
        )
    }

    private fun split(entity: ObservedEntity, messages: GenerationMessages): SplitEntity? {
        return try {
            SplitEntity(
                observed = entity,
                parts = EntityIdParts.parse(entity.entityId)
            )
        } catch (_: IllegalArgumentException) {
            messages.warning(
                entity.entityId,
                "${entity.entityId}: Home Assistant sent an entity ID that isn't 'domain.object_id', so it's skipped."
            )
            null
        } catch (exception: Exception) {
            messages.warning(
                entity.entityId,
                "${entity.entityId}: Unable to parse the entity ID\n ${exception.message}"
            )
            null
        }
    }

    private fun buildDomainSummary(
        domainId: String,
        entityMembers: List<SplitEntity>,
        entityNamesResult: EntityNamesResult,
    ): DomainSummary {
        val domainName = requireNotNull(convertToValidKotlinNameUseCase.propertyName(domainId)) {
            "Domain '$domainId' has no letter or digit"
        }

        val entities = entityMembers.sortedBy {
            it.observed.entityId
        }.mapNotNull { entityMember ->
            val entityId = entityMember.observed.entityId
            val entityName = entityNamesResult.entityNames[entityId] ?: return@mapNotNull null
            HaEntity(
                entityId = entityId,
                objectId = entityMember.parts.objectId,
                propertyName = entityName.propertyName.value,
                className = entityName.className.value
            )
        }

        return DomainSummary(
            domainId = domainId,
            propertyName = domainName.value,
            classPrefix = convertToValidKotlinNameUseCase.className(domainName).value,
            entities = entities
        )
    }

    private data class SplitEntity(
        val observed: ObservedEntity,
        val parts: EntityIdParts,
    )
}