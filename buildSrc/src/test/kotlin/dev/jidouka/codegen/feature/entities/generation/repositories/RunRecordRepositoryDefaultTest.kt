package dev.jidouka.codegen.feature.entities.generation.repositories

import dev.jidouka.codegen.BaseUnitTest
import dev.jidouka.codegen.core.messages.GenerationMessage
import dev.jidouka.codegen.feature.entities.generation.models.RunRecord
import dev.jidouka.codegen.feature.entities.snapshot.models.DomainSummary
import dev.jidouka.codegen.feature.entities.snapshot.models.HaEntity
import dev.jidouka.codegen.feature.entities.snapshot.models.Snapshot
import dev.jidouka.common.network.JsonManager
import dev.jidouka.common.network.models.hass.websocket.CoreConfigurationData
import dev.jidouka.common.network.models.hass.websocket.StateData
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

@Deprecated("Temporary run record for tuning JDKA-52/JDKA-53. Deleted when memory lands.")
class RunRecordRepositoryDefaultTest : BaseUnitTest() {
    private lateinit var directory: File
    private lateinit var jsonManager: JsonManager
    private lateinit var repository: RunRecordRepositoryDefault

    override fun setUp() {
        super.setUp()
        directory = createTempDirectory().toFile()
        jsonManager = JsonManager()
        repository = RunRecordRepositoryDefault(jsonManager)
    }

    override fun tearDown() {
        directory.deleteRecursively()
        super.tearDown()
    }

    @Test
    fun `names the folder after the start time to the second`() {
        assertEquals(FOLDER_NAME, repository.save(directory, record).name)
    }

    @Test
    fun `writes all four files`() {
        val folder = repository.save(directory, record)

        assertEquals(RECORD_FILES, folder.list()?.toSet())
    }

    @Test
    fun `get_states round-trips through StateData`() {
        val folder = repository.save(directory, record)

        val decoded = jsonManager.json.decodeFromString<List<StateData>>(folder.resolve(STATES_FILE).readText())

        assertEquals(states, decoded)
    }

    @Test
    fun `entities lists every state, with - for an entity that wasn't generated`() {
        val folder = repository.save(directory, record)

        assertEquals(ENTITY_LINES, folder.resolve(ENTITIES_FILE).readLines())
    }

    @Test
    fun `entities keeps a state with tabs or line breaks on one row`() {
        val folder = repository.save(directory, locationRecord)

        assertEquals(LOCATION_ENTITY_LINES, folder.resolve(ENTITIES_FILE).readLines())
    }

    @Test
    fun `summary counts entities and placeholders, names each domain, and lists the errors and warnings`() {
        val summary = repository.save(directory, record).resolve(SUMMARY_FILE).readLines()

        SUMMARY_LINES.forEach { line ->
            assertTrue(summary.contains(line), line)
        }
    }

    @Test
    fun `a guard-stopped record writes the config and an empty state list`() {
        val folder = repository.save(directory, guardStoppedRecord)

        val json = jsonManager.json
        assertEquals(starting, json.decodeFromString<CoreConfigurationData>(folder.resolve(CONFIG_FILE).readText()))
        assertEquals(emptyList(), json.decodeFromString<List<StateData>>(folder.resolve(STATES_FILE).readText()))
    }

