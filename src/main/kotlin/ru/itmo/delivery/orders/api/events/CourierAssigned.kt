package ru.itmo.delivery.orders.api.events

import java.util.UUID

data class CourierAssigned(val orderId: UUID, val courierId: UUID)
