package dev.jidouka.codegen.feature.entities.generation.models

import dev.jidouka.codegen.core.messages.GenerationMessage
import dev.jidouka.codegen.feature.entities.snapshot.models.Snapshot
import java.io.File

internal sealed interface GenerationResult {
    /**
     * The snapshot was built with no errors.
     *
     * @property warnings Sorted by subject
     * @property runRecord The run record's folder, or null if it couldn't be written
     */
    data class Parsed(
        val snapshot: Snapshot,
        val warnings: List<GenerationMessage>,
        @Deprecated("Temporary: run record, deleted with RunRecord")
        val runRecord: File?
    ) : GenerationResult

    /**
     * Something the user must fix stops generation: every error, collected so the run fails once.
     *
     * @property errors Sorted by subject
     * @property warnings Sorted by subject
     * @property runRecord The run record's folder, or null if it couldn't be written
     */
    data class Failed(
        val errors: List<GenerationMessage>,
        val warnings: List<GenerationMessage>,
        @Deprecated("Temporary: run record, deleted with RunRecord")
        val runRecord: File?,
    ) : GenerationResult

    /**
     * Home Assistant couldn't be reached or read. The task maps [cause] to a hint, as before.
     *
     * @property cause The client's or repository's exception
     */
    data class FetchFailed(val cause: Throwable) : GenerationResult
}