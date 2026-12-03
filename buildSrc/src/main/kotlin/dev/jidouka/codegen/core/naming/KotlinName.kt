package dev.jidouka.codegen.core.naming

import kotlin.streams.toList

/**
 * A generated Kotlin name, checked when it's made.
 *
 * Hard keywords are valid: KotlinPoet writes them in backticks (`object` to `` `object` ``).
 *
 * @property value The name, for example `deskZone` or `_0x00158d008b7cb6acVoltage`
 */
internal data class KotlinName(
    val value: String
) {
    init {
        require(isValid(value)) {
            "'$value' isn't a valid Kotlin name"
        }
    }

    /** Whether [value] is a digit behind [DIGIT_PREFIX], which a generated name has when its text started with a digit. */
    val startsWithDigit: Boolean
        get() = value.first() == DIGIT_PREFIX && Character.isDigit(value.codePointAt(1))

    companion object {
        private const val UNDERSCORE = '_'

        /** Put in front of a generated name whose text starts with a digit, since a Kotlin name can't begin with a digit. */
        const val DIGIT_PREFIX = UNDERSCORE

        /**
         * Checks whether [text] can be used as a Kotlin name as written.
         *
         * @param text The name, for example `hallwaySensorVoltage`
         * @return True when [text] starts with a letter or `_`, holds only letters, digits and `_`, and isn't only `_`
         */
        fun isValid(text: String): Boolean {
            val codePoints = text.codePoints().toList()
            val first = codePoints.firstOrNull() ?: return false
            return (Character.isLetter(first) || first == UNDERSCORE.code) &&
                    codePoints.all { codePoint -> Character.isLetterOrDigit(codePoint) || codePoint == UNDERSCORE.code } &&
                    codePoints.any { codePoint -> Character.isLetterOrDigit(codePoint) }
        }
    }
}
