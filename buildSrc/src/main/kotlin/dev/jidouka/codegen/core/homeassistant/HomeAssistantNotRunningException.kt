package dev.jidouka.codegen.core.homeassistant

import dev.jidouka.common.network.models.hass.HomeAssistantCoreState
import dev.jidouka.common.network.models.hass.websocket.CoreConfigurationData

internal class HomeAssistantNotRunningException(
    val configuration: CoreConfigurationData
) : IllegalStateException() {
    override val message: String
        get() = """
            Home Assistant is ${configuration.state}, not ${HomeAssistantCoreState.Running.haValue}.
            Until Home Assistant has started, its state list is missing entities. Wait for it to start, then rerun.
        """.trimIndent()
}