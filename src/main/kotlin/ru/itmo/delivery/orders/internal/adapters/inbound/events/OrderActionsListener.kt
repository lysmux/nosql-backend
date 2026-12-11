package ru.itmo.delivery.orders.internal.adapters.inbound.events

import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component
import ru.itmo.delivery.events.api.EventJournal
import ru.itmo.delivery.events.api.models.EventType
import ru.itmo.delivery.events.api.models.UserAction
import ru.itmo.delivery.orders.api.events.OrderStatusPayload
import ru.itmo.delivery.orders.api.events.OrderEventType
import ru.itmo.delivery.orders.api.events.OrderStatusChanged
import ru.itmo.delivery.orders.api.models.OrderStatus

@Component
class OrderActionsListener(private val journal: EventJournal) {
    @EventListener
    fun on(event: OrderStatusChanged) {
        val userId = event.entry.actorId ?: return
        val type = if (event.eventType == OrderEventType.ORDER_CREATED) {
            EventType.ORDER_CREATED
        } else when (event.order.status) {
            OrderStatus.COOKING -> EventType.ORDER_PREPARATION_STARTED
            OrderStatus.READY -> EventType.ORDER_MARKED_READY
            OrderStatus.IN_DELIVERY -> EventType.ORDER_PICKED_UP
            OrderStatus.DELIVERED -> EventType.ORDER_DELIVERED
            OrderStatus.CANCELLED -> EventType.ORDER_CANCELLED
            OrderStatus.CREATED -> EventType.ORDER_STATUS_CHANGED
        }
        journal.record(
            UserAction(
                userId = userId,
                objectId = event.order.orderId,
                eventType = type,
                payload = OrderStatusPayload(
                    event.order.restaurantId,
                    event.entry.fromStatus,
                    event.entry.toStatus
                ),
                occurredAt = event.entry.createdAt,
            ),
        )
    }
}
