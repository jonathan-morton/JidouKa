package dev.jidouka.common.network.models.hass

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HomeAssistantCoreStateTest {
    @Test
    fun `each entry spells the state Home Assistant sends`() {
        assertEquals(HOME_ASSISTANT_STATES, HomeAssistantCoreState.entries.associateWith { it.haValue })
    }

    @Test
    fun `of finds the state a value spells`() {
        assertEquals(HomeAssistantCoreState.Running, HomeAssistantCoreState.of(RUNNING))
    }

    @Test
    fun `of returns null for a state it doesn't know`() {
        assertNull(HomeAssistantCoreState.of(FUTURE_STATE))
    }

    private companion object {
        private const val RUNNING = "RUNNING"
        private const val FUTURE_STATE = "HIBERNATING"

        /** `CoreState` in Home Assistant's `homeassistant/core.py`. */
        private val HOME_ASSISTANT_STATES = mapOf(
            HomeAssistantCoreState.NotRunning to "NOT_RUNNING",
            HomeAssistantCoreState.Starting to "STARTING",
            HomeAssistantCoreState.Running to RUNNING,
            HomeAssistantCoreState.Stopping to "STOPPING",
            HomeAssistantCoreState.FinalWrite to "FINAL_WRITE",
            HomeAssistantCoreState.Stopped to "STOPPED",
        )
    }
}
