package ru.itmo.delivery.menu.api.events

import java.math.BigDecimal
import java.util.UUID

data class MenuItemCreatedPayload(
    val restaurantId: UUID,
    val name: String,
    val price: BigDecimal,
)

data class MenuItemUpdatedPayload(
    val restaurantId: UUID,
    val oldName: String,
    val newName: String,
    val oldPrice: BigDecimal,
    val newPrice: BigDecimal,
    val oldAvailable: Boolean,
    val newAvailable: Boolean,
    val oldDescription: String?,
    val newDescription: String?,
)

data class MenuItemArchivedPayload(
    val restaurantId: UUID,
)
