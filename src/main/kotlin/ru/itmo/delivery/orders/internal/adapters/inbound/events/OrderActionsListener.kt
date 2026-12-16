package ru.itmo.delivery.orders.internal.adapters.inbound.events

import org.springframework.modulith.events.ApplicationModuleListener
import org.springframework.stereotype.Component
import ru.itmo.delivery.events.api.EventJournal
import ru.itmo.delivery.events.api.models.EventType
import ru.itmo.delivery.orders.api.events.OrderChanged
import ru.itmo.delivery.orders.api.events.OrderStatusPayload
import ru.itmo.delivery.orders.api.models.OrderStatus

@Component
class OrderActionsListener(
    private val journal: EventJournal,
) {
    @ApplicationModuleListener(id = "scylla-order-changed")
    fun on(event: OrderChanged) {
        val change = event.change
        val entry = event.entry ?: return
        val created = change.before == null
        val type = when (entry.toStatus) {
            OrderStatus.CREATED -> if (created) EventType.ORDER_CREATED else EventType.ORDER_STATUS_CHANGED
            OrderStatus.COOKING -> EventType.ORDER_PREPARATION_STARTED
            OrderStatus.READY -> EventType.ORDER_MARKED_READY
            OrderStatus.IN_DELIVERY -> EventType.ORDER_PICKED_UP
            OrderStatus.DELIVERED -> EventType.ORDER_DELIVERED
            OrderStatus.CANCELLED -> EventType.ORDER_CANCELLED
        }
        journal.append(change, type, OrderStatusPayload(change.after.restaurantId, entry.fromStatus, entry.toStatus))
    }
}
