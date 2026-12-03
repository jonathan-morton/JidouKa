package dev.jidouka.codegen.core.naming

import dev.jidouka.codegen.BaseUnitTest
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KotlinNameTest : BaseUnitTest() {
    @Test
    fun `isValid accepts letters, digits, underscores and unicode letters`() {
        assertTrue(KotlinName.isValid(PROPERTY_NAME))
        assertTrue(KotlinName.isValid(DIGIT_NAME))
        assertTrue(KotlinName.isValid(UNICODE_NAME))
        assertTrue(KotlinName.isValid(JAPANESE_NAME))
        assertTrue(KotlinName.isValid(SUPPLEMENTARY_NAME))
        assertTrue(KotlinName.isValid(FULL_WIDTH_DIGIT_NAME))
    }

    @Test
    fun `isValid accepts a hard keyword, which KotlinPoet writes in backticks`() {
        assertTrue(KotlinName.isValid(HARD_KEYWORD))
    }

    @Test
    fun `isValid rejects a leading digit, a space, only underscores and an empty name`() {
        assertFalse(KotlinName.isValid(LEADING_DIGIT))
        assertFalse(KotlinName.isValid(LEADING_FULL_WIDTH_DIGIT))
        assertFalse(KotlinName.isValid(WITH_SPACE))
        assertFalse(KotlinName.isValid(WITH_IDEOGRAPHIC_SPACE))
        assertFalse(KotlinName.isValid(WITH_EMOJI))
        assertFalse(KotlinName.isValid(UNDERSCORES_ONLY))
        assertFalse(KotlinName.isValid(""))
    }

    @Test
    fun `an invalid name can't be made`() {
        assertFailsWith<IllegalArgumentException> { KotlinName(WITH_SPACE) }
    }

    @Test
    fun `startsWithDigit is true only for a digit behind the prefix`() {
        assertTrue(KotlinName(DIGIT_NAME).startsWithDigit)
        assertTrue(KotlinName(FULL_WIDTH_DIGIT_NAME).startsWithDigit)
        assertFalse(KotlinName(PROPERTY_NAME).startsWithDigit)
        assertFalse(KotlinName(UNDERSCORE_NAME).startsWithDigit)
    }

    private companion object {
        private const val PROPERTY_NAME = "deskZone"
        private const val DIGIT_NAME = "_0x00158d008b7cb6acVoltage"
        private const val UNDERSCORE_NAME = "_deskZone"
        private const val UNDERSCORES_ONLY = "__"
        private const val UNICODE_NAME = "températureExtérieure"
        private const val JAPANESE_NAME = "リビング電気"
        private const val SUPPLEMENTARY_NAME = "𠮷野家電気"
        private const val FULL_WIDTH_DIGIT_NAME = "_２階電気"
        private const val HARD_KEYWORD = "object"
        private const val LEADING_DIGIT = "2ndLamp"
        private const val LEADING_FULL_WIDTH_DIGIT = "２階電気"
        private const val WITH_SPACE = "desk zone"
        private const val WITH_IDEOGRAPHIC_SPACE = "リビング　電気"
        private const val WITH_EMOJI = "家🏠"
    }
}
