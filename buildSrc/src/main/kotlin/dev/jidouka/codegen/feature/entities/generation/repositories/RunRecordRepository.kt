package dev.jidouka.codegen.feature.entities.generation.repositories

import dev.jidouka.codegen.core.aliases.EntityId
import dev.jidouka.codegen.feature.entities.generation.models.RunRecord
import dev.jidouka.codegen.feature.entities.snapshot.models.HaEntity
import dev.jidouka.common.network.JsonManager
import dev.jidouka.common.network.models.hass.PlaceholderState
import dev.jidouka.common.network.models.hass.websocket.StateData
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.time.Instant

@Deprecated("Temporary run record for tuning JDKA-52/JDKA-53")
internal interface RunRecordRepository {
    /**
     * Writes [record] to a new folder under [directory], named by when the run started.
     *
     * @param directory The folder that holds one folder per run
     * @param record What the run fetched, built and reported
     * @return The folder written
     */
    fun save(directory: File, record: RunRecord): File
}

@Deprecated("Temporary run record for tuning JDKA-52/JDKA-53")
internal class RunRecordRepositoryDefault(
    jsonManager: JsonManager,
) : RunRecordRepository {
    private val json = Json(from = jsonManager.json) { prettyPrint = true }

    override fun save(directory: File, record: RunRecord): File {
        val runDirectory = directory.resolve(folderName(record.startedAt))
        runDirectory.mkdirs()

        runDirectory.resolve(CONFIG_FILE).writeText(json.encodeToString(record.coreConfiguration))
        runDirectory.resolve(STATES_FILE).writeText(json.encodeToString(record.states))
        runDirectory.resolve(ENTITIES_FILE).writeLines(entityLines(record))
        runDirectory.resolve(SUMMARY_FILE).writeLines(summaryLines(record))

        return runDirectory
    }

    /** `2026-11-29T21:04:12.345Z` becomes `2026-11-29T21-04-12Z`. */
    private fun folderName(startedAt: Instant): String {
        return Instant.fromEpochSeconds(startedAt.epochSeconds).toString().replace(':', '-')
    }

    private fun entityLines(record: RunRecord): List<String> {
        val generated = generatedEntities(record)

        return listOf(ENTITIES_HEADER) + record.states.sortedBy { it.entityId }.map { state ->
            columns(
                state.entityId,
                escaped(state.state),
                generated[state.entityId]?.propertyName ?: NONE,
                generated[state.entityId]?.className ?: NONE,
                state.attributes.size,
            )
        }
    }

    /** Keeps a state on one row: a geocoded location's state is an address with line breaks. */
    private fun escaped(text: String): String {
        return text.replace(TAB, ESCAPED_TAB).replace(LINE_END, ESCAPED_LINE_END)
    }

    private fun summaryLines(record: RunRecord): List<String> = buildList {
        val domains = record.snapshot?.domains.orEmpty()
        val entities = domains.flatMap { it.entities }

        add("Home Assistant ${record.coreConfiguration.version}, ${record.coreConfiguration.state}")
        add("Started ${record.startedAt}")
        add("Entities: ${record.states.size} sent, ${entities.size} generated, across ${domains.size} domains")
        add("Unavailable or unknown: ${record.states.count { PlaceholderState.of(it.state) != null }}")
        add("Attribute keys: ${record.states.sumOf { it.attributes.size }} sent")

        add("Most keys sent:")
        record.states
            .sortedWith(compareByDescending<StateData> { it.attributes.size }.thenBy { it.entityId })
            .take(TOP_ENTITY_COUNT)
            .forEach { add("  ${columns(it.attributes.size, it.entityId)}") }

        add("Domains:")
        domains.forEach { domain ->
            add("  ${columns(domain.domainId, domain.propertyName, domain.classPrefix, domain.entities.size)}")
        }

        add("Errors: ${record.errors.size}")
        record.errors.forEach { add(it.text.prependIndent(INDENT)) }
        add("Warnings: ${record.warnings.size}")
        record.warnings.forEach { add(it.text.prependIndent(INDENT)) }
    }

    private fun generatedEntities(record: RunRecord): Map<EntityId, HaEntity> {
        return record.snapshot?.domains.orEmpty()
            .flatMap { it.entities }
            .associateBy { it.entityId }
    }

    private fun columns(vararg values: Any): String = values.joinToString(TAB)

    private fun File.writeLines(lines: List<String>) {
        writeText(lines.joinToString(LINE_END, postfix = LINE_END))
    }

    private companion object {
        private const val CONFIG_FILE = "get_config.json"
        private const val STATES_FILE = "get_states.json"
        private const val ENTITIES_FILE = "entities.txt"
        private const val SUMMARY_FILE = "summary.txt"

        private const val ENTITIES_HEADER = "# entity_id\tstate\tproperty\tclass\tkeys_sent"

        private const val TAB = "\t"
        private const val LINE_END = "\n"
        private const val ESCAPED_TAB = "\\t"
        private const val ESCAPED_LINE_END = "\\n"
        private const val INDENT = "  "
        private const val NONE = "-"

        private const val TOP_ENTITY_COUNT = 20
    }
}
