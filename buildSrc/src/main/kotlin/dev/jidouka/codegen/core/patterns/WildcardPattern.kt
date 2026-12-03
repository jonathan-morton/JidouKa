package dev.jidouka.codegen.core.patterns

/**
 * A pattern for entity IDs and attribute keys. `*` matches any run of characters, including none and including `.`.
 * It's the only wildcard, and matching is case-sensitive.
 *
 * @property text The pattern as written, for example `sensor.plex_*`
 */
internal data class WildcardPattern(
    val text: String
) {
    private val regex = Regex(
        text
            .split(WILDCARD)
            .joinToString(ANY_RUN) {
                Regex.escape(it)
            }
    )

    /**
     * Checks [value] against the pattern.
     *
     * @param value An entity ID or attribute key
     * @return True when the whole of [value] matches
     */
    fun matches(value: String): Boolean = regex.matches(value)

    override fun toString(): String = text

    companion object {
        private const val WILDCARD = "*"
        private const val ANY_RUN = ".*"

        /**
         * Checks whether [text] has a wildcard, which makes a rule less specific.
         *
         * @param text An entity pattern or attribute key as written
         * @return True when [text] contains `*`
         */
        fun containsWildcard(text: String): Boolean = WILDCARD in text
    }
}
