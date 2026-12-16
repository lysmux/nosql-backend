package ru.itmo.delivery.orders.api.events

import ru.itmo.delivery.orders.api.models.Order
import ru.itmo.delivery.orders.api.models.OrderStatus
import ru.itmo.delivery.orders.api.models.StatusHistoryEntry
import ru.itmo.delivery.shared.events.EntityChanged
import java.util.UUID

data class OrderChanged(
    val change: EntityChanged<Order>,
    val entry: StatusHistoryEntry?,
) {
    constructor(before: Order?, after: Order, entry: StatusHistoryEntry?) :
        this(EntityChanged(entry?.actorId, before, after), entry)
}

data class OrderStatusPayload(val restaurantId: UUID, val fromStatus: OrderStatus?, val toStatus: OrderStatus)
