package dev.jidouka.codegen.feature.entities.generation.models

import dev.jidouka.codegen.core.messages.GenerationMessage
import dev.jidouka.codegen.feature.entities.snapshot.models.Snapshot
import dev.jidouka.common.network.models.hass.websocket.CoreConfigurationData
import dev.jidouka.common.network.models.hass.websocket.StateData
import kotlin.time.Instant

/**
 * What one run fetched, built and reported, kept for analysis. It isn't memory.
 *
 * @property startedAt When the run started, which names its folder
 * @property coreConfiguration The `get_config` result
 * @property states The `get_states` result, empty when the guard stopped the run
 * @property snapshot The snapshot, or null when the guard stopped the run
 */
@Deprecated("Temporary run record for tuning JDKA-52/JDKA-53. Deleted when memory lands. Don't refine its structure or names.")
internal data class RunRecord(
    val startedAt: Instant,
    val coreConfiguration: CoreConfigurationData,
    val states: List<StateData>,
    val snapshot: Snapshot?,
    val warnings: List<GenerationMessage>,
    val errors: List<GenerationMessage>,
)
