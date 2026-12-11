package ru.itmo.delivery.orders.api.events

import ru.itmo.delivery.orders.api.models.OrderStatus
import java.util.UUID

data class OrderStatusPayload(val restaurantId: UUID, val fromStatus: OrderStatus?, val toStatus: OrderStatus)
