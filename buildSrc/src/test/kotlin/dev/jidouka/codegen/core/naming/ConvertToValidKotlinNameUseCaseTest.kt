package dev.jidouka.codegen.core.naming

import dev.jidouka.codegen.BaseUnitTest
import java.util.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConvertToValidKotlinNameUseCaseTest : BaseUnitTest() {
    private lateinit var useCase: ConvertToValidKotlinNameUseCase

    override fun setUp() {
        super.setUp()
        useCase = ConvertToValidKotlinNameUseCase()
    }

    @Test
    fun `converts each key in the naming table`() {
        NAMING_TABLE.forEach { (key, expected) ->
            assertEquals(expected, useCase.propertyName(key)?.value, key)
        }
    }

    @Test
    fun `splits words only at characters that aren't letters or digits`() {
        WORD_BOUNDARIES.forEach { (key, expected) ->
            assertEquals(expected, useCase.propertyName(key)?.value, key)
        }
    }

    @Test
    fun `converts the same under a Turkish default locale`() {
        val default = Locale.getDefault()
        Locale.setDefault(TURKISH)
        try {
            assertEquals(CAPITAL_I_NAME, useCase.propertyName(CAPITAL_I_KEY)?.value)
        } finally {
            Locale.setDefault(default)
        }
    }

    @Test
    fun `prefixes a name that starts with a digit and says so`() {
        val name = useCase.propertyName(DIGIT_OBJECT_ID)!!
        assertEquals(DIGIT_NAME, name.value)
        assertTrue(name.startsWithDigit)
    }

    @Test
    fun `a name that starts with a letter has no prefix`() {
        assertFalse(useCase.propertyName(SNAKE_KEY)!!.startsWithDigit)
    }

    @Test
    fun `returns null for text with no letter or digit`() {
        assertNull(useCase.propertyName(NO_LETTERS))
        assertNull(useCase.propertyName(JAPANESE_PUNCTUATION))
    }

    @Test
    fun `keeps unicode letters`() {
        assertEquals(UNICODE_NAME, useCase.propertyName(UNICODE_KEY)?.value)
    }

    @Test
    fun `converts Japanese keys`() {
        JAPANESE_KEYS.forEach { (key, expected) ->
            assertEquals(expected, useCase.propertyName(key)?.value, key)
        }
    }

    @Test
    fun `makes lookalike variants plain before converting`() {
        LOOKALIKE_KEYS.forEach { (key, expected) ->
            assertEquals(expected, useCase.propertyName(key)?.value, key)
        }
    }

    @Test
    fun `treats emoji as a word break`() {
        assertEquals(EMOJI_NAME, useCase.propertyName(EMOJI_KEY)?.value)
        assertNull(useCase.propertyName(EMOJI_ONLY))
    }

    @Test
    fun `className capitalises the first letter`() {
        assertEquals(KotlinName(CLASS_NAME), useCase.className(KotlinName(PROPERTY_NAME)))
    }

    @Test
    fun `className leaves a name without case unchanged`() {
        assertEquals(KotlinName(JAPANESE_PROPERTY_NAME), useCase.className(KotlinName(JAPANESE_PROPERTY_NAME)))
    }

    private companion object {
        /** Attribute keys seen in real Home Assistant installs, and the names they convert to. */
        private val NAMING_TABLE = mapOf(
            "color_temp_kelvin" to "colorTempKelvin",
            "pm2_5" to "pm25",
            "Is Charging" to "isCharging",
            "carrier name" to "carrierName",
            "BatteryHealth" to "batteryhealth",
            "ISO Country Code" to "isoCountryCode",
            "Power Source ID" to "powerSourceId",
            "Display IDs" to "displayIds",
            "Available (Important)" to "availableImportant",
            "android.title_com.google.android.gm_-1180263229" to "androidTitleComGoogleAndroidGm1180263229",
        )

        /** Case isn't a word boundary: the key is lowercased before it's split. */
        private val WORD_BOUNDARIES = mapOf(
            "ISOCode" to "isocode",
            "DisplayIDs" to "displayids",
            "userInfo" to "userinfo",
            "foo2Bar" to "foo2bar",
            "a__b" to "aB",
            "_leading" to "leading",
            "3d_printer" to "_3dPrinter",
        )

        /** Lowercases to a dotless `ı` under the Turkish locale. */
        private const val CAPITAL_I_KEY = "Is Charging"
        private const val CAPITAL_I_NAME = "isCharging"
        private val TURKISH = Locale.forLanguageTag("tr")

        private const val SNAKE_KEY = "color_temp_kelvin"
        private const val DIGIT_OBJECT_ID = "0x00158d008b7cb6ac_voltage"
        private const val DIGIT_NAME = "_0x00158d008b7cb6acVoltage"
        private const val NO_LETTERS = "-- --"
        private const val UNICODE_KEY = "température_extérieure"
        private const val UNICODE_NAME = "températureExtérieure"
        private const val PROPERTY_NAME = "deskZone"
        private const val CLASS_NAME = "DeskZone"

        /** Japanese has no case, so the words of a key join with nothing to capitalise. */
        private val JAPANESE_KEYS = mapOf(
            "部屋_温度" to "部屋温度",
            "リビング・電気" to "リビング電気", // the katakana middle dot separates words
            "部屋　温度" to "部屋温度", // the ideographic space separates words
            "バッテリー" to "バッテリー", // the long vowel mark ー is a letter
            "温度_sensor" to "温度Sensor",
            "２階_電気" to "_2階電気", // a full-width digit becomes a plain digit, which gets the prefix
            "ｶﾞｽ_料金" to "ガス料金", // half-width katakana becomes full-width
            "𠮷野家_電気" to "𠮷野家電気", // 𠮷 is outside the Basic Multilingual Plane: two Chars, one letter
        )
        private const val JAPANESE_PUNCTUATION = "「・」"
        private const val JAPANESE_PROPERTY_NAME = "リビング電気"

        private val LOOKALIKE_KEYS = mapOf(
            "température_extérieure" to UNICODE_NAME, // each accent stored as a separate mark
            "area_m²" to "areaM2",
            "ﬁlter_life" to "filterLife", // the ﬁ ligature
        )

        /** The emoji sits between two words, so the test shows it splitting them rather than just disappearing. */
        private const val EMOJI_KEY = "battery🔋level"
        private const val EMOJI_NAME = "batteryLevel"
        private const val EMOJI_ONLY = "🏠🔋"
    }
}
