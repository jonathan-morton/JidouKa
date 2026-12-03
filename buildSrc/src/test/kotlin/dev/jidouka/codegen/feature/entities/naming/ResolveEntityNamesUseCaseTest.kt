package dev.jidouka.codegen.feature.entities.naming

import dev.jidouka.codegen.BaseUnitTest
import dev.jidouka.codegen.core.naming.ConvertToValidKotlinNameUseCase
import dev.jidouka.codegen.core.naming.KotlinName
import dev.jidouka.codegen.feature.entities.naming.ResolveEntityNamesUseCaseTest.Companion.DESK_ZONE_NAME
import dev.jidouka.codegen.feature.entities.naming.models.EntityName
import dev.jidouka.common.network.utils.EntityIdParts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ResolveEntityNamesUseCaseTest : BaseUnitTest() {
    private lateinit var useCase: ResolveEntityNamesUseCase

    override fun setUp() {
        super.setUp()
        useCase = ResolveEntityNamesUseCase(ConvertToValidKotlinNameUseCase())
    }

    @Test
    fun `names each entity from its object ID`() {
        val result = useCase.resolve(listOf(deskZone, switchDesk), emptyMap())

        assertEquals(
            mapOf(
                deskZone.entityId to EntityName(KotlinName(DESK_ZONE_NAME), KotlinName(DESK_ZONE_CLASS_NAME)),
                switchDesk.entityId to EntityName(KotlinName(DESK_NAME), KotlinName(DESK_CLASS_NAME)),
            ),
            result.entityNames
        )
        assertTrue(result.warnings.isEmpty())
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun `an override is used as written, with no digit warning`() {
        val result = useCase.resolve(listOf(printer), mapOf(printer.entityId to PRINTER_OVERRIDE))

        assertEquals(
            mapOf(
                printer.entityId to EntityName(
                    KotlinName(PRINTER_OVERRIDE),
                    KotlinName(PRINTER_OVERRIDE_CLASS_NAME)
                )
            ),
            result.entityNames
        )
        assertTrue(result.warnings.isEmpty())
    }

    @Test
    fun `an entity's class is named from its property name, an override's included`() {
        val result = useCase.resolve(
            listOf(deskZone, tvSurroundings),
            mapOf(tvSurroundings.entityId to TV_SURROUNDINGS_OVERRIDE)
        )

        assertEquals(
            mapOf(
                deskZone.entityId to EntityName(KotlinName(DESK_ZONE_NAME), KotlinName(DESK_ZONE_CLASS_NAME)),
                tvSurroundings.entityId to EntityName(
                    KotlinName(TV_SURROUNDINGS_OVERRIDE),
                    KotlinName(TV_SURROUNDINGS_OVERRIDE_CLASS_NAME)
                ),
            ),
            result.entityNames
        )
    }

    @Test
    fun `a digit-leading object ID gets the prefix and a warning naming the entity`() {
        val result = useCase.resolve(listOf(printer), emptyMap())

        assertEquals(
            mapOf(printer.entityId to EntityName(KotlinName(PRINTER_NAME), KotlinName(PRINTER_NAME))),
            result.entityNames
        )
        assertEquals(listOf(printer.entityId), result.warnings.map { it.subject })
    }

    @Test
    fun `two entities that produce one name are one error naming both`() {
        val result = useCase.resolve(listOf(deskZone, deskZoneDoubleUnderscore), emptyMap())

        val error = result.errors.single()
        assertEquals(deskZoneDoubleUnderscore.entityId, error.subject)
        assertTrue(error.text.contains(deskZone.entityId))
        assertTrue(error.text.contains(deskZoneDoubleUnderscore.entityId))
    }

    @Test
    fun `three entities that produce one name are one error naming all three`() {
        val result = useCase.resolve(listOf(deskZone, deskZoneDoubleUnderscore, deskZoneLeadingUnderscore), emptyMap())

        val error = result.errors.single()
        assertEquals(deskZoneLeadingUnderscore.entityId, error.subject)
        listOf(deskZone, deskZoneDoubleUnderscore, deskZoneLeadingUnderscore).forEach { parts ->
            assertTrue(error.text.contains(parts.entityId), parts.entityId)
        }
    }

    @Test
    fun `names in different domains don't collide`() {
        val result = useCase.resolve(listOf(lightDesk, switchDesk), emptyMap())

        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun `all is reserved, including through an override`() {
        val result = useCase.resolve(listOf(lightAll, deskZone), mapOf(deskZone.entityId to ALL_OVERRIDE))

        assertEquals(setOf(lightAll.entityId, deskZone.entityId), result.errors.map { it.subject }.toSet())
    }

    @Test
    fun `an entity whose class would be Companion is an error`() {
        val result = useCase.resolve(listOf(lightCompanion), emptyMap())

        assertEquals(listOf(lightCompanion.entityId), result.errors.map { it.subject })
    }

    @Test
    fun `names that differ only in their first letter's case share a class and are an error`() {
        val result = useCase.resolve(
            listOf(deskZone, deskZoneMain),
            mapOf(deskZoneMain.entityId to CAPITALIZED_OVERRIDE)
        )

        val error = result.errors.single()
        assertTrue(error.text.contains(deskZone.entityId))
        assertTrue(error.text.contains(deskZoneMain.entityId))
    }

    @Test
    fun `an invalid override is an error and the entity is left out`() {
        val result = useCase.resolve(listOf(deskZone, lightDesk), mapOf(deskZone.entityId to INVALID_OVERRIDE))

        assertEquals(listOf(deskZone.entityId), result.errors.map { it.subject })
        assertEquals(
            mapOf(lightDesk.entityId to EntityName(KotlinName(DESK_NAME), KotlinName(DESK_CLASS_NAME))),
            result.entityNames
        )
    }

    @Test
    fun `an object ID with no letter or digit is an error`() {
        val result = useCase.resolve(listOf(noLetters), emptyMap())

        assertEquals(listOf(noLetters.entityId), result.errors.map { it.subject })
        assertTrue(result.entityNames.isEmpty())
    }

    @Test
    fun `an override for an entity that isn't present is a warning`() {
        val result = useCase.resolve(listOf(deskZone), mapOf(MISSING_ENTITY_ID to DESK_NAME))

        assertEquals(listOf(MISSING_ENTITY_ID), result.warnings.map { it.subject })
        assertTrue(result.errors.isEmpty())
    }

    private companion object {
        private const val LIGHT_DOMAIN = "light"
        private const val SWITCH_DOMAIN = "switch"

        private const val DESK_ZONE_OBJECT_ID = "desk_zone"
        private const val DESK_ZONE_NAME = "deskZone"
        private const val DESK_ZONE_CLASS_NAME = "DeskZone"
        private const val DESK_OBJECT_ID = "desk"
        private const val DESK_NAME = "desk"
        private const val DESK_CLASS_NAME = "Desk"

        /** Both convert to [DESK_ZONE_NAME]. */
        private const val DOUBLE_UNDERSCORE_OBJECT_ID = "desk__zone"
        private const val LEADING_UNDERSCORE_OBJECT_ID = "_desk_zone"
        private const val DESK_ZONE_MAIN_OBJECT_ID = "desk_zone_main"

        private const val PRINTER_OBJECT_ID = "3d_printer"
        private const val PRINTER_NAME = "_3dPrinter"
        private const val PRINTER_OVERRIDE = "printer"
        private const val PRINTER_OVERRIDE_CLASS_NAME = "Printer"

        private const val TV_SURROUNDINGS_OBJECT_ID = "tv_surroundings"
        private const val TV_SURROUNDINGS_OVERRIDE = "tvSurroundingsMain"
        private const val TV_SURROUNDINGS_OVERRIDE_CLASS_NAME = "TvSurroundingsMain"

        private const val ALL_OBJECT_ID = "all"
        private const val ALL_OVERRIDE = "all"
        private const val COMPANION_OBJECT_ID = "companion"
        private const val CAPITALIZED_OVERRIDE = "DeskZone"
        private const val INVALID_OVERRIDE = "desk zone"
        private const val NO_LETTERS_OBJECT_ID = "__"
        private const val MISSING_ENTITY_ID = "light.missing"

        private val deskZone = EntityIdParts(LIGHT_DOMAIN, DESK_ZONE_OBJECT_ID)
        private val deskZoneDoubleUnderscore = EntityIdParts(LIGHT_DOMAIN, DOUBLE_UNDERSCORE_OBJECT_ID)
        private val deskZoneLeadingUnderscore = EntityIdParts(LIGHT_DOMAIN, LEADING_UNDERSCORE_OBJECT_ID)
        private val deskZoneMain = EntityIdParts(LIGHT_DOMAIN, DESK_ZONE_MAIN_OBJECT_ID)
        private val lightDesk = EntityIdParts(LIGHT_DOMAIN, DESK_OBJECT_ID)
        private val switchDesk = EntityIdParts(SWITCH_DOMAIN, DESK_OBJECT_ID)
        private val printer = EntityIdParts(LIGHT_DOMAIN, PRINTER_OBJECT_ID)
        private val tvSurroundings = EntityIdParts(LIGHT_DOMAIN, TV_SURROUNDINGS_OBJECT_ID)
        private val lightAll = EntityIdParts(LIGHT_DOMAIN, ALL_OBJECT_ID)
        private val lightCompanion = EntityIdParts(LIGHT_DOMAIN, COMPANION_OBJECT_ID)
        private val noLetters = EntityIdParts(LIGHT_DOMAIN, NO_LETTERS_OBJECT_ID)
    }
}
