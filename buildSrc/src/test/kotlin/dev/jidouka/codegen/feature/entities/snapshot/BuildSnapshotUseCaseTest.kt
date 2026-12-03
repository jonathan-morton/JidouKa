package dev.jidouka.codegen.feature.entities.snapshot

import dev.jidouka.codegen.BaseUnitTest
import dev.jidouka.codegen.core.naming.ConvertToValidKotlinNameUseCase
import dev.jidouka.codegen.core.patterns.WildcardPattern
import dev.jidouka.codegen.feature.entities.naming.ResolveEntityNamesUseCase
import dev.jidouka.codegen.feature.entities.snapshot.models.ObservedEntity
import dev.jidouka.codegen.feature.entities.snapshot.models.SnapshotConfiguration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BuildSnapshotUseCaseTest : BaseUnitTest() {
    private lateinit var useCase: BuildSnapshotUseCase

    override fun setUp() {
        super.setUp()
        val convertToValidKotlinNameUseCase = ConvertToValidKotlinNameUseCase()
        useCase = BuildSnapshotUseCase(
            ResolveEntityNamesUseCase(convertToValidKotlinNameUseCase),
            convertToValidKotlinNameUseCase
        )
    }

    @Test
    fun `groups entities by domain and sorts domains and entities`() {
        val result = useCase.build(observed(SWITCH_DESK, LIGHT_SHELF, MEDIA_PLAYER_TV, LIGHT_DESK), noConfiguration)

        val domains = result.snapshot.domains
        assertEquals(listOf(LIGHT_DOMAIN, MEDIA_PLAYER_DOMAIN, SWITCH_DOMAIN), domains.map { it.domainId })
        assertEquals(listOf(LIGHT_DESK, LIGHT_SHELF), domains.first().entities.map { it.entityId })
    }

    @Test
    fun `names domains`() {
        val domain = useCase.build(observed(MEDIA_PLAYER_TV), noConfiguration).snapshot.domains.single()

        assertEquals(MEDIA_PLAYER_PROPERTY_NAME, domain.propertyName)
        assertEquals(MEDIA_PLAYER_CLASS_PREFIX, domain.classPrefix)
    }

    @Test
    fun `names entities`() {
        val entity =
            useCase.build(observed(LIGHT_DESK_ZONE), noConfiguration).snapshot.domains.single().entities.single()

        assertEquals(DESK_ZONE_PROPERTY_NAME, entity.propertyName)
        assertEquals(DESK_ZONE_CLASS_NAME, entity.className)
    }

    @Test
    fun `drops excluded domains`() {
        val configuration = noConfiguration.copy(excludedDomains = setOf(SWITCH_DOMAIN))

        val result = useCase.build(observed(LIGHT_DESK, SWITCH_DESK), configuration)

        assertEquals(listOf(LIGHT_DOMAIN), result.snapshot.domains.map { it.domainId })
    }

    @Test
    fun `drops entities an exclude pattern matches, and warns for a pattern that matches nothing`() {
        val configuration = noConfiguration.copy(
            excludedEntityPatterns = listOf(WildcardPattern(PLEX_PATTERN), WildcardPattern(UNMATCHED_PATTERN))
        )

        val result = useCase.build(observed(SENSOR_PLEX, SENSOR_TEMPERATURE), configuration)

        assertEquals(listOf(SENSOR_TEMPERATURE), result.snapshot.domains.single().entities.map { it.entityId })
        assertEquals(listOf(UNMATCHED_PATTERN), result.warnings.map { it.subject })
    }

    @Test
    fun `an excluded domain's entities don't count as matching an exclude pattern`() {
        val configuration = noConfiguration.copy(
            excludedDomains = setOf(SWITCH_DOMAIN),
            excludedEntityPatterns = listOf(WildcardPattern(SWITCH_PATTERN)),
        )

        val result = useCase.build(observed(LIGHT_DESK, SWITCH_DESK), configuration)

        assertTrue(result.warnings.isEmpty())
    }

    @Test
    fun `skips an entity ID that isn't domain-dot-object with a warning`() {
        val result = useCase.build(observed(LIGHT_DESK, MALFORMED_ENTITY_ID), noConfiguration)

        assertEquals(listOf(LIGHT_DESK), result.snapshot.domains.single().entities.map { it.entityId })
        assertEquals(listOf(MALFORMED_ENTITY_ID), result.warnings.map { it.subject })
    }

    @Test
    fun `passes on naming warnings and errors`() {
        val result = useCase.build(observed(LIGHT_PRINTER, LIGHT_ALL), noConfiguration)

        assertEquals(listOf(LIGHT_PRINTER), result.warnings.map { it.subject })
        assertEquals(listOf(LIGHT_ALL), result.errors.map { it.subject })
    }

    @Test
    fun `keeps an entity that has a naming error out of the snapshot but keeps the rest of the domain`() {
        val result = useCase.build(observed(LIGHT_NO_LETTERS, LIGHT_DESK), noConfiguration)

        assertEquals(listOf(LIGHT_DESK), result.snapshot.domains.single().entities.map { it.entityId })
    }

    private fun observed(vararg entityIds: String): List<ObservedEntity> = entityIds.map { ObservedEntity(it) }

    private companion object {
        private const val LIGHT_DOMAIN = "light"
        private const val MEDIA_PLAYER_DOMAIN = "media_player"
        private const val SWITCH_DOMAIN = "switch"
        private const val MEDIA_PLAYER_PROPERTY_NAME = "mediaPlayer"
        private const val MEDIA_PLAYER_CLASS_PREFIX = "MediaPlayer"
        private const val DESK_ZONE_PROPERTY_NAME = "deskZone"
        private const val DESK_ZONE_CLASS_NAME = "DeskZone"

        private const val LIGHT_DESK = "light.desk"
        private const val LIGHT_DESK_ZONE = "light.desk_zone"
        private const val LIGHT_SHELF = "light.shelf"
        private const val MEDIA_PLAYER_TV = "media_player.tv"
        private const val SWITCH_DESK = "switch.desk"
        private const val SENSOR_PLEX = "sensor.plex_living_room"
        private const val SENSOR_TEMPERATURE = "sensor.temperature"
        private const val MALFORMED_ENTITY_ID = "not_an_entity_id"

        /** Starts with a digit, so it's named with a warning. */
        private const val LIGHT_PRINTER = "light.3d_printer"

        /** Converts to the reserved name `all`, an error. */
        private const val LIGHT_ALL = "light.all"

        /** Has no letter or digit, so it can't be named. */
        private const val LIGHT_NO_LETTERS = "light.__"

        private const val PLEX_PATTERN = "sensor.plex_*"
        private const val UNMATCHED_PATTERN = "sensor.nothing_*"
        private const val SWITCH_PATTERN = "switch.*"

        private val noConfiguration = SnapshotConfiguration(
            excludedDomains = emptySet(),
            excludedEntityPatterns = emptyList(),
            propertyNameOverrides = emptyMap(),
        )
    }
}