    private companion object {
        private const val RUNNING = "RUNNING"
        private const val STARTING = "STARTING"
        private const val VERSION = "2026.11.3"

        private const val STARTED_AT = "2026-11-29T21:04:12.345Z"
        private const val FOLDER_NAME = "2026-11-29T21-04-12Z"

        private const val CONFIG_FILE = "get_config.json"
        private const val STATES_FILE = "get_states.json"
        private const val ENTITIES_FILE = "entities.txt"
        private const val SUMMARY_FILE = "summary.txt"
        private val RECORD_FILES = setOf(CONFIG_FILE, STATES_FILE, ENTITIES_FILE, SUMMARY_FILE)

        private const val DOMAIN_ID = "light"
        private const val DOMAIN_PROPERTY_NAME = "light"
        private const val DOMAIN_CLASS_PREFIX = "Light"
        private const val GENERATED_ENTITY_ID = "light.desk_zone"
        private const val GENERATED_OBJECT_ID = "desk_zone"
        private const val GENERATED_PROPERTY_NAME = "deskZone"
        private const val GENERATED_CLASS_NAME = "DeskZone"
        private const val SKIPPED_ENTITY_ID = "light.hidden"
        private const val STATE_ON = "on"
        private const val UNAVAILABLE = "unavailable"
        private const val BRIGHTNESS_KEY = "brightness"
        private const val BRIGHTNESS = 255

        /** A geocoded location's state is an address, which can hold line breaks and tabs. */
        private const val LOCATION_ENTITY_ID = "sensor.phone_geocoded_location"
        private const val LOCATION_STATE = "1 Example Street\nSpringfield\tUSA"
        private const val ESCAPED_LOCATION_STATE = "1 Example Street\\nSpringfield\\tUSA"

        private const val ERROR_TEXT = "an error"
        private const val WARNING_TEXT = "a warning"

        private const val ENTITIES_HEADER = "# entity_id\tstate\tproperty\tclass\tkeys_sent"

        private val ENTITY_LINES = listOf(
            ENTITIES_HEADER,
            "$GENERATED_ENTITY_ID\t$STATE_ON\t$GENERATED_PROPERTY_NAME\t$GENERATED_CLASS_NAME\t1",
            "$SKIPPED_ENTITY_ID\t$UNAVAILABLE\t-\t-\t0",
        )

        private val LOCATION_ENTITY_LINES = listOf(
            ENTITIES_HEADER,
            "$LOCATION_ENTITY_ID\t$ESCAPED_LOCATION_STATE\t-\t-\t0",
        )

        private val SUMMARY_LINES = listOf(
            "Entities: 2 sent, 1 generated, across 1 domains",
            "Unavailable or unknown: 1",
            "  $DOMAIN_ID\t$DOMAIN_PROPERTY_NAME\t$DOMAIN_CLASS_PREFIX\t1",
            "Errors: 1",
            "  $ERROR_TEXT",
            "Warnings: 1",
            "  $WARNING_TEXT",
        )

        private val startedAt = Instant.parse(STARTED_AT)
        private val running = CoreConfigurationData(state = RUNNING, version = VERSION)
        private val starting = CoreConfigurationData(state = STARTING, version = VERSION)

        private val states = listOf(
            StateData(
                entityId = GENERATED_ENTITY_ID,
                state = STATE_ON,
                attributes = JsonObject(mapOf(BRIGHTNESS_KEY to JsonPrimitive(BRIGHTNESS))),
                lastChanged = startedAt,
                lastUpdated = startedAt
            ),
            StateData(
                entityId = SKIPPED_ENTITY_ID,
                state = UNAVAILABLE,
                attributes = JsonObject(emptyMap()),
                lastChanged = startedAt,
                lastUpdated = startedAt
            ),
        )

        private val snapshot = Snapshot(
            listOf(
                DomainSummary(
                    domainId = DOMAIN_ID,
                    propertyName = DOMAIN_PROPERTY_NAME,
                    classPrefix = DOMAIN_CLASS_PREFIX,
                    entities = listOf(
                        HaEntity(
                            GENERATED_ENTITY_ID,
                            GENERATED_OBJECT_ID,
                            GENERATED_PROPERTY_NAME,
                            GENERATED_CLASS_NAME
                        )
                    )
                )
            )
        )

        private val record = RunRecord(
            startedAt = startedAt,
            coreConfiguration = running,
            states = states,
            snapshot = snapshot,
            warnings = listOf(GenerationMessage(GENERATED_ENTITY_ID, WARNING_TEXT)),
            errors = listOf(GenerationMessage(SKIPPED_ENTITY_ID, ERROR_TEXT)),
        )

        private val locationRecord = RunRecord(
            startedAt = startedAt,
            coreConfiguration = running,
            states = listOf(
                StateData(
                    entityId = LOCATION_ENTITY_ID,
                    state = LOCATION_STATE,
                    attributes = JsonObject(emptyMap()),
                    lastChanged = startedAt,
                    lastUpdated = startedAt
                )
            ),
            snapshot = null,
            warnings = emptyList(),
            errors = emptyList(),
        )

        private val guardStoppedRecord = RunRecord(
            startedAt = startedAt,
            coreConfiguration = starting,
            states = emptyList(),
            snapshot = null,
            warnings = emptyList(),
            errors = emptyList(),
        )
    }
}
