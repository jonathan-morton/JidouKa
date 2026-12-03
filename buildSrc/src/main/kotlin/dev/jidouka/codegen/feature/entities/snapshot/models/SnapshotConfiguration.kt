package dev.jidouka.codegen.feature.entities.snapshot.models

import dev.jidouka.codegen.core.aliases.EntityId
import dev.jidouka.codegen.core.patterns.WildcardPattern

/**
 * The configuration that shapes the snapshot.
 *
 * @property excludedDomains `entities { excludedDomains }`
 * @property excludedEntityPatterns `entities { exclude(pattern) }`
 * @property propertyNameOverrides `entities { propertyNameOverrides }`: property names chosen in the build script, by
 * entity ID, used in place of the names generated from object IDs
 */
internal data class SnapshotConfiguration(
    val excludedDomains: Set<String>,
    val excludedEntityPatterns: List<WildcardPattern>,
    val propertyNameOverrides: Map<EntityId, String>
)
