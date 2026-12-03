package dev.jidouka.codegen.feature.entities.generation

import dev.jidouka.codegen.BaseUnitTest
import dev.jidouka.codegen.core.homeassistant.HomeAssistantNotRunningException
import dev.jidouka.codegen.core.homeassistant.usecases.FetchCoreConfigurationUseCase
import dev.jidouka.codegen.core.homeassistant.usecases.FetchEntityStatesUseCase
import dev.jidouka.codegen.core.messages.GenerationMessage
import dev.jidouka.codegen.feature.entities.generation.models.EntitiesConfiguration
import dev.jidouka.codegen.feature.entities.generation.models.GenerationResult
import dev.jidouka.codegen.feature.entities.generation.models.RunRecord
import dev.jidouka.codegen.feature.entities.generation.repositories.RunRecordRepository
import dev.jidouka.codegen.feature.entities.snapshot.BuildSnapshotUseCase
import dev.jidouka.codegen.feature.entities.snapshot.models.DomainSummary
import dev.jidouka.codegen.feature.entities.snapshot.models.HaEntity
import dev.jidouka.codegen.feature.entities.snapshot.models.ObservedEntity
import dev.jidouka.codegen.feature.entities.snapshot.models.Snapshot
import dev.jidouka.codegen.feature.entities.snapshot.models.SnapshotConfiguration
import dev.jidouka.codegen.feature.entities.snapshot.models.SnapshotResult
import dev.jidouka.common.configuration.HomeAssistantConfiguration
import dev.jidouka.common.network.models.hass.websocket.CoreConfigurationData
import dev.jidouka.common.network.models.hass.websocket.StateData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import java.io.File
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class GenerateEntitiesUseCaseTest : BaseUnitTest() {
    @MockK
    private lateinit var fetchCoreConfigurationUseCase: FetchCoreConfigurationUseCase

    @MockK
    private lateinit var fetchEntityStatesUseCase: FetchEntityStatesUseCase

    @MockK
    private lateinit var buildSnapshotUseCase: BuildSnapshotUseCase

    @Deprecated("Temporary: run record, deleted with RunRecord")
    @MockK
    private lateinit var runRecordRepository: RunRecordRepository

    @Deprecated("Temporary: run record, deleted with RunRecord")
    @MockK
    private lateinit var clock: Clock

    private lateinit var useCase: GenerateEntitiesUseCase

    override fun setUp() {
        super.setUp()
        useCase = GenerateEntitiesUseCase(
            fetchCoreConfigurationUseCase,
            fetchEntityStatesUseCase,
            buildSnapshotUseCase,
            runRecordRepository,
            clock
        )
        every { clock.now() } returns startedAt
        coEvery { fetchCoreConfigurationUseCase.fetchRunningConfiguration(configuration) } returns Result.success(
            running
        )
        coEvery { fetchEntityStatesUseCase.fetchStates(configuration) } returns Result.success(states)
        every { buildSnapshotUseCase.build(observedEntities, snapshotConfiguration) } returns cleanSnapshotResult
        every { runRecordRepository.save(runRecordDirectory, any()) } returns recordFolder
    }

    @Test
    fun `checks the guard before fetching states`() = runTest {
        coEvery { fetchCoreConfigurationUseCase.fetchRunningConfiguration(configuration) } returns
                Result.failure(HomeAssistantNotRunningException(starting))

        generate()

        coVerify(exactly = 0) { fetchEntityStatesUseCase.fetchStates(any()) }
    }

    @Test
    fun `a run that isn't RUNNING fails with one error and is recorded`() = runTest {
        val notRunning = HomeAssistantNotRunningException(starting)
        coEvery { fetchCoreConfigurationUseCase.fetchRunningConfiguration(configuration) } returns
                Result.failure(notRunning)

        val failed = assertIs<GenerationResult.Failed>(generate())

        assertEquals(listOf(notRunning.message), failed.errors.map { it.text })
        val record = slot<RunRecord>()
        verify { runRecordRepository.save(runRecordDirectory, capture(record)) }
        assertEquals(starting, record.captured.coreConfiguration)
        assertTrue(record.captured.states.isEmpty())
        assertNull(record.captured.snapshot)
    }

    @Test
    fun `a get_config failure returns FetchFailed and records nothing`() = runTest {
        val failure = IllegalStateException()
        coEvery { fetchCoreConfigurationUseCase.fetchRunningConfiguration(configuration) } returns
                Result.failure(failure)

        assertSame(failure, assertIs<GenerationResult.FetchFailed>(generate()).cause)
        verify(exactly = 0) { runRecordRepository.save(any(), any()) }
    }

    @Test
    fun `a get_states failure returns FetchFailed and records nothing`() = runTest {
        val failure = IllegalStateException()
        coEvery { fetchEntityStatesUseCase.fetchStates(configuration) } returns Result.failure(failure)

        assertSame(failure, assertIs<GenerationResult.FetchFailed>(generate()).cause)
        verify(exactly = 0) { runRecordRepository.save(any(), any()) }
    }

    @Test
    fun `snapshot errors fail the run once, sorted by subject`() = runTest {
        every { buildSnapshotUseCase.build(observedEntities, snapshotConfiguration) } returns
                cleanSnapshotResult.copy(errors = listOf(secondError, firstError))

        val failed = assertIs<GenerationResult.Failed>(generate())

        assertEquals(listOf(firstError, secondError), failed.errors)
    }

    @Test
    fun `warnings are sorted by subject`() = runTest {
        every { buildSnapshotUseCase.build(observedEntities, snapshotConfiguration) } returns
                cleanSnapshotResult.copy(warnings = listOf(secondWarning, firstWarning))

        val parsed = assertIs<GenerationResult.Parsed>(generate())

        assertEquals(listOf(firstWarning, secondWarning), parsed.warnings)
    }

    @Test
    fun `a run with no errors returns Parsed with the snapshot and the record's folder`() = runTest {
        assertEquals(GenerationResult.Parsed(snapshot, emptyList(), recordFolder), generate())
    }

    @Test
    fun `the record holds the states, the snapshot and every message`() = runTest {
        every { buildSnapshotUseCase.build(observedEntities, snapshotConfiguration) } returns
                cleanSnapshotResult.copy(warnings = listOf(secondWarning, firstWarning), errors = listOf(firstError))

        generate()

        val record = slot<RunRecord>()
        verify { runRecordRepository.save(runRecordDirectory, capture(record)) }
        assertEquals(
            RunRecord(
                startedAt = startedAt,
                coreConfiguration = running,
                states = states,
                snapshot = snapshot,
                warnings = listOf(firstWarning, secondWarning),
                errors = listOf(firstError),
            ),
            record.captured
        )
    }

    @Test
    fun `a record that can't be written adds a warning and the run still succeeds`() = runTest {
        every { runRecordRepository.save(runRecordDirectory, any()) } throws IOException()

        val parsed = assertIs<GenerationResult.Parsed>(generate())

        assertEquals(1, parsed.warnings.size)
        assertNull(parsed.runRecord)
    }

    private suspend fun generate(): GenerationResult {
        return useCase.generate(
            homeAssistantConfiguration = configuration,
            entitiesConfiguration = EntitiesConfiguration(snapshotConfiguration),
            runRecordDirectory = runRecordDirectory,
        )
    }

    private companion object {
        private const val ACCESS_TOKEN = "token"
        private const val RUNNING = "RUNNING"
        private const val STARTING = "STARTING"
        private const val VERSION = "2026.11.3"

        private const val DOMAIN_ID = "light"
        private const val DOMAIN_PROPERTY_NAME = "light"
        private const val DOMAIN_CLASS_PREFIX = "Light"
        private const val OBJECT_ID = "desk_zone"
        private const val ENTITY_ID = "light.desk_zone"
        private const val PROPERTY_NAME = "deskZone"
        private const val CLASS_NAME = "DeskZone"
        private const val STATE_ON = "on"

        private const val FIRST_SUBJECT = "light.a"
        private const val SECOND_SUBJECT = "light.b"
        private const val MESSAGE_TEXT = "message"

        private const val STARTED_AT = "2026-11-29T21:04:12.345Z"
        private const val RUN_RECORD_PATH = "runs"
        private const val RECORD_FOLDER_NAME = "2026-11-29T21-04-12Z"

        private val configuration = HomeAssistantConfiguration(accessToken = ACCESS_TOKEN)
        private val running = CoreConfigurationData(state = RUNNING, version = VERSION)
        private val starting = CoreConfigurationData(state = STARTING, version = VERSION)

        private val startedAt = Instant.parse(STARTED_AT)
        private val states = listOf(
            StateData(
                entityId = ENTITY_ID,
                state = STATE_ON,
                attributes = JsonObject(emptyMap()),
                lastChanged = startedAt,
                lastUpdated = startedAt
            )
        )
        private val observedEntities = listOf(ObservedEntity(ENTITY_ID))

        private val snapshotConfiguration = SnapshotConfiguration(
            excludedDomains = emptySet(),
            excludedEntityPatterns = emptyList(),
            propertyNameOverrides = emptyMap(),
        )
        private val snapshot = Snapshot(
            listOf(
                DomainSummary(
                    domainId = DOMAIN_ID,
                    propertyName = DOMAIN_PROPERTY_NAME,
                    classPrefix = DOMAIN_CLASS_PREFIX,
                    entities = listOf(HaEntity(ENTITY_ID, OBJECT_ID, PROPERTY_NAME, CLASS_NAME))
                )
            )
        )
        private val cleanSnapshotResult = SnapshotResult(snapshot, warnings = emptyList(), errors = emptyList())

        private val firstWarning = GenerationMessage(FIRST_SUBJECT, MESSAGE_TEXT)
        private val secondWarning = GenerationMessage(SECOND_SUBJECT, MESSAGE_TEXT)
        private val firstError = GenerationMessage(FIRST_SUBJECT, MESSAGE_TEXT)
        private val secondError = GenerationMessage(SECOND_SUBJECT, MESSAGE_TEXT)

        private val runRecordDirectory = File(RUN_RECORD_PATH)
        private val recordFolder = File(runRecordDirectory, RECORD_FOLDER_NAME)
    }
}
