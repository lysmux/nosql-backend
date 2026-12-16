package ru.itmo.delivery.users.internal.adapters.outbound.dao.impl

import org.springframework.data.mongodb.core.mapping.Document
import ru.itmo.delivery.shared.mongo.BaseDocument
import java.util.Locale
import java.util.UUID

@Document(collection = UserDocument.COLLECTION)
class UserDocument(
    val name: String,
    val email: String,
    val passwordHash: String,
    val courierModeEnabled: Boolean,
    val activeOrderId: UUID? = null,
    val searchName: String = name.lowercase(Locale.ROOT),
) : BaseDocument() {
    companion object {
        const val COLLECTION = "users"
    }
}
