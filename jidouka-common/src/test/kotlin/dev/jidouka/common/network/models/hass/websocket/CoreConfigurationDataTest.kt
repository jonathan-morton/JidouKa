package dev.jidouka.common.network.models.hass.websocket

import dev.jidouka.common.network.JsonManager
import dev.jidouka.common.network.models.hass.HomeAssistantCoreState
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CoreConfigurationDataTest {
    private val json = JsonManager().json

    @Test
    fun `decodes state and version from a get_config result and ignores the rest`() {
        val payload = buildJsonObject {
            put("latitude", LATITUDE)
            put("location_name", LOCATION_NAME)
            put("state", RUNNING)
            put("time_zone", TIME_ZONE)
            put("version", VERSION)
        }

        val configuration = json.decodeFromJsonElement<CoreConfigurationData>(payload)

        assertEquals(CoreConfigurationData(state = RUNNING, version = VERSION), configuration)
        assertEquals(HomeAssistantCoreState.Running, configuration.coreState)
    }

    @Test
    fun `coreState is null for a state this version doesn't know`() {
        assertNull(CoreConfigurationData(state = FUTURE_STATE, version = VERSION).coreState)
    }

    private companion object {
        private const val RUNNING = "RUNNING"
        private const val FUTURE_STATE = "HIBERNATING"
        private const val VERSION = "2026.11.3"
        private const val LATITUDE = 0.0
        private const val LOCATION_NAME = "Home"
        private const val TIME_ZONE = "UTC"
    }
}
