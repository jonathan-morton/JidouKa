package dev.jidouka.common.network.utils

import dev.jidouka.common.aliases.EntityId

public data class EntityIdParts(
    public val domainId: String,
    public val objectId: String
) {
    public val entityId: EntityId = buildString {
        append(domainId)
        append(SEPARATOR)
        append(objectId)
    }

    public companion object {
        private const val SEPARATOR = "."

        public fun parse(entityId: EntityId): EntityIdParts {
            val idParts = entityId.split(SEPARATOR)

            require(idParts.size == 2) {
                "Entity ID must be in format 'domain.object_id', got: '$entityId'"
            }

            return EntityIdParts(
                domainId = idParts.first(),
                objectId = idParts.last()
            )
        }
    }
}
