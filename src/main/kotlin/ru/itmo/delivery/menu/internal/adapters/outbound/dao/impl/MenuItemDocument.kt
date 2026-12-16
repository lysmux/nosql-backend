package ru.itmo.delivery.menu.internal.adapters.outbound.dao.impl

import org.springframework.data.mongodb.core.mapping.Document
import ru.itmo.delivery.shared.mongo.BaseDocument
import java.math.BigDecimal
import java.util.UUID

@Document(collection = MenuItemDocument.COLLECTION)
class MenuItemDocument(
    val restaurantId: UUID,
    val name: String,
    val description: String?,
    val price: BigDecimal,
    val available: Boolean,
    val archived: Boolean,
) : BaseDocument() {
    companion object {
        const val COLLECTION = "menu_items"
    }
}
