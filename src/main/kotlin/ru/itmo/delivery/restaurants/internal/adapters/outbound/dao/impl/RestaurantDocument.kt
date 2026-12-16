package ru.itmo.delivery.restaurants.internal.adapters.outbound.dao.impl

import org.springframework.data.mongodb.core.mapping.Document
import ru.itmo.delivery.shared.mongo.BaseDocument
import java.util.UUID

@Document(collection = RestaurantDocument.COLLECTION)
class RestaurantDocument(
    val ownerId: UUID,
    val name: String,
) : BaseDocument() {
    companion object {
        const val COLLECTION = "restaurants"
    }
}
