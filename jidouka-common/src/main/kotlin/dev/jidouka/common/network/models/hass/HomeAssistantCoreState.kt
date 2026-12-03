package dev.jidouka.common.network.models.hass

/**
 * The states Home Assistant's core moves through while it starts and stops: `CoreState` in `homeassistant/core.py`.
 * `get_config` reports the current one.
 */
public enum class HomeAssistantCoreState(public val haValue: String) {
    NotRunning("NOT_RUNNING"),
    Starting("STARTING"),
    Running("RUNNING"),
    Stopping("STOPPING"),
    FinalWrite("FINAL_WRITE"),
    Stopped("STOPPED");

    public companion object {
        /**
         * Finds the core state that [value] spells.
         *
         * @param value The `state` of a `get_config` result, for example `RUNNING`
         * @return The core state, or null for a state this version doesn't know
         */
        public fun of(value: String): HomeAssistantCoreState? {
            return entries.firstOrNull { state ->
                state.haValue.equals(value, ignoreCase = true)
            }
        }
    }
}