package dev.jidouka.common.network.models.hass.websocket

import dev.jidouka.common.network.models.hass.HomeAssistantCoreState
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Parts of `get_config` result that are read. From (`homeassistant/core_config.py`).
 *
 * @property state The core state as Home Assistant spells it, for example `RUNNING`
 * @property version The Home Assistant version, for example `2026.11.3`
 */

@Serializable
public data class CoreConfigurationData(
    @SerialName("state")
    val state: String,
    @SerialName("version")
    val version: String,
) {
    /** The core state, or null for an unknown state. */
    public val coreState: HomeAssistantCoreState?
        get() = HomeAssistantCoreState.of(state)
}
