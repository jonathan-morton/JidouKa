package dev.jidouka.common.network.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class EntityIdPartsTest {
    @Test
    fun `parses a valid entity id`() {
        val parts = EntityIdParts.parse(ENTITY_ID)

        assertEquals(DOMAIN_ID, parts.domainId)
        assertEquals(OBJECT_ID, parts.objectId)
    }

    @Test
    fun `throws on malformed entity id`() {
        assertFailsWith<IllegalArgumentException> {
            EntityIdParts.parse(MALFORMED_ENTITY_ID)
        }
    }

    @Test
    fun `entityId joins the domain and object IDs`() {
        assertEquals(ENTITY_ID, EntityIdParts(DOMAIN_ID, OBJECT_ID).entityId)
    }

    private companion object {
        private const val DOMAIN_ID = "light"
        private const val OBJECT_ID = "kitchen"
        private const val ENTITY_ID = "light.kitchen"
        private const val MALFORMED_ENTITY_ID = "not-a-valid-entity-id"
    }
}
