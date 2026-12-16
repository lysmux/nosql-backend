package ru.itmo.delivery.menu.api.models

import ru.itmo.delivery.shared.models.BaseEntity
import java.math.BigDecimal
import java.util.UUID

class MenuItem(
    val restaurantId: UUID,
    val name: String,
    val description: String?,
    val price: BigDecimal,
    val available: Boolean,
    val archived: Boolean = false,
) : BaseEntity()

data class NewMenuItem(
    val name: String,
    val description: String?,
    val price: BigDecimal,
    val available: Boolean,
)

data class MenuItemPatch(
    val name: String?,
    val description: String?,
    val price: BigDecimal?,
    val available: Boolean?,
    val descriptionPresent: Boolean = false,
) {
    fun isEmpty() = name == null && !descriptionPresent && price == null && available == null
}
