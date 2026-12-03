package dev.jidouka.codegen

import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class EntitiesHandlerTest {
    private lateinit var extension: JidoukaCodegenExtension

    @BeforeTest
    fun setUp() {
        val project: Project = ProjectBuilder.builder().build()
        project.pluginManager.apply(JidoukaCodegenPlugin::class.java)
        extension = project.extensions.getByType(JidoukaCodegenExtension::class.java)
    }

    @Test
    fun `exclude adds a pattern`() {
        extension.entities { exclude(ENTITY_PATTERN) }

        assertEquals(setOf(ENTITY_PATTERN), extension.entities.excludedEntities.get())
    }

    private companion object {
        private const val ENTITY_PATTERN = "sensor.plex_*"
    }
}
