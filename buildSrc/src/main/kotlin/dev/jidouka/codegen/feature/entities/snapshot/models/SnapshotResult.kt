package dev.jidouka.codegen.feature.entities.snapshot.models

import dev.jidouka.codegen.core.messages.GenerationMessage

/**
 * The Snapshot Result.
 *
 * @property snapshot Every domain and entity that wasn't excluded. It's complete even when there are errors, so the run
 * record shows everything
 * @property warnings Problems that don't stop generation, for example a name that starts with a digit
 * @property errors Problems that stop generation, for example two entities that would get the same name
 */
internal data class SnapshotResult(
    val snapshot: Snapshot,
    val warnings: List<GenerationMessage>,
    val errors: List<GenerationMessage>,
)
