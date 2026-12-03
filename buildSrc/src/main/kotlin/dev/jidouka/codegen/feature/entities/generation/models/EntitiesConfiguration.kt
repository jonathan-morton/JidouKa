package dev.jidouka.codegen.feature.entities.generation.models

import dev.jidouka.codegen.feature.entities.snapshot.models.SnapshotConfiguration

/**
 * The build script's settings for entity generation, from the `entities { }` block.
 *
 * @property snapshot Which domains and entities are generated, and the property names chosen for them
 */
internal data class EntitiesConfiguration(
    val snapshot: SnapshotConfiguration,
)
