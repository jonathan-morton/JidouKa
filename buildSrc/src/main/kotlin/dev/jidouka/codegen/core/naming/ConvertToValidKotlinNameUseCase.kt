package dev.jidouka.codegen.core.naming

import org.apache.commons.text.CaseUtils
import java.text.Normalizer

/** Turns Home Assistant object IDs, domain IDs and attribute keys into Kotlin names, the same way for all three. */
internal class ConvertToValidKotlinNameUseCase {

    /**
     * Converts [text] to a camelCase property name.
     *
     * Every character that isn't a letter or digit separates words. Case doesn't: the text is lowercased first, so
     * snake_case keys and labels with spaces convert word by word, and `BatteryHealth` becomes `batteryhealth`. The
     * first word stays lowercase and each later word is capitalized, acronyms included.
     *
     * Lookalike variants are made plain before that (Unicode NFKC): full-width `２` becomes `2`, half-width `ｶ` becomes
     * `カ`, `m²` becomes `m2`, and an accent stored as a separate mark joins its letter.
     *
     * Home Assistant limits object and domain IDs to lowercase ASCII letters, digits and `_`. Attribute keys can hold any
     * text: letters from any language are kept, and anything else, emoji included, separates words.
     *
     * @param text An object ID, domain ID or attribute key, for example `color_temp_kelvin` or `ISO Country Code`
     * @return The name, with a `_` prefix when it would start with a digit, or null when [text] has no letter or digit
     */
    fun propertyName(text: String): KotlinName? {
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFKC) ?: return null

        if (normalized.codePoints().noneMatch { codePoint: Int ->
                Character.isLetterOrDigit(codePoint)
            }) {
            return null
        }

        val separatedWords: String = normalized.lowercase().codePoints()
            .map { codePoint ->
                if (Character.isLetterOrDigit(codePoint)) {
                    codePoint
                } else {
                    WORD_SEPARATOR.code
                }
            }.toArray()
            .let { codePoints ->
                String(codePoints, 0, codePoints.size)
            }

        val capitalizeFirstLetter = false
        val camelCase = CaseUtils.toCamelCase(separatedWords, capitalizeFirstLetter, WORD_SEPARATOR)
            ?: return null

        val digitCheckedName = if (Character.isDigit(camelCase.codePointAt(0))) {
            "${KotlinName.DIGIT_PREFIX}$camelCase"
        } else {
            camelCase
        }

        return KotlinName(digitCheckedName)
    }

    /**
     * Turns a property name into the name of the class generated alongside it.
     *
     * An entity is generated as a property and a class: `light.desk_zone` becomes the property `deskZone` and the class
     * `LightState.DeskZone`. A domain's property name gives its class prefix the same way: `mediaPlayer` becomes
     * `MediaPlayer`, as in `MediaPlayerState`. This takes the property name rather than the Home Assistant ID, so a
     * `propertyNameOverrides` name carries over to the class.
     *
     * @param propertyName A generated or overridden property name, for example `deskZone`
     * @return [propertyName] with its first character uppercased, for example `DeskZone`. A name with the digit prefix,
     * or one starting with a letter that has no case, comes back unchanged, for example `_3dPrinter` or `リビング電気`
     */
    fun className(propertyName: KotlinName): KotlinName {
        return KotlinName(propertyName.value.replaceFirstChar { it.uppercaseChar() })
    }


    private companion object {
        /** Stands in for every character that isn't a letter or digit, so `CaseUtils` splits words at one delimiter. */
        private const val WORD_SEPARATOR = ' '
    }
}
