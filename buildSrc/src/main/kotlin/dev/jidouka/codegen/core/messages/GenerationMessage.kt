package dev.jidouka.codegen.core.messages

/**
 * One warning or error from a code generation run.
 *
 * @property subject What the message is about, usually an entity ID. Messages sort by it, then by [text]
 * @property text The message as it's logged, which may run over several indented lines
 */
internal data class GenerationMessage(
    val subject: String,
    val text: String,
) : Comparable<GenerationMessage> {
    override fun compareTo(other: GenerationMessage): Int {
        return compareValuesBy(this, other, GenerationMessage::subject, GenerationMessage::text)
    }
}

/** Collects one use case's warnings and errors while it runs. */
internal class GenerationMessages {
    val warnings: List<GenerationMessage>
        field = mutableListOf()

    val errors: List<GenerationMessage>
        field = mutableListOf()

    fun warning(subject: String, text: String) {
        val message = GenerationMessage(subject, text)

        if (warnings.contains(message).not()) {
            warnings.add(message)
        }
    }

    fun error(subject: String, text: String) {
        val message = GenerationMessage(subject, text)

        if (errors.contains(message).not()) {
            errors.add(message)
        }
    }
}