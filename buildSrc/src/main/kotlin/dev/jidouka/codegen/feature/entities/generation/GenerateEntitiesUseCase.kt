package dev.jidouka.codegen.feature.entities.generation

import dev.jidouka.codegen.core.homeassistant.HomeAssistantNotRunningException
import dev.jidouka.codegen.core.homeassistant.usecases.FetchCoreConfigurationUseCase
import dev.jidouka.codegen.core.homeassistant.usecases.FetchEntityStatesUseCase
import dev.jidouka.codegen.core.messages.GenerationMessage
import dev.jidouka.codegen.feature.entities.generation.models.EntitiesConfiguration
import dev.jidouka.codegen.feature.entities.generation.models.GenerationResult
import dev.jidouka.codegen.feature.entities.generation.models.RunRecord
import dev.jidouka.codegen.feature.entities.generation.repositories.RunRecordRepository
import dev.jidouka.codegen.feature.entities.snapshot.BuildSnapshotUseCase
import dev.jidouka.codegen.feature.entities.snapshot.models.ObservedEntity
import dev.jidouka.common.configuration.HomeAssistantConfiguration
import java.io.File
import java.io.IOException
import kotlin.time.Clock

internal class GenerateEntitiesUseCase(
    private val fetchCoreConfigurationUseCase: FetchCoreConfigurationUseCase,
    private val fetchEntityStatesUseCase: FetchEntityStatesUseCase,
    private val buildSnapshotUseCase: BuildSnapshotUseCase,
    @Deprecated("Temporary: run record, deleted with RunRecord")
    private val runRecordRepository: RunRecordRepository,
    @Deprecated("Temporary: run record, deleted with RunRecord")
    private val clock: Clock
) {
    suspend fun generate(
        homeAssistantConfiguration: HomeAssistantConfiguration,
        entitiesConfiguration: EntitiesConfiguration,
        runRecordDirectory: File,
    ): GenerationResult {
        val startedAt = clock.now()

        val coreConfiguration = fetchCoreConfigurationUseCase.fetchRunningConfiguration(homeAssistantConfiguration)
            .getOrElse { exception ->
                if (exception !is HomeAssistantNotRunningException) {
                    return GenerationResult.FetchFailed(exception)
                }
                // Temporary: run record, deleted with RunRecord
                val record = RunRecord(
                    startedAt = startedAt,
                    coreConfiguration = exception.configuration,
                    states = emptyList(),
                    snapshot = null,
                    warnings = emptyList(),
                    errors = listOf(GenerationMessage(HOME_ASSISTANT_SUBJECT, exception.message)),
                )
                return finish(record, runRecordDirectory)
            }

        val states = fetchEntityStatesUseCase.fetchStates(homeAssistantConfiguration)
            .getOrElse { exception ->
                return GenerationResult.FetchFailed(exception)
            }

        val observedEntities = states.map { state ->
            ObservedEntity(state.entityId)
        }

        val snapshotResult = buildSnapshotUseCase.build(
            entities = observedEntities,
            configuration = entitiesConfiguration.snapshot
        )

        // Temporary: run record, deleted with RunRecord
        val record = RunRecord(
            startedAt = startedAt,
            coreConfiguration = coreConfiguration,
            states = states,
            snapshot = snapshotResult.snapshot,
            warnings = snapshotResult.warnings.sorted(),
            errors = snapshotResult.errors.sorted(),
        )

        return finish(record, runRecordDirectory)
    }

    /** Saves the record, then turns it into the outcome. A record that can't be written is a warning, not a failure. */
    @Deprecated("Temporary: run record, deleted with RunRecord")
    private fun finish(record: RunRecord, runRecordDirectory: File): GenerationResult {
        val savedToFile: File?
        val warnings: List<GenerationMessage> = buildList {
            addAll(record.warnings)
            savedToFile = try {
                runRecordRepository.save(runRecordDirectory, record)
            } catch (exception: IOException) {
                add(
                    GenerationMessage(
                        RUN_RECORD_SUBJECT,
                        "Couldn't write the run record to $runRecordDirectory: ${exception.message}"
                    )
                )
                null
            }
            sort()
        }

        val snapshot = record.snapshot
        return if (record.errors.isEmpty() && snapshot != null) {
            GenerationResult.Parsed(snapshot, warnings, savedToFile)
        } else {
            GenerationResult.Failed(record.errors, warnings, savedToFile)
        }
    }

    private companion object {
        private const val HOME_ASSISTANT_SUBJECT = "homeassistant"

        @Deprecated("Temporary: run record, deleted with RunRecord")
        private const val RUN_RECORD_SUBJECT = "run record"
    }
}