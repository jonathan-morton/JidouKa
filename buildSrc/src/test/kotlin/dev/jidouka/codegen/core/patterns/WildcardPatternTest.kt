package dev.jidouka.codegen.core.patterns

import dev.jidouka.codegen.BaseUnitTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WildcardPatternTest : BaseUnitTest() {
    @Test
    fun `an exact pattern matches only itself`() {
        assertTrue(WildcardPattern(EXACT_ENTITY_ID).matches(EXACT_ENTITY_ID))
        assertFalse(WildcardPattern(EXACT_ENTITY_ID).matches(LONGER_ENTITY_ID))
    }

    @Test
    fun `star matches any run of characters, including none`() {
        assertTrue(WildcardPattern(PLEX_PATTERN).matches(PLEX_PREFIX_ONLY))
        assertTrue(WildcardPattern(PLEX_PATTERN).matches(PLEX_ENTITY_ID))
        assertFalse(WildcardPattern(PLEX_PATTERN).matches(OTHER_ENTITY_ID))
    }

    @Test
    fun `star matches dots`() {
        assertTrue(WildcardPattern(STAR).matches(DOTTED_KEY))
    }

    @Test
    fun `matching is case-sensitive`() {
        assertFalse(WildcardPattern(PLEX_PATTERN).matches(PLEX_ENTITY_ID_UPPERCASE))
    }

    @Test
    fun `other regex characters are literal`() {
        assertFalse(WildcardPattern(DOT_PATTERN).matches(DOT_AS_ANY_CHARACTER))
        assertTrue(WildcardPattern(PLUS_PATTERN).matches(PLUS_PATTERN))
        assertFalse(WildcardPattern(PLUS_PATTERN).matches(PLUS_AS_REPEAT))
    }

    @Test
    fun `containsWildcard is true only with a star`() {
        assertTrue(WildcardPattern.containsWildcard(PLEX_PATTERN))
        assertFalse(WildcardPattern.containsWildcard(EXACT_ENTITY_ID))
    }

    private companion object {
        private const val EXACT_ENTITY_ID = "light.desk"
        private const val LONGER_ENTITY_ID = "light.desk_zone"

        private const val PLEX_PATTERN = "sensor.plex_*"
        private const val PLEX_PREFIX_ONLY = "sensor.plex_"
        private const val PLEX_ENTITY_ID = "sensor.plex_living_room"
        private const val PLEX_ENTITY_ID_UPPERCASE = "SENSOR.PLEX_LIVING_ROOM"
        private const val OTHER_ENTITY_ID = "sensor.temperature"

        private const val STAR = "*"
        private const val DOTTED_KEY = "media_id_com.sonos.acr2"

        private const val DOT_PATTERN = "a.b"
        private const val DOT_AS_ANY_CHARACTER = "axb"
        private const val PLUS_PATTERN = "a+b"
        private const val PLUS_AS_REPEAT = "aab"
    }
}
